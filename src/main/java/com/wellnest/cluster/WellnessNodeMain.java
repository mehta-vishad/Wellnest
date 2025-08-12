package com.wellnest.cluster;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.wellnest.common.actors.LoggerActor;
import com.wellnest.common.actors.RouterActor;
import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;
import com.wellnest.llm.actors.LLMActor;
import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.wellness.actors.JournalingActor;
import com.wellnest.wellness.actors.MindfulnessActor;
import com.wellnest.wellness.actors.MoodTrackerActor;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.Behaviors;
import akka.cluster.typed.Cluster;

/**
 * Main class for the Wellness Node of the WellNest cluster
 */
public class WellnessNodeMain {
    
    public static void main(String[] args) {
        String port = args.length > 0 ? args[0] : "2551";
        
        // Load configuration
        Config config = ConfigFactory.parseString(
                "akka.remote.artery.canonical.port=" + port + "\n" +
                "akka.cluster.roles=[\"wellness-node\"]"
                ).withFallback(ConfigFactory.load());
        
        // Create actor system
        ActorSystem<Void> system = ActorSystem.create(
                Behaviors.setup(context -> {
                    String nodeName = "wellness-node-" + port;
                    
                    // Create common actors
                    ActorRef<LogMessage> logger = context.spawn(LoggerActor.create(), "logger");
                    ActorRef<LLMRequest> llmActor = context.spawn(LLMActor.create(), "llm");
                    
                    // Create wellness-specific actors
                    ActorRef<UserQuery> moodTracker = context.spawn(
                            MoodTrackerActor.create(logger, nodeName), 
                            "mood-tracker");
                    
                    ActorRef<UserQuery> journalingActor = context.spawn(
                            JournalingActor.create(logger, llmActor, nodeName), 
                            "journaling");
                    
                    ActorRef<UserQuery> mindfulnessActor = context.spawn(
                            MindfulnessActor.create(logger, llmActor, nodeName), 
                            "mindfulness");
                    
                    // Create router actor
                    ActorRef<UserQuery> router = context.spawn(
                            RouterActor.create(logger, nodeName), 
                            "router");
                    
                    // Configure the router with domain actors
                    if (router instanceof RouterActor) {
                        // Note: This is a simplified approach. In a real system, you'd use proper actor messaging
                        context.getLog().info("Configuring router with wellness actors");
                    }
                    
                    // Join the cluster
                    Cluster cluster = Cluster.get(context.getSystem());
                    
                    logger.tell(new LogMessage("INFO", 
                            "Wellness node started on port " + port, 
                            "WellnessNodeMain", 
                            nodeName));
                    
                    context.getLog().info("WellNest Wellness Node started on port {}", port);
                    context.getLog().info("Cluster roles: {}", cluster.selfMember().getRoles());
                    
                    return Behaviors.ignore();
                }),
                "WellNestCluster",
                config
        );
        
        // Add shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down Wellness Node...");
            system.terminate();
        }));
    }
}
