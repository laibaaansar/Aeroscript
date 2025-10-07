package no.uio.aeroscript.ast.stmt.Action;


import no.uio.aeroscript.ast.expr.Expression;


/**
 * Representerer handlingen "turn (left|right)? by <expression>" i AeroScript.
 */
public class acTurn extends Action {

    public enum Direction { LEFT, RIGHT, NONE }

    private final Direction direction;   // optional ("left", "right", eller ingen)
    private final Expression angle;      // hvor mange grader man skal snu

    public acTurn(Direction direction, Expression angle, Expression seconds, Expression speed) {
        super(seconds, speed);
        this.direction = (direction == null) ? Direction.NONE : direction;
        this.angle = angle;
    }

    public Direction getDirection() { return direction; }
    public Expression getAngle() { return angle; }

    @Override
    public String toString() {
        String dirPart = switch (direction) {
            case LEFT -> " left";
            case RIGHT -> " right";
            case NONE -> "";
        };
        return "turn" + dirPart + " by " + angle + suffixToString();
    }
}
