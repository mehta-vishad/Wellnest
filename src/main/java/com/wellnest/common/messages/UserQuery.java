package com.wellnest.common.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import akka.actor.typed.ActorRef;

/**
 * User query message sent to the cluster
 */
public class UserQuery implements CborSerializable {
    public final String query;
    public final String userId;
    public final ActorRef<String> replyTo;

    @JsonCreator
    public UserQuery(
            @JsonProperty("query") String query,
            @JsonProperty("userId") String userId,
            @JsonProperty("replyTo") ActorRef<String> replyTo) {
        this.query = query;
        this.userId = userId;
        this.replyTo = replyTo;
    }

    @Override
    public String toString() {
        return "UserQuery{" +
                "query='" + query + '\'' +
                ", userId='" + userId + '\'' +
                '}';
    }
}
