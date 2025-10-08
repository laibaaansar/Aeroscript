package no.uio.aeroscript.ast.stmt.Action;

import no.uio.aeroscript.ast.expr.Expression;


public class acMove extends Action {


    private final Expression point;       // brukes når vi har "to point"
    private final Expression distance;    // brukes når vi har "by n"
    private final boolean isToPoint;      // true hvis det er "to point", false hvis "by n"

    /**
     * Konstruktør for "move to point (x, y)".
     */
    public acMove(Expression point, Expression seconds, Expression speed) {
        super(seconds, speed);
        this.point = point;
        this.distance = null;
        this.isToPoint = true;
    }

    /**
     * Konstruktør for "move by n".
     */
    public acMove(Expression distance, Expression seconds, Expression speed, boolean dummy) {
        // dummy brukes bare for å skille mellom de to konstruktørene
        super(seconds, speed);
        this.distance = distance;
        this.point = null;
        this.isToPoint = false;
    }

    public boolean isToPoint() { return isToPoint; }
    public Expression getPoint() { return point; }
    public Expression getDistance() { return distance; }
    

    @Override
    public String toString() {
        if (isToPoint) {
            return "move to point " + point + suffixToString();
        } else {
            return "move by " + distance + suffixToString();
        }
    }
}

