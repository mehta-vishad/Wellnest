package com.wellnest.wellness.actors;

import java.time.Duration;
import java.util.concurrent.CompletionStage;

import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;
import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.llm.messages.LLMResponse;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.AskPattern;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;

/**
 * MindfulnessActor provides mindfulness and breathing exercises using ask pattern with LLMActor
 */
public class MindfulnessActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final ActorRef<LLMRequest> llmActor;
    private final String nodeName;
    
    public static Behavior<UserQuery> create(
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        return Behaviors.setup(context -> new MindfulnessActor(context, logger, llmActor, nodeName));
    }
    
    private MindfulnessActor(
            ActorContext<UserQuery> context, 
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        super(context);
        this.logger = logger;
        this.llmActor = llmActor;
        this.nodeName = nodeName;
        
        getContext().getLog().info("MindfulnessActor started");
        logger.tell(new LogMessage("INFO", "MindfulnessActor started", "MindfulnessActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing mindfulness query: " + query.query, 
                "MindfulnessActor", 
                nodeName));
        
        // Check if user wants a quick exercise vs. detailed guidance
        if (needsImmediateHelp(query.query)) {
            // Provide immediate breathing exercise
            query.replyTo.tell(getQuickBreathingExercise());
        } else {
            // Use LLM for personalized mindfulness advice
            generateMindfulnessGuidance(query);
        }
        
        return this;
    }
    
    private boolean needsImmediateHelp(String query) {
        String lowerQuery = query.toLowerCase();
        return lowerQuery.contains("panic") || 
               lowerQuery.contains("can't breathe") || 
               lowerQuery.contains("anxiety attack") ||
               lowerQuery.contains("overwhelmed right now") ||
               lowerQuery.contains("help me now");
    }
    
    private String getQuickBreathingExercise() {
        return "🧘‍♀️ **Quick Breathing Exercise**\n\n" +
               "Let's do this together right now:\n" +
               "1. Breathe in slowly through your nose for 4 counts\n" +
               "2. Hold your breath for 4 counts\n" +
               "3. Breathe out slowly through your mouth for 6 counts\n" +
               "4. Repeat 3 more times\n\n" +
               "Focus only on counting and breathing. You're safe, and this feeling will pass.";
    }
    
    private void generateMindfulnessGuidance(UserQuery query) {
        String prompt = buildMindfulnessPrompt(query.query);
        String context = "Provide practical, actionable mindfulness advice. Keep it simple and calming.";
        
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
                        "MindfulnessActor", 
                        nodeName));
                query.replyTo.tell(getFallbackMindfulnessAdvice(query.query));
            } else if (llmResponse.success) {
                query.replyTo.tell("🧘‍♀️ **Mindfulness Guidance**: " + llmResponse.response);
            } else {
                logger.tell(new LogMessage("WARN", 
                        "LLM returned error: " + llmResponse.error, 
                        "MindfulnessActor", 
                        nodeName));
                query.replyTo.tell(getFallbackMindfulnessAdvice(query.query));
            }
        });
    }
    
    private String buildMindfulnessPrompt(String userQuery) {
        String lowerQuery = userQuery.toLowerCase();
        
        if (lowerQuery.contains("stress") || lowerQuery.contains("stressed")) {
            return "Suggest a mindfulness exercise for stress relief. " +
                   "Include breathing techniques and grounding exercises. Keep it under 100 words.";
        }
        
        if (lowerQuery.contains("anxious") || lowerQuery.contains("anxiety")) {
            return "Provide a calming mindfulness exercise for anxiety. " +
                   "Focus on breathing and present-moment awareness. Keep it simple and reassuring.";
        }
        
        if (lowerQuery.contains("focus") || lowerQuery.contains("concentration")) {
            return "Suggest mindfulness techniques to improve focus and concentration. " +
                   "Include practical exercises that can be done while studying or working.";
        }
        
        if (lowerQuery.contains("sleep") || lowerQuery.contains("bedtime")) {
            return "Provide a calming mindfulness routine for better sleep. " +
                   "Include body relaxation and breathing techniques suitable for bedtime.";
        }
        
        if (lowerQuery.contains("quick") || lowerQuery.contains("short")) {
            return "Suggest a quick 2-3 minute mindfulness exercise. " +
                   "Something that can be done anywhere when someone needs a moment of calm.";
        }
        
        // Default prompt
        return "Provide a general mindfulness exercise that promotes relaxation and present-moment awareness. " +
               "Include clear, step-by-step instructions.";
    }
    
    private String getFallbackMindfulnessAdvice(String userQuery) {
        String lowerQuery = userQuery.toLowerCase();
        
        if (lowerQuery.contains("stress") || lowerQuery.contains("stressed")) {
            return "🧘‍♀️ **Stress Relief Exercise**\n\n" +
                   "1. Find a comfortable position and close your eyes\n" +
                   "2. Take 5 deep breaths, focusing on the exhale\n" +
                   "3. Notice 5 things you can hear around you\n" +
                   "4. Feel your feet on the ground and your body in the chair\n" +
                   "5. Remind yourself: 'This stress is temporary, I am capable of handling this'";
        }
        
        if (lowerQuery.contains("anxious") || lowerQuery.contains("anxiety")) {
            return "🧘‍♀️ **Anxiety Calming Technique**\n\n" +
                   "Try the 5-4-3-2-1 grounding technique:\n" +
                   "• 5 things you can see\n" +
                   "• 4 things you can touch\n" +
                   "• 3 things you can hear\n" +
                   "• 2 things you can smell\n" +
                   "• 1 thing you can taste\n\n" +
                   "This helps bring you back to the present moment.";
        }
        
        if (lowerQuery.contains("focus") || lowerQuery.contains("concentration")) {
            return "🧘‍♀️ **Focus Enhancement**\n\n" +
                   "1. Sit up straight and take 3 deep breaths\n" +
                   "2. Set an intention for the next task\n" +
                   "3. If your mind wanders, gently return to your breath\n" +
                   "4. Take short mindful breaks every 25 minutes\n" +
                   "5. Notice when you're focused and appreciate those moments";
        }
        
        // Default fallback
        return "🧘‍♀️ **Simple Mindfulness Exercise**\n\n" +
               "1. Take 3 slow, deep breaths\n" +
               "2. Notice how your body feels right now\n" +
               "3. Observe your thoughts without judging them\n" +
               "4. Bring your attention to the present moment\n" +
               "5. Remember: You are exactly where you need to be right now";
    }
}
