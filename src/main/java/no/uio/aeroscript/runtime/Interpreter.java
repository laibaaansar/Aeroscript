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

    @Override
    public ArrayList<Execution> visitProgram(AeroScriptParser.ProgramContext ctx) {
        ArrayList<Execution> executions = new ArrayList<>();

        for (var execCtx : ctx.execution()) {
            executions.add((Execution) visit(execCtx));
        }

        // lagre alle executioner i methodTable 
        for (Execution e : executions) {
            methodTable.put(e.getId(), new ArrayList<>(e.getBody()));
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
        return (Statement) visit(ctx.action());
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
            Expression expr = null;
            if (ctx.acMove().NUMBER() != null)
                expr = new NumberExpression(Float.parseFloat(ctx.acMove().NUMBER().getText()));
            else
                expr = (Expression) visit(ctx.acMove().point());
            return new acMove(expr, seconds, speed);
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
    public Object visitPoint(AeroScriptParser.PointContext ctx) {
        Expression xNode = (Expression) visit(ctx.expression(0));
        Expression yNode = (Expression) visit(ctx.expression(1));
        float x = Float.parseFloat(xNode.evaluate().toString());
        float y = Float.parseFloat(yNode.evaluate().toString());
        return new Point(x, y);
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
}
