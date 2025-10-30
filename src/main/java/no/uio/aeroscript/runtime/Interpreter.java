package no.uio.aeroscript.runtime;

import no.uio.aeroscript.antlr.AeroScriptBaseVisitor;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.expr.*;
import no.uio.aeroscript.ast.stmt.*;
import no.uio.aeroscript.ast.stmt.Action.Action;
import no.uio.aeroscript.ast.stmt.Action.acAscend;
import no.uio.aeroscript.ast.stmt.Action.acDescend;
import no.uio.aeroscript.ast.stmt.Action.acDock;
import no.uio.aeroscript.ast.stmt.Action.acMove;
import no.uio.aeroscript.ast.stmt.Action.acTurn;
import no.uio.aeroscript.type.*;

import java.util.*;

/* Interpreter for AeroScript with event/reaction support (Oblig 3). */
public class Interpreter extends AeroScriptBaseVisitor<Object> {

    // ---------- Runtime state ----------
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;
    /** modeName -> statements (body) */
    private HashMap<String, ArrayList<Statement>> methodTable = new HashMap<>();

    // ---------- Oblig 3: events/reactions ----------
    private Execution firstExecution = null;
    /** For REPL: eventKey -> Runnable (kaller trigger-metoder) */
    private final Map<String, Runnable> listeners = new HashMap<>();
    /** eventKey -> targetModeId. Nøkler: "message:<id>", "lowbattery", "obstacle" */
    private final Map<String, String> eventRegistry = new HashMap<>();
    /** Pending event (preemption) */
    private boolean eventPending = false;
    private String pendingModeId = null;

    public Interpreter() {
        heap = new HashMap<>();
        stack = new Stack<>();
        methodTable = new HashMap<>();
        heap.put(Memory.ALTITUDE, 0f);
        heap.put(Memory.BATTERY, 100f);
        heap.put(Memory.DISTANCE, 0f);
        heap.put(Memory.INITIAL_MODE, null);
    }

    public Interpreter(HashMap<Memory, Object> heap, Stack<Statement> stack) {
        this.heap = heap;
        this.stack = stack;
        this.methodTable = new HashMap<>();
        if (!heap.containsKey(Memory.ALTITUDE)) heap.put(Memory.ALTITUDE, 0f);
        if (!heap.containsKey(Memory.BATTERY)) heap.put(Memory.BATTERY, 100f);
        if (!heap.containsKey(Memory.DISTANCE)) heap.put(Memory.DISTANCE, 0f);
        if (!heap.containsKey(Memory.INITIAL_MODE)) heap.put(Memory.INITIAL_MODE, null);
    }

    // ========== Oblig 3 API (brukes av Main/REPL) ==========

    public void setFirstExecution(Execution firstExecution) {
        this.firstExecution = firstExecution;
    }

    public Map<String, Runnable> getListeners() {
        return listeners;
    }

    public Execution getFirstExecution() {
        return firstExecution;
    }

    /** Skann alle modes i methodTable og bygg eventRegistry + listeners. Kall etter visitProgram().*/ 
    public void registerAllReactions() {
        for (var entry : methodTable.entrySet()) {
            List<Statement> stmts = entry.getValue();
            if (stmts == null) continue;
            for (Statement s : stmts) {
                if (s instanceof Reaction r) {
                    String target = r.getTargetMode();
                    if (target == null || target.isEmpty()) {
                        System.out.println("[WARN] Reaction without target mode in " + entry.getKey());
                        continue;
                    }
                    String type = r.getEventType();
                    if ("message".equals(type)) {
                        String key = "message:" + r.getMessageId();
                        eventRegistry.put(key, target);
                        listeners.put(key, () -> triggerMessageEvent(r.getMessageId()));
                    } else if ("low battery".equals(type)) {
                        String key = "lowbattery";
                        eventRegistry.put(key, target);
                        listeners.put(key, () -> triggerImmediateEvent("lowbattery"));
                    } else if ("obstacle".equals(type)) {
                        String key = "obstacle";
                        eventRegistry.put(key, target);
                        listeners.put(key, () -> triggerImmediateEvent("obstacle"));
                    } else {
                        System.out.println("[WARN] Unknown event type: " + type);
                    }
                }
            }
        }
    }

