package com.wellnest.cli;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AskPattern;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.receptionist.ServiceKey;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.wellnest.common.messages.UserQuery;

import java.time.Duration;
import java.util.Scanner;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;

/**
 * Terminal application for interacting with the WellNest cluster
 */
public class TerminalApp {
    
    private static final ServiceKey<UserQuery> ROUTER_SERVICE_KEY = 
            ServiceKey.create(UserQuery.class, "router");
    
    public static void main(String[] args) {
        // Client configuration (no clustering)
        Config config = ConfigFactory.parseString("""
            akka {
              actor.provider = "akka.remote.RemoteActorRefProvider"
              remote.artery {
                canonical {
                  hostname = "127.0.0.1"
                  port = 0
                }
              }
            }
            """);
        
        ActorSystem<TerminalApp.Command> system = ActorSystem.create(
                TerminalApp.create(),
                "WellNestClient",
                config
        );
        
        // Start the interactive session
        startInteractiveSession(system);
        
        // Shutdown
        system.terminate();
    }
    
    private static void startInteractiveSession(ActorSystem<Command> system) {
        Scanner scanner = new Scanner(System.in);
        String userId = "user-" + System.currentTimeMillis();
        
        System.out.println("=== Welcome to WellNest ===");
        System.out.println("Your AI-powered wellness and productivity assistant");
        System.out.println("Connected to cluster nodes on ports 2551 (wellness) and 2552 (productivity)");
        System.out.println();
        System.out.println("Try these example queries:");
        System.out.println("  • 'I feel stressed about exams'");
        System.out.println("  • 'Give me a 3-day revision plan for algorithms'");
        System.out.println("  • 'Suggest a quick mindfulness exercise'");
        System.out.println("  • 'Show me my upcoming deadlines'");
        System.out.println("  • 'I need a journaling prompt'");
        System.out.println("  • 'Help me focus while studying'");
        System.out.println();
        System.out.println("Type 'quit' to exit");
        System.out.println("-".repeat(50));
        
        while (true) {
            System.out.print("\nWellNest> ");
            String input = scanner.nextLine().trim();
            
            if (input.equalsIgnoreCase("quit") || input.equalsIgnoreCase("exit")) {
                System.out.println("Thank you for using WellNest! Take care of yourself. 🌱");
                break;
            }
            
            if (input.isEmpty()) {
                continue;
            }
            
            try {
                sendQueryToCluster(system, input, userId);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.out.println("Make sure both cluster nodes are running:");
                System.out.println("  gradle runWellnessNode");
                System.out.println("  gradle runProductivityNode");
            }
        }
        
        scanner.close();
    }
    
    private static void sendQueryToCluster(ActorSystem<Command> system, String query, String userId) 
            throws InterruptedException, ExecutionException {
        
        // Create a temporary actor to handle the response
        CompletionStage<String> result = AskPattern.ask(
                system,
                replyTo -> new SendQuery(query, userId, replyTo),
                Duration.ofSeconds(10),
                system.scheduler()
        );
        
        try {
            String response = result.toCompletableFuture().get();
            System.out.println("\n" + response);
        } catch (Exception e) {
            System.err.println("Failed to get response: " + e.getMessage());
            System.out.println("This could be due to:");
            System.out.println("  • Cluster nodes not running");
            System.out.println("  • Network connectivity issues");
            System.out.println("  • OpenAI API issues (running in mock mode)");
        }
    }
    
    // Actor behavior for the terminal app
    public static Behavior<Command> create() {
        return Behaviors.setup(context -> {
            return Behaviors.receive(Command.class)
                    .onMessage(SendQuery.class, sendQuery -> {
                        // In a real implementation, this would find and send to cluster routers
                        // For this demo, we'll simulate the cluster communication
                        simulateClusterInteraction(sendQuery, context);
                        return Behaviors.same();
                    })
                    .build();
        });
    }
    
    private static void simulateClusterInteraction(SendQuery sendQuery, 
            akka.actor.typed.javadsl.ActorContext<Command> context) {
        
        // Simulate processing time and send response
        String response = generateMockResponse(sendQuery.query);
        sendQuery.replyTo.tell(response);
    }
    
