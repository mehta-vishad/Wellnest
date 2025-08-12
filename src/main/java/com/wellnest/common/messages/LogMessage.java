package com.wellnest.common.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Log message for the LoggerActor
 */
public class LogMessage implements CborSerializable {
    public final String level;
    public final String message;
    public final String actorName;
    public final String nodeName;
    public final long timestamp;

    @JsonCreator
    public LogMessage(
            @JsonProperty("level") String level,
            @JsonProperty("message") String message,
            @JsonProperty("actorName") String actorName,
            @JsonProperty("nodeName") String nodeName,
            @JsonProperty("timestamp") long timestamp) {
        this.level = level;
        this.message = message;
        this.actorName = actorName;
        this.nodeName = nodeName;
        this.timestamp = timestamp;
    }

    public LogMessage(String level, String message, String actorName, String nodeName) {
        this(level, message, actorName, nodeName, System.currentTimeMillis());
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %s@%s: %s", 
                level, 
                new java.util.Date(timestamp), 
                actorName, 
                nodeName, 
                message);
    }
}
