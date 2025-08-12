package com.wellnest.llm.messages;

import akka.actor.typed.ActorRef;
import com.wellnest.common.messages.CborSerializable;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * LLM request message
 */
public class LLMRequest implements CborSerializable {
    public final String prompt;
    public final String context;
    public final ActorRef<LLMResponse> replyTo;

    @JsonCreator
    public LLMRequest(
            @JsonProperty("prompt") String prompt,
            @JsonProperty("context") String context,
            @JsonProperty("replyTo") ActorRef<LLMResponse> replyTo) {
        this.prompt = prompt;
        this.context = context;
        this.replyTo = replyTo;
    }

    @Override
    public String toString() {
        return "LLMRequest{" +
                "prompt='" + prompt + '\'' +
                ", context='" + context + '\'' +
                '}';
    }
}
