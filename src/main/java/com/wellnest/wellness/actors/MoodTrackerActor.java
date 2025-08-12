package com.wellnest.wellness.actors;

import java.util.HashMap;
import java.util.Map;

import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;

/**
 * MoodTrackerActor tracks user moods and responds to mood-related queries
 */
public class MoodTrackerActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final String nodeName;
    private final Map<String, String> userMoods = new HashMap<>();
    
    public static Behavior<UserQuery> create(ActorRef<LogMessage> logger, String nodeName) {
        return Behaviors.setup(context -> new MoodTrackerActor(context, logger, nodeName));
    }
    
    private MoodTrackerActor(ActorContext<UserQuery> context, ActorRef<LogMessage> logger, String nodeName) {
        super(context);
        this.logger = logger;
        this.nodeName = nodeName;
        
        getContext().getLog().info("MoodTrackerActor started");
        logger.tell(new LogMessage("INFO", "MoodTrackerActor started", "MoodTrackerActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing mood query: " + query.query, 
                "MoodTrackerActor", 
                nodeName));
        
        String response = processMoodQuery(query);
        query.replyTo.tell(response);
        
        return this;
    }
    
    private String processMoodQuery(UserQuery query) {
        String lowerQuery = query.query.toLowerCase();
        
        // Check if user is asking about their current mood
        if (lowerQuery.contains("how am i feeling") || 
            lowerQuery.contains("my mood") ||
            lowerQuery.contains("how do i feel")) {
            
            String currentMood = userMoods.get(query.userId);
            if (currentMood != null) {
                return String.format("Based on our last conversation, you were feeling %s. How are you feeling now?", currentMood);
            } else {
                return "I don't have any previous mood information for you. How are you feeling right now?";
            }
        }
        
        // Detect and update mood based on keywords
        String detectedMood = detectMood(lowerQuery);
        if (detectedMood != null) {
            String previousMood = userMoods.put(query.userId, detectedMood);
            
            // Log mood update using tell
            logger.tell(new LogMessage("INFO", 
                    String.format("Mood updated for user %s: %s -> %s", 
                            query.userId, previousMood, detectedMood), 
                    "MoodTrackerActor", 
                    nodeName));
            
            return generateMoodResponse(detectedMood);
        }
        
        // Default response for mood-related queries
        return "I understand you're sharing something about your emotional state. " +
               "It's important to acknowledge how you're feeling. Would you like to talk more about it?";
    }
    
    private String detectMood(String query) {
        if (query.contains("anxious") || query.contains("worried") || query.contains("nervous")) {
            return "anxious";
        }
        if (query.contains("sad") || query.contains("down") || query.contains("depressed")) {
            return "sad";
        }
        if (query.contains("angry") || query.contains("frustrated") || query.contains("mad")) {
            return "angry";
        }
        if (query.contains("happy") || query.contains("good") || query.contains("great") || query.contains("excited")) {
            return "happy";
        }
        if (query.contains("stressed") || query.contains("overwhelmed")) {
            return "stressed";
        }
        if (query.contains("tired") || query.contains("exhausted") || query.contains("drained")) {
            return "tired";
        }
        if (query.contains("calm") || query.contains("peaceful") || query.contains("relaxed")) {
            return "calm";
        }
        
        return null; // No specific mood detected
    }
    
    private String generateMoodResponse(String mood) {
        switch (mood) {
            case "anxious":
                return "I notice you're feeling anxious. That's completely normal. " +
                       "Try taking some deep breaths and remember that this feeling will pass. " +
                       "Would you like me to suggest a mindfulness exercise?";
                       
            case "sad":
                return "I hear that you're feeling sad. It's okay to feel this way. " +
                       "Sometimes it helps to acknowledge these feelings. " +
                       "Would you like to try some journaling or talk about what's troubling you?";
                       
            case "angry":
                return "I understand you're feeling frustrated or angry. " +
                       "These emotions are valid. Taking a moment to breathe and step back can help. " +
                       "Would you like some suggestions for managing anger in a healthy way?";
                       
            case "happy":
                return "It's wonderful to hear you're feeling good! " +
                       "Positive emotions are important to cherish. " +
                       "What's bringing you joy today?";
                       
            case "stressed":
                return "I can see you're feeling stressed. This is very common, especially with academic pressures. " +
                       "Let's work on some stress management techniques. " +
                       "Would you like breathing exercises or help organizing your tasks?";
                       
            case "tired":
                return "Feeling tired or drained is your body's way of asking for rest. " +
                       "Make sure you're getting enough sleep and taking breaks. " +
                       "Sometimes a short mindfulness practice can help restore energy.";
                       
            case "calm":
                return "It's great that you're feeling calm and peaceful. " +
                       "This is a wonderful state to be in. " +
                       "What's helping you maintain this sense of calm?";
                       
            default:
                return "Thank you for sharing how you're feeling. " +
                       "Emotional awareness is an important part of well-being. " +
                       "How can I support you today?";
        }
    }
}
