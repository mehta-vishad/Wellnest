package com.wellnest.productivity.actors;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * DeadlineActor manages mock deadlines and provides preparation advice
 */
public class DeadlineActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final ActorRef<LLMRequest> llmActor;
    private final String nodeName;
    private final List<Deadline> mockDeadlines;
    
    public static Behavior<UserQuery> create(
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        return Behaviors.setup(context -> new DeadlineActor(context, logger, llmActor, nodeName));
    }
    
    private DeadlineActor(
            ActorContext<UserQuery> context, 
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        super(context);
        this.logger = logger;
        this.llmActor = llmActor;
        this.nodeName = nodeName;
        this.mockDeadlines = initializeMockDeadlines();
        
        getContext().getLog().info("DeadlineActor started with {} mock deadlines", mockDeadlines.size());
        logger.tell(new LogMessage("INFO", "DeadlineActor started", "DeadlineActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing deadline query: " + query.query, 
                "DeadlineActor", 
                nodeName));
        
        String lowerQuery = query.query.toLowerCase();
        
        if (lowerQuery.contains("upcoming") || lowerQuery.contains("deadlines") || 
            lowerQuery.contains("due") || lowerQuery.contains("schedule")) {
            // Show upcoming deadlines
            showUpcomingDeadlines(query);
        } else {
            // Provide deadline preparation advice using LLM
            generateDeadlineAdvice(query);
        }
        
        return this;
    }
    
    private void showUpcomingDeadlines(UserQuery query) {
        List<Deadline> upcoming = getUpcomingDeadlines();
        
        if (upcoming.isEmpty()) {
            query.replyTo.tell("🗓️ **Great news!** You don't have any upcoming deadlines in the next 30 days. " +
                             "This is a perfect time to get ahead on your studies!");
            return;
        }
        
        StringBuilder response = new StringBuilder("🗓️ **Upcoming Deadlines:**\n\n");
        
        for (Deadline deadline : upcoming) {
            long daysUntil = deadline.getDaysUntilDue();
            String urgency = getUrgencyIndicator(daysUntil);
            
            response.append(urgency).append(" **").append(deadline.title).append("**\n");
            response.append("   📅 Due: ").append(deadline.dueDate).append(" (").append(daysUntil).append(" days)\n");
            response.append("   📝 Type: ").append(deadline.type).append("\n");
            response.append("   📊 Priority: ").append(deadline.priority).append("\n\n");
        }
        
        response.append("💡 **Tip:** Focus on the high-priority items first. Would you like help creating a preparation plan for any of these?");
        
        query.replyTo.tell(response.toString());
    }
    
    private void generateDeadlineAdvice(UserQuery query) {
        String prompt = buildDeadlineAdvicePrompt(query.query);
        String context = "Provide practical advice for managing deadlines and academic workload.";
        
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
                        "DeadlineActor", 
                        nodeName));
                query.replyTo.tell(getFallbackDeadlineAdvice(query.query));
            } else if (llmResponse.success) {
                query.replyTo.tell("🗓️ **Deadline Management**: " + llmResponse.response);
            } else {
                logger.tell(new LogMessage("WARN", 
                        "LLM returned error: " + llmResponse.error, 
                        "DeadlineActor", 
                        nodeName));
                query.replyTo.tell(getFallbackDeadlineAdvice(query.query));
            }
        });
    }
    
    private List<Deadline> initializeMockDeadlines() {
        List<Deadline> deadlines = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        deadlines.add(new Deadline(
                "Calculus Problem Set 7",
                today.plusDays(3),
                "Assignment",
                "High"
        ));
        
        deadlines.add(new Deadline(
                "History Research Paper",
                today.plusDays(7),
                "Essay",
                "High"
        ));
        
        deadlines.add(new Deadline(
                "Physics Lab Report",
                today.plusDays(5),
                "Lab Report",
                "Medium"
        ));
        
        deadlines.add(new Deadline(
                "Computer Science Midterm",
                today.plusDays(10),
                "Exam",
                "High"
        ));
        
        deadlines.add(new Deadline(
                "Literature Essay Draft",
                today.plusDays(14),
                "Essay",
                "Medium"
        ));
        
        deadlines.add(new Deadline(
                "Statistics Project",
                today.plusDays(21),
                "Project",
                "Medium"
        ));
        
        deadlines.add(new Deadline(
                "Biology Quiz",
                today.plusDays(4),
                "Quiz",
                "Low"
        ));
        
        return deadlines;
    }
    
    private List<Deadline> getUpcomingDeadlines() {
        LocalDate thirtyDaysFromNow = LocalDate.now().plusDays(30);
        return mockDeadlines.stream()
                .filter(deadline -> deadline.dueDate.isBefore(thirtyDaysFromNow) || 
                                  deadline.dueDate.isEqual(thirtyDaysFromNow))
                .sorted((d1, d2) -> d1.dueDate.compareTo(d2.dueDate))
                .toList();
    }
    
    private String getUrgencyIndicator(long daysUntil) {
        if (daysUntil <= 1) return "🔴";
        if (daysUntil <= 3) return "🟡";
        if (daysUntil <= 7) return "🟢";
        return "⚪";
    }
    
    private String buildDeadlineAdvicePrompt(String query) {
        String lowerQuery = query.toLowerCase();
        
        if (lowerQuery.contains("overwhelmed") || lowerQuery.contains("too many")) {
            return "Give advice on managing multiple deadlines when feeling overwhelmed. " +
                   "Include prioritization strategies and stress management.";
        }
        
        if (lowerQuery.contains("procrastination") || lowerQuery.contains("putting off")) {
            return "Provide strategies to overcome procrastination and start working on assignments. " +
                   "Include motivation techniques and breaking down large tasks.";
        }
        
        if (lowerQuery.contains("time management") || lowerQuery.contains("organize")) {
            return "Give practical time management tips for meeting academic deadlines. " +
                   "Include scheduling techniques and productivity methods.";
        }
        
        return "Provide general advice for managing academic deadlines effectively. " +
               "Include planning, prioritization, and stress reduction strategies.";
    }
    
    private String getFallbackDeadlineAdvice(String query) {
        String lowerQuery = query.toLowerCase();
        
        if (lowerQuery.contains("overwhelmed") || lowerQuery.contains("too many")) {
            return "🗓️ **Managing Multiple Deadlines:**\n\n" +
                   "1. **List everything:** Write down all your deadlines\n" +
                   "2. **Prioritize:** Rank by importance and urgency\n" +
                   "3. **Break it down:** Divide large tasks into smaller steps\n" +
                   "4. **Schedule:** Block time for each task in your calendar\n" +
                   "5. **Focus on one thing:** Single-tasking is more effective\n" +
                   "6. **Take breaks:** Your brain needs rest to stay productive\n\n" +
                   "Remember: You don't have to do everything perfectly, just do your best!";
        }
        
        if (lowerQuery.contains("procrastination") || lowerQuery.contains("putting off")) {
            return "🗓️ **Overcoming Procrastination:**\n\n" +
                   "1. **Start small:** Just 10 minutes can build momentum\n" +
                   "2. **Remove distractions:** Put phone in another room\n" +
                   "3. **Use timers:** 25-minute focused work sessions\n" +
                   "4. **Reward yourself:** Small treats for completed tasks\n" +
                   "5. **Change location:** Sometimes a new environment helps\n" +
                   "6. **Tell someone:** Accountability can be motivating\n\n" +
                   "The hardest part is starting - once you begin, it gets easier!";
        }
        
        return "🗓️ **Deadline Management Tips:**\n\n" +
               "1. **Plan backwards:** Start from the due date and work back\n" +
               "2. **Buffer time:** Always add extra time for unexpected delays\n" +
               "3. **Daily check-ins:** Review your progress each day\n" +
               "4. **Prioritize by impact:** Focus on high-value tasks first\n" +
               "5. **Track your time:** Know how long tasks actually take\n" +
               "6. **Stay flexible:** Adjust your plan as needed\n\n" +
               "Consistent daily progress beats last-minute cramming!";
    }
    
    // Inner class for deadline data
    private static class Deadline {
        final String title;
        final LocalDate dueDate;
        final String type;
        final String priority;
        
        Deadline(String title, LocalDate dueDate, String type, String priority) {
            this.title = title;
            this.dueDate = dueDate;
            this.type = type;
            this.priority = priority;
        }
        
        long getDaysUntilDue() {
            return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
        }
    }
}
