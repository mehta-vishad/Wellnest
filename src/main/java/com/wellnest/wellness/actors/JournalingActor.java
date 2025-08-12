package com.wellnest.wellness.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import akka.actor.typed.javadsl.AskPattern;
import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;
import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.llm.messages.LLMResponse;

import java.time.Duration;
import java.util.concurrent.CompletionStage;

/**
 * JournalingActor generates journaling prompts using ask pattern with LLMActor
 */
public class JournalingActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final ActorRef<LLMRequest> llmActor;
    private final String nodeName;
    
    public static Behavior<UserQuery> create(
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        return Behaviors.setup(context -> new JournalingActor(context, logger, llmActor, nodeName));
    }
    
    private JournalingActor(
            ActorContext<UserQuery> context, 
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        super(context);
        this.logger = logger;
        this.llmActor = llmActor;
        this.nodeName = nodeName;
        
        getContext().getLog().info("JournalingActor started");
        logger.tell(new LogMessage("INFO", "JournalingActor started", "JournalingActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing journaling query: " + query.query, 
                "JournalingActor", 
                nodeName));
        
        generateJournalingPrompt(query);
        return this;
    }
    
    private void generateJournalingPrompt(UserQuery query) {
        String prompt = buildJournalingPrompt(query.query);
        String context = "Generate a thoughtful journaling prompt that encourages self-reflection and emotional exploration.";
        
        // Use ask pattern to request LLM response
        CompletionStage<LLMResponse> response = AskPattern.ask(
                llmActor,
                replyTo -> new LLMRequest(prompt, context, replyTo),
                Duration.ofSeconds(30),
                getContext().getSystem().scheduler()
        );
        
        // Handle the response asynchronously
        response.whenComplete((llmResponse, throwable) -> {
            if (throwable != null) {
                logger.tell(new LogMessage("ERROR", 
                        "Failed to get LLM response: " + throwable.getMessage(), 
                        "JournalingActor", 
                        nodeName));
                query.replyTo.tell("I'm having trouble generating a journaling prompt right now. " +
                        "Here's a simple one: 'What three things are you grateful for today, and why?'");
            } else if (llmResponse.success) {
                query.replyTo.tell("✍️ **Journaling Prompt**: " + llmResponse.response);
            } else {
                logger.tell(new LogMessage("WARN", 
                        "LLM returned error: " + llmResponse.error, 
                        "JournalingActor", 
                        nodeName));
                query.replyTo.tell(generateFallbackPrompt(query.query));
            }
        });
    }
    
    private String buildJournalingPrompt(String userQuery) {
        String lowerQuery = userQuery.toLowerCase();
        
        if (lowerQuery.contains("stress") || lowerQuery.contains("anxious")) {
            return "Create a journaling prompt that helps someone process stress and anxiety. " +
                   "Focus on self-compassion and identifying coping strategies.";
        }
        
        if (lowerQuery.contains("sad") || lowerQuery.contains("down")) {
            return "Create a journaling prompt that helps someone work through difficult emotions. " +
                   "Include questions about support systems and small positive steps.";
        }
        
        if (lowerQuery.contains("goal") || lowerQuery.contains("future")) {
            return "Create a journaling prompt about goal-setting and future aspirations. " +
                   "Help the person reflect on their dreams and actionable steps.";
        }
        
        if (lowerQuery.contains("relationship") || lowerQuery.contains("friend")) {
            return "Create a journaling prompt about relationships and connections. " +
                   "Focus on gratitude, communication, and meaningful bonds.";
        }
        
        if (lowerQuery.contains("growth") || lowerQuery.contains("learn")) {
            return "Create a journaling prompt about personal growth and learning. " +
                   "Include questions about challenges overcome and lessons learned.";
        }
        
        // Default prompt request
        return "Create a general journaling prompt that encourages self-reflection and mindfulness. " +
               "Make it thought-provoking but not overwhelming.";
    }
    
    private String generateFallbackPrompt(String userQuery) {
        String lowerQuery = userQuery.toLowerCase();
        
        if (lowerQuery.contains("stress") || lowerQuery.contains("anxious")) {
            return "✍️ **Journaling Prompt**: Write about a time when you successfully handled stress. " +
                   "What strategies did you use? How can you apply those same techniques to your current situation?";
        }
        
        if (lowerQuery.contains("sad") || lowerQuery.contains("down")) {
            return "✍️ **Journaling Prompt**: Describe three small things that brought you comfort recently. " +
                   "How can you incorporate more of these moments into your daily life?";
        }
        
        if (lowerQuery.contains("goal") || lowerQuery.contains("future")) {
            return "✍️ **Journaling Prompt**: If you could achieve anything in the next year, what would it be? " +
                   "What's one small step you could take today toward that goal?";
        }
        
        if (lowerQuery.contains("relationship") || lowerQuery.contains("friend")) {
            return "✍️ **Journaling Prompt**: Think of someone who has positively impacted your life. " +
                   "What qualities do they have that you admire? How can you express gratitude to them?";
        }
        
        // Default fallback
        return "✍️ **Journaling Prompt**: What's one thing you learned about yourself this week? " +
               "How has this insight changed your perspective or behavior?";
    }
}
