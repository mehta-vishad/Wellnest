package com.wellnest.productivity.actors;

import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 * PlannerActor creates study plans using ask pattern with LLMActor
 */
public class PlannerActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final ActorRef<LLMRequest> llmActor;
    private final String nodeName;
    
    public static Behavior<UserQuery> create(
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        return Behaviors.setup(context -> new PlannerActor(context, logger, llmActor, nodeName));
    }
    
    private PlannerActor(
            ActorContext<UserQuery> context, 
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        super(context);
        this.logger = logger;
        this.llmActor = llmActor;
        this.nodeName = nodeName;
        
        getContext().getLog().info("PlannerActor started");
        logger.tell(new LogMessage("INFO", "PlannerActor started", "PlannerActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing planning query: " + query.query, 
                "PlannerActor", 
                nodeName));
        
        generateStudyPlan(query);
        return this;
    }
    
    private void generateStudyPlan(UserQuery query) {
        PlanRequest planRequest = parsePlanRequest(query.query);
        String prompt = buildPlanningPrompt(planRequest);
        String context = "Create a practical, actionable study plan that is realistic and well-structured.";
        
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
                        "PlannerActor", 
                        nodeName));
                query.replyTo.tell(generateFallbackPlan(planRequest));
            } else if (llmResponse.success) {
                query.replyTo.tell("📚 **Study Plan**: " + llmResponse.response);
            } else {
                logger.tell(new LogMessage("WARN", 
                        "LLM returned error: " + llmResponse.error, 
                        "PlannerActor", 
                        nodeName));
                query.replyTo.tell(generateFallbackPlan(planRequest));
            }
        });
    }
    
    private PlanRequest parsePlanRequest(String query) {
        String lowerQuery = query.toLowerCase();
        
        // Extract time period
        String timePeriod = "1 week"; // default
        Pattern timePattern = Pattern.compile("(\\d+)\\s*(day|days|week|weeks|month|months)");
        Matcher timeMatcher = timePattern.matcher(lowerQuery);
        if (timeMatcher.find()) {
            timePeriod = timeMatcher.group(1) + " " + timeMatcher.group(2);
        }
        
        // Extract subject/topic
        String subject = "general studies"; // default
        String[] subjects = {"math", "mathematics", "science", "physics", "chemistry", "biology", 
                           "history", "english", "literature", "computer science", "programming",
                           "algorithms", "data structures", "calculus", "statistics", "economics"};
        
        for (String subj : subjects) {
            if (lowerQuery.contains(subj)) {
                subject = subj;
                break;
            }
        }
        
        // Check for exam preparation
        boolean isExamPrep = lowerQuery.contains("exam") || lowerQuery.contains("test") || 
                            lowerQuery.contains("midterm") || lowerQuery.contains("final");
        
        return new PlanRequest(subject, timePeriod, isExamPrep);
    }
    
    private String buildPlanningPrompt(PlanRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Create a ").append(request.timePeriod).append(" study plan for ").append(request.subject);
        
        if (request.isExamPrep) {
            prompt.append(" exam preparation");
        }
        
        prompt.append(". Include:");
        prompt.append("\n- Daily study schedule breakdown");
        prompt.append("\n- Specific topics to cover each day");
        prompt.append("\n- Study techniques and methods");
        prompt.append("\n- Break and review sessions");
        prompt.append("\n- Tips for staying motivated");
        prompt.append("\nKeep it practical and achievable. Format as a clear day-by-day plan.");
        
        return prompt.toString();
    }
    
    private String generateFallbackPlan(PlanRequest request) {
        StringBuilder plan = new StringBuilder();
        plan.append("📚 **").append(request.timePeriod.toUpperCase()).append(" STUDY PLAN FOR ").append(request.subject.toUpperCase()).append("**\n\n");
        
        if (request.timePeriod.contains("week") || request.timePeriod.contains("7")) {
            plan.append("**Day 1-2: Foundation Review**\n");
            plan.append("• Review basic concepts and definitions\n");
            plan.append("• Organize notes and materials\n");
            plan.append("• Identify weak areas\n\n");
            
            plan.append("**Day 3-4: Deep Dive**\n");
            plan.append("• Focus on challenging topics\n");
            plan.append("• Practice problems and exercises\n");
            plan.append("• Create summary notes\n\n");
            
            plan.append("**Day 5-6: Practice & Application**\n");
            plan.append("• Work through practice tests\n");
            plan.append("• Apply concepts to new problems\n");
            plan.append("• Review mistakes and gaps\n\n");
            
            plan.append("**Day 7: Final Review**\n");
            plan.append("• Quick review of all topics\n");
            plan.append("• Light practice - no new material\n");
            plan.append("• Rest and prepare mentally\n\n");
        } else {
            plan.append("**Phase 1: Assessment & Planning**\n");
            plan.append("• Review current knowledge level\n");
            plan.append("• Set specific learning goals\n");
            plan.append("• Gather study materials\n\n");
            
            plan.append("**Phase 2: Core Learning**\n");
            plan.append("• Study 2-3 hours daily with breaks\n");
            plan.append("• Focus on one major topic per day\n");
            plan.append("• Take detailed notes\n\n");
            
            plan.append("**Phase 3: Practice & Refinement**\n");
            plan.append("• Practice problems daily\n");
            plan.append("• Test understanding regularly\n");
            plan.append("• Adjust plan based on progress\n\n");
        }
        
        plan.append("**Study Tips:**\n");
        plan.append("• Use Pomodoro technique (25 min study, 5 min break)\n");
        plan.append("• Teach concepts to others or explain out loud\n");
        plan.append("• Create visual aids like mind maps\n");
        plan.append("• Stay hydrated and get adequate sleep\n");
        plan.append("• Review previous day's work each morning");
        
        return plan.toString();
    }
    
    // Inner class to hold plan request details
    private static class PlanRequest {
        final String subject;
        final String timePeriod;
        final boolean isExamPrep;
        
        PlanRequest(String subject, String timePeriod, boolean isExamPrep) {
            this.subject = subject;
            this.timePeriod = timePeriod;
            this.isExamPrep = isExamPrep;
        }
    }
}
