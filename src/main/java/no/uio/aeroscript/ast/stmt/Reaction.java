package no.uio.aeroscript.ast.stmt;


public class Reaction extends Statement{

    String eventType; // "obstacle", "low battery", "message"
    String messageId; // for message [id]
    String targetMode; // ID etter ->

      public Reaction(String eventType, String messageId, String targetMode) {
        this.eventType = eventType;
        this.messageId = messageId;
        this.targetMode = targetMode;
    }

    public String getEventType() { return eventType; }
    public String getMessageId() { return messageId; }
    public String getTargetMode() { return targetMode; }

    public boolean matches(String eventName) {
        if (eventType.equals("message"))
            return eventName.equals(messageId);
        return eventType.equals(eventName);
    }

    @Override
    public String toString() {
        if (eventType.equals("message"))
            return "on message [" + messageId + "] -> " + targetMode;
        else
            return "on " + eventType + " -> " + targetMode;
    }
}




