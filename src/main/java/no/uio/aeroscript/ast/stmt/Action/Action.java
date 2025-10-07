package no.uio.aeroscript.ast.stmt.Action;

import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.ast.stmt.Statement;


public abstract class Action extends Statement {

    private final Expression seconds; // kan være null
    private final Expression speed;   // kan være null

    protected Action(Expression seconds, Expression speed) {
        if (seconds != null && speed != null) {
            throw new IllegalArgumentException("Action kan ikke ha både 'for seconds' og 'at speed'");
        }
        this.seconds = seconds;
        this.speed = speed;
    }

    public Expression getSeconds() {
        return seconds;
    }

    public Expression getSpeed() {
        return speed;
    }

 
    protected String suffixToString() {
        if (seconds != null) return " for " + seconds + " seconds";
        if (speed != null)   return " at speed " + speed;
        return "";
    }
}
