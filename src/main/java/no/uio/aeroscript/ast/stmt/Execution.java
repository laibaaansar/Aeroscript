package no.uio.aeroscript.ast.stmt;

import java.util.List;

public class Execution {
    private final String Id;          // første id etter →
    private final List<Statement> body;     // statements inne i { }
    private final String targetId;          // valgfritt id etter siste →
    
    public Execution(String sourceId, List<Statement> body, String targetId) {
        this.Id = sourceId;
        this.body = body;
        this.targetId = targetId; // kan være null hvis ingen target
    }


    @Override
    public String toString() {
        return "Execution from " + Id +
               " { " + body + " } " +
               (targetId != null ? " -> " + targetId : "");
    }


    public String getId() {
        return Id;
    }


    public List<Statement> getBody() {
    return body;
}

    
}

