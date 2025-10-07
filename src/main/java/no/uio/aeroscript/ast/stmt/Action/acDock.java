package no.uio.aeroscript.ast.stmt.Action;

import no.uio.aeroscript.ast.expr.Expression;

public class acDock extends Action {

    public acDock(Expression seconds, Expression speed) {
        super(seconds, speed);
    }

    @Override
    public String toString() {
        return "return to base" + suffixToString();
    }
}