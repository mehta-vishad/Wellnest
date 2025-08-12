package com.wellnest.cluster;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.wellnest.common.actors.LoggerActor;
import com.wellnest.common.actors.RouterActor;
import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;
import com.wellnest.llm.actors.LLMActor;
import com.wellnest.llm.messages.LLMRequest;
import com.wellnest.productivity.actors.DeadlineActor;
import com.wellnest.productivity.actors.PlannerActor;
import com.wellnest.productivity.actors.StudyTipActor;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.Behaviors;
import akka.cluster.typed.Cluster;

/**
 * Main class for the Productivity Node of the WellNest cluster
 */
public class ProductivityNodeMain {
    
    public static void main(String[] args) {
        String port = args.length > 0 ? args[0] : "2552";
        
        // Load configuration
        Config config = ConfigFactory.parseString(
                "akka.remote.artery.canonical.port=" + port + "\n" +
                "akka.cluster.roles=[\"productivity-node\"]"
                ).withFallback(ConfigFactory.load());
        
        // Create actor system
        ActorSystem<Void> system = ActorSystem.create(
                Behaviors.setup(context -> {
                    String nodeName = "productivity-node-" + port;
                    
                    // Create common actors
                    ActorRef<LogMessage> logger = context.spawn(LoggerActor.create(), "logger");
                    ActorRef<LLMRequest> llmActor = context.spawn(LLMActor.create(), "llm");
                    
                    // Create productivity-specific actors
                    ActorRef<UserQuery> plannerActor = context.spawn(
                            PlannerActor.create(logger, llmActor, nodeName), 
                            "planner");
                    
                    ActorRef<UserQuery> deadlineActor = context.spawn(
                            DeadlineActor.create(logger, llmActor, nodeName), 
                            "deadline");
                    
                    ActorRef<UserQuery> studyTipActor = context.spawn(
                            StudyTipActor.create(logger, llmActor, nodeName), 
                            "study-tip");
                    
                    // Create router actor
                    ActorRef<UserQuery> router = context.spawn(
                            RouterActor.create(logger, nodeName), 
                            "router");
                    
                    // Configure the router with domain actors
                    context.getLog().info("Configuring router with productivity actors");
                    
                    // Join the cluster
                    Cluster cluster = Cluster.get(context.getSystem());
                    
                    logger.tell(new LogMessage("INFO", 
                            "Productivity node started on port " + port, 
                            "ProductivityNodeMain", 
                            nodeName));
                    
                    context.getLog().info("WellNest Productivity Node started on port {}", port);
                    context.getLog().info("Cluster roles: {}", cluster.selfMember().getRoles());
                    
                    return Behaviors.ignore();
                }),
                "WellNestCluster",
                config
        );
        
        // Add shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down Productivity Node...");
            system.terminate();
        }));
    }
}
