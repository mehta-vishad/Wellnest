package com.wellnest.llm.actors;

import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.llm.messages.LLMResponse;
import com.wellnest.llm.service.OpenAIService;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;

/**
 * LLMActor handles all OpenAI API calls using ask pattern
 */
public class LLMActor extends AbstractBehavior<LLMRequest> {
    
    private final OpenAIService openAIService;
    
    public static Behavior<LLMRequest> create() {
        return Behaviors.setup(LLMActor::new);
    }
    
    private LLMActor(ActorContext<LLMRequest> context) {
        super(context);
        this.openAIService = new OpenAIService();
        getContext().getLog().info("LLMActor started");
    }
    
    @Override
    public Receive<LLMRequest> createReceive() {
        return newReceiveBuilder()
                .onMessage(LLMRequest.class, this::onLLMRequest)
                .build();
    }
    
    private Behavior<LLMRequest> onLLMRequest(LLMRequest request) {
        try {
            String response = openAIService.generateResponse(request.prompt, request.context);
            request.replyTo.tell(LLMResponse.success(response));
        } catch (Exception e) {
            getContext().getLog().error("Error calling OpenAI API", e);
            request.replyTo.tell(LLMResponse.failure(e.getMessage()));
        }
        
        return this;
    }
}