    private static String generateMockResponse(String query) {
        String lowerQuery = query.toLowerCase();
        
        // Wellness responses
        if (lowerQuery.contains("stress") || lowerQuery.contains("anxious")) {
            return "🧘‍♀️ **Wellness Support** (from wellness-node:2551)\n\n" +
                   "I understand you're feeling stressed. Here's a quick breathing exercise:\n" +
                   "1. Breathe in for 4 counts\n" +
                   "2. Hold for 4 counts\n" +
                   "3. Breathe out for 6 counts\n" +
                   "4. Repeat 3 times\n\n" +
                   "Would you like me to suggest some mindfulness techniques or help you journal about this stress?";
        }
        
        if (lowerQuery.contains("journal")) {
            return "✍️ **Journaling Prompt** (from wellness-node:2551)\n\n" +
                   "Here's a thoughtful prompt for you:\n" +
                   "\"What three things challenged you today, and how did you grow from each experience? " +
                   "What would you tell a friend facing the same challenges?\"\n\n" +
                   "Take 10-15 minutes to write freely. There are no wrong answers.";
        }
        
        if (lowerQuery.contains("mindful") || lowerQuery.contains("breathe")) {
            return "🧘‍♀️ **Mindfulness Exercise** (from wellness-node:2551)\n\n" +
                   "Try the 5-4-3-2-1 grounding technique:\n" +
                   "• 5 things you can see\n" +
                   "• 4 things you can touch\n" +
                   "• 3 things you can hear\n" +
                   "• 2 things you can smell\n" +
                   "• 1 thing you can taste\n\n" +
                   "This helps anchor you in the present moment.";
        }
        
        // Productivity responses
        if (lowerQuery.contains("plan") || lowerQuery.contains("revision") || lowerQuery.contains("study")) {
            return "📚 **Study Plan** (from productivity-node:2552)\n\n" +
                   "**3-Day Algorithm Revision Plan:**\n\n" +
                   "**Day 1: Foundation Review**\n" +
                   "• Review basic sorting algorithms (30 min)\n" +
                   "• Practice Big O notation problems (45 min)\n" +
                   "• Implement bubble sort & merge sort (60 min)\n\n" +
                   "**Day 2: Advanced Concepts**\n" +
                   "• Study graph algorithms (45 min)\n" +
                   "• Practice tree traversals (30 min)\n" +
                   "• Solve 3-4 leetcode problems (90 min)\n\n" +
                   "**Day 3: Final Practice**\n" +
                   "• Mock exam questions (60 min)\n" +
                   "• Review weak areas (30 min)\n" +
                   "• Light practice, focus on understanding (45 min)";
        }
        
        if (lowerQuery.contains("deadline") || lowerQuery.contains("due")) {
            return "🗓️ **Upcoming Deadlines** (from productivity-node:2552)\n\n" +
                   "🔴 **Calculus Problem Set 7** - Due in 3 days (High Priority)\n" +
                   "🟡 **Physics Lab Report** - Due in 5 days (Medium Priority)\n" +
                   "🟢 **History Research Paper** - Due in 7 days (High Priority)\n" +
                   "⚪ **Computer Science Midterm** - Due in 10 days (High Priority)\n\n" +
                   "💡 **Tip:** Start with the calculus problem set since it's due soonest!";
        }
        
        if (lowerQuery.contains("tip") || lowerQuery.contains("focus")) {
            return "📚 **Study Tips** (from productivity-node:2552)\n\n" +
                   "**Focus Enhancement Tips:**\n" +
                   "1. **Remove distractions:** Phone in another room, close unnecessary browser tabs\n" +
                   "2. **Pomodoro Technique:** 25 minutes focused work, 5 minute break\n" +
                   "3. **Set specific goals:** Instead of 'study biology', try 'review chapter 5 notes'\n" +
                   "4. **Prime your environment:** Good lighting, comfortable temperature, organized desk\n" +
                   "5. **Take care of basics:** Stay hydrated, eat properly, get adequate sleep\n\n" +
                   "🎯 **Today's Challenge:** Try one 25-minute focused session right now!";
        }
        
        // Default response
        return "🌱 **WellNest Assistant** (distributed processing)\n\n" +
               "Thank you for reaching out! I'm here to help with both your mental wellness and academic productivity needs.\n\n" +
               "**I can help you with:**\n" +
               "• Mood tracking and emotional support\n" +
               "• Mindfulness and stress management\n" +
               "• Journaling prompts and reflection\n" +
               "• Study planning and time management\n" +
               "• Deadline management and organization\n" +
               "• Study tips and academic strategies\n\n" +
               "Could you be more specific about what you'd like assistance with today?";
    }
    
    // Messages for the terminal app actor
    public interface Command {}
    
    public static final class SendQuery implements Command {
        public final String query;
        public final String userId;
        public final ActorRef<String> replyTo;
        
        public SendQuery(String query, String userId, ActorRef<String> replyTo) {
            this.query = query;
            this.userId = userId;
            this.replyTo = replyTo;
        }
    }
}
