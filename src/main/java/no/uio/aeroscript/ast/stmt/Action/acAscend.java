package no.uio.aeroscript.ast.stmt.Action;

import no.uio.aeroscript.ast.expr.Expression;

public class acAscend extends Action {
    private final Expression expression;

    public acAscend(Expression expression, Expression seconds, Expression speed) {
        super(seconds, speed);
        this.expression = expression;
    }

    public Expression getExpression() { return expression; }

    @Override
    public String toString() {
        return "ascend by " + expression + suffixToString();
    }
}