    /** Kalles av REPL: message <id>*/ 
    public void triggerMessageEvent(String messageId) {
        String key = "message:" + messageId;
        String target = eventRegistry.get(key);
        if (target != null) {
            pendingModeId = target;
            eventPending = true;
            System.out.println("[EVENT] message '" + messageId + "' -> " + target);
        } else {
            System.out.println("[EVENT] message '" + messageId + "' -> no reaction registered");
        }
    }

    /** Kalles av REPL/Internt: key = "obstacle" eller "lowbattery" */
    public void triggerImmediateEvent(String key) {
        String target = eventRegistry.get(key);
        if (target != null) {
            pendingModeId = target;
            eventPending = true;
            System.out.println("[EVENT] " + key + " -> " + target);
        } else {
            System.out.println("[EVENT] " + key + " -> no reaction registered");
        }
    }

    // ========== Parsing / Visiting ==========

    @Override
    public ArrayList<Execution> visitProgram(AeroScriptParser.ProgramContext ctx) {
        ArrayList<Execution> executions = new ArrayList<>();
        if (ctx == null || ctx.execution() == null) return executions;

        for (AeroScriptParser.ExecutionContext execCtx : ctx.execution()) {
            Execution e = visitExecution(execCtx);
            executions.add(e);
        }
        for (Execution e : executions) {
            methodTable.put(e.getId(), new ArrayList<>(e.getBody()));
        }
        return executions;
    }

    @Override
    public Execution visitExecution(AeroScriptParser.ExecutionContext ctx){
        String sourceId = ctx.ID(0).getText(); // første ID etter ev. leading '->'
        String targetId = ctx.ID().size() > 1 ? ctx.ID(1).getText() : null; // fallthrough '} -> ID'
        boolean isStart = ctx.ARROW(0) != null;

        List<Statement> body = new ArrayList<>();
        for (var stmtCtx : ctx.statement()) {
            body.add((Statement) visit(stmtCtx));
        }
        return new Execution(sourceId, body, targetId, isStart);
    }


    @Override

    public Action visitAction(AeroScriptParser.ActionContext ctx) {
        Expression seconds = null;
        Expression speed = null;

        if (ctx.suffix() != null) {
            String text = ctx.suffix().getText();
            if (text.contains("seconds"))      seconds = visitExpression(ctx.suffix().expression());
            else if (text.contains("speed"))   speed   = visitExpression(ctx.suffix().expression());
        }


        if (ctx.acAscend() != null) {
            Expression expr = visitExpression(ctx.acAscend().expression(0));
            return new acAscend(expr, seconds, speed);
        }

        if (ctx.acDescend() != null) {
            if (ctx.acDescend().getText().contains("ground")) {
                return new acDescend(seconds, speed); // descend to ground
            }
            Expression expr = visitExpression(ctx.acDescend().expression(0));
            return new acDescend(expr, seconds, speed);
        }

        if (ctx.acMove() != null) {
            AeroScriptParser.AcMoveContext mctx = ctx.acMove();
            if (mctx.getText().contains("point")) {
                Expression point = (Expression) visit(mctx.point());
                return new acMove(point, seconds, speed);
            } else {
                Expression distance = new NumberExpression(Float.parseFloat(mctx.NUMBER().getText()));
                return new acMove(distance, seconds, speed, true);
            }
        }

        if (ctx.acTurn() != null) {
            AeroScriptParser.AcTurnContext tctx = ctx.acTurn();
            acTurn.Direction dir = acTurn.Direction.NONE;
            if (tctx.getText().contains("left"))  dir = acTurn.Direction.LEFT;
            else if (tctx.getText().contains("right")) dir = acTurn.Direction.RIGHT;
            Expression angle = visitExpression(tctx.expression(0));
            return new acTurn(dir, angle, seconds, speed);
        }

        if (ctx.acDock() != null) {
            return new acDock(seconds, speed);
        }

        throw new RuntimeException("Unknown action: " + ctx.getText());
    }




    @Override
    public Statement visitStatement(AeroScriptParser.StatementContext ctx) {
        if (ctx.action() != null) {
            return visitAction(ctx.action());
        } else if (ctx.reaction() != null) {
            return visitReaction(ctx.reaction());
        }
        throw new RuntimeException("Unknown statement: " + ctx.getText());
    }

