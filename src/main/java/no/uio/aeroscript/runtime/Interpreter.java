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

/* For now, let us just ignore interrupts, will need to build
 * an interrupt lookup table and introduce a message queue later... */
public class Interpreter extends AeroScriptBaseVisitor<Object> {
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;
    private HashMap<String, ArrayList<Statement>> methodTable = new HashMap<>();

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
}
    // START ADDED TO OBLIG3
    public void setFirstExecution(Execution firstExecution) {
        // Implement for Oblig3
    }

    public Map<String, Runnable> getListeners() {
        // Implement for Oblig3
        return null;
    }

    public Execution getFirstExecution() {
        // Implement for Oblig3
        return null;
    }
// END ADDED TO OBLIG3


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

            if (!executions.isEmpty()) {
        System.out.println("DEBUG → Execution type: " + executions.get(0).getClass().getName());
    }


            return executions;
    }



    @Override
    public Execution visitExecution(AeroScriptParser.ExecutionContext ctx){
        // Hent første ID etter ->
        String sourceId = ctx.ID(0).getText();

        // Hent eventuell ID etter siste ->
        String targetId = ctx.ID().size() > 1 ? ctx.ID(1).getText() : null;
        boolean isStart = ctx.ARROW(0) != null; 

        // Hent body
        List<Statement> body = new ArrayList<>();
        for (var stmtCtx : ctx.statement()) {
            body.add((Statement) visit(stmtCtx));
        }
        return new Execution(sourceId, body, targetId, isStart);
       
    }

   @Override
    public Statement visitStatement(AeroScriptParser.StatementContext ctx) {
        if (ctx.action() != null) {
            return visitAction(ctx.action());
        } else if (ctx.reaction() != null) {
            return visitReaction(ctx.reaction());
        }
        return null;
    }

    
   @Override
    public Action visitAction(AeroScriptParser.ActionContext ctx) {
        Expression seconds = null;
        Expression speed = null;

    if (ctx.suffix() != null) {
        String text = ctx.suffix().getText();

        if (text.contains("seconds"))
            seconds = visitExpression(ctx.suffix().expression());
        else if (text.contains("speed"))
            speed = visitExpression(ctx.suffix().expression());
    }



    if (ctx.acAscend() != null) {
            Expression expr = visitExpression(ctx.acAscend().expression(0));
            return new acAscend(expr, seconds, speed);
        }

    if (ctx.acDescend() != null) {
            if (ctx.acDescend().getText().contains("ground"))
                return new acDescend(seconds, speed); // to ground-variant
            Expression expr = visitExpression(ctx.acDescend().expression(0));
            return new acDescend(expr, seconds, speed);
        }

    if (ctx.acMove() != null) {
    AeroScriptParser.AcMoveContext mctx = ctx.acMove();

    if (mctx.getText().contains("point")) {
        // move to point (x, y)
        Expression point = (Expression) visit(mctx.point());
        return new acMove(point, seconds, speed);
    } else {
        // move by <number>
        Expression distance = new NumberExpression(
            Float.parseFloat(mctx.NUMBER().getText())
        );
        return new acMove(distance, seconds, speed, true);
    }
}


    if (ctx.acTurn() != null) {
        AeroScriptParser.AcTurnContext tctx = ctx.acTurn();
        //Bestem retning
        acTurn.Direction dir = acTurn.Direction.NONE;
        if (tctx.getText().contains("left"))
            dir = acTurn.Direction.LEFT;
        else if (tctx.getText().contains("right"))
            dir = acTurn.Direction.RIGHT;

        //Hent uttrykket etter "by"
        Expression angle = visitExpression(tctx.expression(0));

        //Opprett objektet med alle fire argumenter
        return new acTurn(dir, angle, seconds, speed);
    }

    if (ctx.acDock() != null)
            return new acDock(seconds, speed);

        throw new RuntimeException("Unknown action: " + ctx.getText());
    }

    @Override
    public Reaction visitReaction(AeroScriptParser.ReactionContext ctx) {
        String eventType;
        String messageId = null;

        if (ctx.event() instanceof AeroScriptParser.ObstacleEventContext) {
            eventType = "obstacle";
        } else if (ctx.event() instanceof AeroScriptParser.LowBatteryEventContext) {
            eventType = "low battery";
        } else if (ctx.event() instanceof AeroScriptParser.MessageEventContext) {
            eventType = "message";
            messageId = ((AeroScriptParser.MessageEventContext) ctx.event()).ID().getText();
        } else {
            throw new RuntimeException("Unknown event type in reaction");
        }

        String targetMode = ctx.ID().getText();
        return new Reaction(eventType, messageId, targetMode);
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



public void executeProgram(List<Execution> executions) {
    for (Execution e : executions) {
        execute(e);
    }
}

private void execute(Execution execution) {
    System.out.println("\n▶ Executing block: " + execution.getId());
    for (Statement stmt : execution.getBody()) {
        if (stmt instanceof Action action) {
            executeAction(action);
        }
    }
    System.out.println("◼ Finished block: " + execution.getId());
}


private void executeAction(Action action) {
    float battery = ((Number) heap.get(Memory.BATTERY)).floatValue();
    float altitude = ((Number) heap.get(Memory.ALTITUDE)).floatValue();
    float distance = ((Number) heap.get(Memory.DISTANCE)).floatValue();

    float time = 0f;
    float speed = 0f;

    if (action.getSeconds() != null)
        time = ((Number) action.getSeconds().evaluate()).floatValue();
    if (action.getSpeed() != null)
        speed = ((Number) action.getSpeed().evaluate()).floatValue();

    float cost = 0f;

    // --- ASCEND ---
    if (action instanceof acAscend a) {
        float value = ((Number) a.getExpression().evaluate()).floatValue();
        altitude += value;
        heap.put(Memory.ALTITUDE, altitude);

        cost = altitude * 0.2f + (time * 0.1f) + (speed * 1f);
        System.out.printf("↑ Ascended by %.1f → altitude = %.1f m%n", value, altitude);
    }

    // --- DESCEND ---
    else if (action instanceof acDescend d) {
        if (d.getExpression() == null) {
            altitude = 0f;
            System.out.println("↓ Descended to ground (altitude = 0 m)");
        } else {
            float value = ((Number) d.getExpression().evaluate()).floatValue();
            altitude = Math.max(0f, altitude - value);
            System.out.printf("↓ Descended by %.1f → altitude = %.1f m%n", value, altitude);
        }
        heap.put(Memory.ALTITUDE, altitude);

        cost = altitude * 0.2f + (time * 0.1f) + (speed * 1f);
    }

    // --- MOVE ---
    else if (action instanceof acMove m) {
        if (m.isToPoint()) {
            PointExpression p = (PointExpression) m.getPoint();
            float x = ((Number) p.getLeft().evaluate()).floatValue();
            float y = ((Number) p.getRight().evaluate()).floatValue();
            float dist = (float) Math.sqrt(x * x + y * y);

            distance += dist;
            heap.put(Memory.DISTANCE, distance);

            cost = dist * 0.7f + (time * 0.1f) + (speed * 1f);
            System.out.printf("→ Moving to point (%.1f, %.1f), dist = %.1f (total %.1f)%n", x, y, dist, distance);
        } else {
            float dist = ((Number) m.getDistance().evaluate()).floatValue();
            distance += dist;
            heap.put(Memory.DISTANCE, distance);

            cost = dist * 0.5f + (time * 0.1f) + (speed * 1f);
            System.out.printf("→ Moved %.1f m (total = %.1f m)%n", dist, distance);
        }
    }

    // --- TURN ---
    else if (action instanceof acTurn t) {
        float angle = ((Number) t.getAngle().evaluate()).floatValue();
        cost = angle * 0.3f + (time * 0.1f) + (speed * 1f);
        System.out.printf("↻ Turned %s by %.1f degrees%n", t.getDirection().toString().toLowerCase(), angle);
    }

    // --- DOCK ---
    else if (action instanceof acDock) {
        System.out.println("Returning to base / docking");
        System.out.printf("Total distance: %.1f m, Battery remaining: %.1f%%%n", distance, battery);
        return; // DOCK avslutter — ikke reduser batteriet videre
    }

    // --- Oppdater batteri etter cost ---
    battery = Math.max(0f, battery - cost);
    heap.put(Memory.BATTERY, battery);
}

}
