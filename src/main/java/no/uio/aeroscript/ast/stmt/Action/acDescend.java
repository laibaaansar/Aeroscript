package no.uio.aeroscript.ast.stmt.Action;


import no.uio.aeroscript.ast.expr.Expression;

/**
 * Representerer handlingen "descend by <expression>" eller "descend to ground"
 * i AeroScript.
 */
public class acDescend extends Action {

    private final boolean toGround;      // true hvis "descend to ground"
    private final Expression expression; // brukt når det er "descend by <expr>"


    public acDescend(Expression expression, Expression seconds, Expression speed) {
        super(seconds, speed);
        this.expression = expression;
        this.toGround = false;
    }


    public acDescend(Expression seconds, Expression speed) {
        super(seconds, speed);
        this.expression = null;
        this.toGround = true;
    }

    public boolean isToGround() { return toGround; }
    public Expression getExpression() { return expression; }

    @Override
    public String toString() {
        String base = toGround ? "descend to ground" : "descend by " + expression;
        return base + suffixToString();
    }
}