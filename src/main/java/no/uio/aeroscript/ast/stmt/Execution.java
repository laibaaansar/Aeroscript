package no.uio.aeroscript.ast.stmt;

import java.util.List;

public class Execution {
    private final String Id;          // første id etter →
    private final List<Statement> body;     // statements inne i { }
    private final String targetId;          // valgfritt id etter siste →
    private final boolean isStart;        // true hvis modusen har ledende "->"
    
    public Execution(String sourceId, List<Statement> body, String targetId, boolean isStart) {
        this.Id = sourceId;
        this.body = body;
        this.targetId = targetId; // kan være null hvis ingen target
        this.isStart = isStart;

    }


    @Override
    public String toString() {
        return "Execution from " + Id +
               " { " + body + " } " +
               (targetId != null ? " -> " + targetId : "");
    }


    public String getId() {
        return Id; }


    public List<Statement> getBody() {
    return body;
}
    public String getTargetId() {
    return targetId;
}
    public boolean isStart() { return isStart; }

    public void receiveMessage(String message) {
    // Finn Reaction i body som matcher "message [message]"
    // Hvis funnet: kall interpreter.executeMode(targetId)
}

    public void receiveLowBattery() {
        // Finn Reaction med event == "low battery"
        // Hvis funnet: kall interpreter.executeMode(targetId)
    }

    public void receiveObstacle() {
        // Finn Reaction med event == "obstacle"
        // Hvis funnet: kall interpreter.executeMode(targetId)
    }


    public void execute() {
        System.out.println("Executing command: " + this.toString());
    }


    
}