    @Override
    public Reaction visitReaction(AeroScriptParser.ReactionContext ctx) {
        // Format: ON event -> ID
        String targetMode = ctx.ID().getText();       // mode som skal aktiveres
        AeroScriptParser.EventContext ectx = ctx.event();

        // Hent ut event-type
        if (ectx.OBSTACLE() != null) {
            return new Reaction("obstacle", null, targetMode);
        } 
        else if (ectx.LOW() != null && ectx.BATTERY() != null) {
            return new Reaction("low battery", null, targetMode);
        } 
        else if (ectx.MESSAGE() != null) {
            String messageId = ectx.ID().getText(); // mellom [ ]
            return new Reaction("message", messageId, targetMode);
}


        throw new RuntimeException("Unknown event type: " + ectx.getText());
    }




    

    


    @Override
    public Expression visitPoint(AeroScriptParser.PointContext ctx) {
        Expression xNode = visitExpression(ctx.expression(0));
        Expression yNode = visitExpression(ctx.expression(1));
        return new PointExpression(xNode, yNode);
    }

    @Override
    public Object visitRange(AeroScriptParser.RangeContext ctx) {
        Expression startNode = (Expression) visit(ctx.expression(0));
        Expression endNode = (Expression) visit(ctx.expression(1));
        float start = Float.parseFloat(startNode.evaluate().toString());
        float end = Float.parseFloat(endNode.evaluate().toString());
        return new Range(start, end);
    }

    /* Expressions */
   public Expression visitExpression(AeroScriptParser.ExpressionContext ctx) {
        return switch (ctx) {
            case AeroScriptParser.PlusExpContext pex -> visitPlusExp(pex);
            case AeroScriptParser.MinusExpContext pex -> visitMinusExp(pex);
            case AeroScriptParser.TimesExpContext pex -> visitTimesExp(pex);
            case AeroScriptParser.NumExpContext pex -> visitNumExp(pex);
            case AeroScriptParser.NegExpContext pex -> visitNegExp(pex);
            case AeroScriptParser.ParentExpContext pex -> visitParentExp(pex);
            case AeroScriptParser.RangeExpContext pex -> visitRangeExp(pex);
            case AeroScriptParser.PointExpContext pex -> visitPointExp(pex);
            default -> new NumberExpression((float) 0) ;
        };
    }
    @Override
    public Expression visitPlusExp(AeroScriptParser.PlusExpContext ctx){
        Expression left = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("SUM",left, right);
    }
    @Override
    public Expression visitMinusExp(AeroScriptParser.MinusExpContext ctx){
        Expression left = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("SUB",left, right);
    }
    @Override
    public Expression visitTimesExp(AeroScriptParser.TimesExpContext ctx){
        Expression left = visitExpression(ctx.left);
        Expression right = visitExpression(ctx.right);
        return new OperationExpression("MUL",left, right);
    }
    @Override
    public Expression visitNumExp(AeroScriptParser.NumExpContext ctx){
        return new NumberExpression(Float.parseFloat(ctx.NUMBER().getText()));
    }
    @Override
    public Expression visitNegExp(AeroScriptParser.NegExpContext ctx){
        return new NegNumberExpression(visitExpression(ctx.expression())) ;
    }
    @Override
    public Expression visitParentExp(AeroScriptParser.ParentExpContext ctx){
        return visitExpression(ctx.expression());
    }
    @Override
    public Expression visitPointExp(AeroScriptParser.PointExpContext ctx){
        Expression left = visitExpression(ctx.point().left);
        Expression right = visitExpression(ctx.point().right);
        return new PointExpression(left, right);
    }
    @Override
    public Expression visitRangeExp(AeroScriptParser.RangeExpContext ctx){
        Expression left = visitExpression(ctx.range().left);
        Expression right = visitExpression(ctx.range().right);
        return new RangeExpression(left, right);
    }
    
    public void executeProgram(List<Execution> startOnly) {
        if (startOnly == null || startOnly.isEmpty()) {
            System.out.println("No instructions to execute.");
            return;
        }
    
        for (Execution exec : startOnly) {
            try {
                exec.execute(); // kjører selve kommandoen
            } catch (Exception e) {
                System.err.println("Error executing: " + exec + " → " + e.getMessage());
            }
        }
    
        System.out.println("Program executed successfully.");
    }
}