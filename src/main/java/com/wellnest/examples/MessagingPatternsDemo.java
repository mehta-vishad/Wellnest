package com.wellnest.examples;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AskPattern;
import akka.actor.typed.javadsl.Behaviors;
import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;
import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.llm.messages.LLMResponse;

import java.time.Duration;
import java.util.concurrent.CompletionStage;

/**
 * Example demonstrating the three Akka messaging patterns used in WellNest
 */
public class MessagingPatternsDemo {
    
    public static void main(String[] args) {
        ActorSystem<Void> system = ActorSystem.create(
                Behaviors.setup(context -> {
                    demonstrateMessagingPatterns(context);
                    return Behaviors.ignore();
                }),
                "MessagingDemo"
        );
        
        // Keep running for demo
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        system.terminate();
    }
    
    private static void demonstrateMessagingPatterns(akka.actor.typed.javadsl.ActorContext<Void> context) {
        
        // === PATTERN 1: TELL (Fire-and-Forget) ===
        System.out.println("=== TELL Pattern Demo ===");
        System.out.println("Fire-and-forget messaging - no response expected");
        
        // Create a simple logger actor
        ActorRef<LogMessage> logger = context.spawn(
                Behaviors.receive(LogMessage.class)
                        .onMessage(LogMessage.class, message -> {
                            System.out.println("📝 LOGGED: " + message);
                            return Behaviors.same();
                        })
                        .build(),
                "demo-logger"
        );
        
        // Send log messages using TELL
        logger.tell(new LogMessage("INFO", "Application started", "DemoActor", "demo-node"));
        logger.tell(new LogMessage("INFO", "Processing user request", "RouterActor", "demo-node"));
        logger.tell(new LogMessage("INFO", "Mood updated", "MoodTracker", "demo-node"));
        
        System.out.println("✅ TELL messages sent - no waiting for responses\n");
        
        // === PATTERN 2: ASK (Request-Response) ===
        System.out.println("=== ASK Pattern Demo ===");
        System.out.println("Request-response messaging - wait for reply");
        
        // Create a mock LLM actor
        ActorRef<LLMRequest> mockLLM = context.spawn(
                Behaviors.receive(LLMRequest.class)
                        .onMessage(LLMRequest.class, request -> {
                            System.out.println("🤖 LLM received: " + request.prompt);
                            // Simulate processing time
                            String response = "Mock response for: " + request.prompt;
                            request.replyTo.tell(LLMResponse.success(response));
                            return Behaviors.same();
                        })
                        .build(),
                "mock-llm"
        );
        
        // Use ASK to get LLM response
        CompletionStage<LLMResponse> askResult = AskPattern.ask(
                mockLLM,
                replyTo -> new LLMRequest("Generate a journaling prompt", "wellness context", replyTo),
                Duration.ofSeconds(3),
                context.getSystem().scheduler()
        );
        
        askResult.whenComplete((response, throwable) -> {
            if (throwable == null && response.success) {
                System.out.println("✅ ASK response received: " + response.response);
            } else {
                System.out.println("❌ ASK failed: " + (throwable != null ? throwable.getMessage() : response.error));
            }
            System.out.println();
            
            // === PATTERN 3: FORWARD (Preserve Original Sender) ===
            demonstrateForwardPattern(context, logger);
        });
    }
    
    private static void demonstrateForwardPattern(akka.actor.typed.javadsl.ActorContext<Void> context, 
                                                 ActorRef<LogMessage> logger) {
        System.out.println("=== FORWARD Pattern Demo ===");
        System.out.println("Forwarding messages while preserving original sender");
        
        // Create a response collector
        ActorRef<String> responseCollector = context.spawn(
                Behaviors.receive(String.class)
                        .onMessage(String.class, response -> {
                            System.out.println("📨 Final response received: " + response);
                            System.out.println("✅ FORWARD pattern completed - original sender preserved");
                            return Behaviors.same();
                        })
                        .build(),
                "response-collector"
        );
        
        // Create wellness router (simulates wellness-node router)
        ActorRef<UserQuery> wellnessRouter = context.spawn(
                Behaviors.receive(UserQuery.class)
                        .onMessage(UserQuery.class, query -> {
                            System.out.println("🧘‍♀️ Wellness router received: " + query.query);
                            
                            // Check if this is a productivity query that should be forwarded
                            if (query.query.toLowerCase().contains("study") || 
                                query.query.toLowerCase().contains("deadline")) {
                                System.out.println("🔄 Wellness router forwarding to productivity router...");
                                // This would forward to productivity router in real system
                                // For demo, we'll simulate the forward by telling response directly
                                query.replyTo.tell("Forwarded to productivity node: Study planning advice would be provided here");
                            } else {
                                // Handle locally
                                query.replyTo.tell("Wellness response: Mindfulness guidance provided");
                            }
                            
                            // Log the action using TELL
                            logger.tell(new LogMessage("INFO", 
                                    "Query processed: " + query.query, 
                                    "WellnessRouter", 
                                    "wellness-node"));
                            
                            return Behaviors.same();
                        })
                        .build(),
                "wellness-router"
        );
        
        // Send queries that demonstrate forwarding
        UserQuery wellnessQuery = new UserQuery("I feel anxious", "user1", responseCollector);
        UserQuery crossNodeQuery = new UserQuery("Help me plan my study schedule", "user2", responseCollector);
        
        System.out.println("📤 Sending wellness query (stays local):");
        wellnessRouter.tell(wellnessQuery);
        
        // Simulate delay and send second query
        try {
            Thread.sleep(1000);
            System.out.println("📤 Sending productivity query (gets forwarded):");
            wellnessRouter.tell(crossNodeQuery);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    public static void printPatternSummary() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("WellNest Messaging Patterns Summary:");
        System.out.println("=".repeat(60));
        
        System.out.println("\n1. TELL (Fire-and-Forget):");
        System.out.println("   • RouterActor → LoggerActor (all messages)");
        System.out.println("   • MoodTrackerActor → LoggerActor (mood updates)");
        System.out.println("   • Any actor → LoggerActor (event logging)");
        System.out.println("   ✅ Used for: Logging, notifications, events");
        
        System.out.println("\n2. ASK (Request-Response):");
        System.out.println("   • JournalingActor → LLMActor (prompt generation)");
        System.out.println("   • PlannerActor → LLMActor (study plans)");
        System.out.println("   • MindfulnessActor → LLMActor (guidance)");
        System.out.println("   • StudyTipActor → LLMActor (academic advice)");
        System.out.println("   ✅ Used for: LLM calls, data retrieval, computed responses");
        
        System.out.println("\n3. FORWARD (Preserve Original Sender):");
        System.out.println("   • RouterActor(wellness) → RouterActor(productivity)");
        System.out.println("   • RouterActor(productivity) → RouterActor(wellness)");
        System.out.println("   ✅ Used for: Cross-node query routing");
        System.out.println("   ✅ Benefit: Response goes back to original requester");
        
        System.out.println("\n" + "=".repeat(60));
    }
}
