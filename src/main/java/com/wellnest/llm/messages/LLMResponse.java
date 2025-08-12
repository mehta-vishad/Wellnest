package com.wellnest.llm.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wellnest.common.messages.CborSerializable;

/**
 * LLM response message
 */
public class LLMResponse implements CborSerializable {
    public final String response;
    public final boolean success;
    public final String error;

    @JsonCreator
    public LLMResponse(
            @JsonProperty("response") String response,
            @JsonProperty("success") boolean success,
            @JsonProperty("error") String error) {
        this.response = response;
        this.success = success;
        this.error = error;
    }

    public static LLMResponse success(String response) {
        return new LLMResponse(response, true, null);
    }

    public static LLMResponse failure(String error) {
        return new LLMResponse(null, false, error);
    }

    @Override
    public String toString() {
        return "LLMResponse{" +
                "response='" + response + '\'' +
                ", success=" + success +
                ", error='" + error + '\'' +
                '}';
    }
}
