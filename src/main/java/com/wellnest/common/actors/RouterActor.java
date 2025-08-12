package com.wellnest.common.actors;

import akka.actor.typed.ActorRef;
import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;
import akka.cluster.typed.Cluster;
import com.wellnest.common.messages.LogMessage;
import com.wellnest.common.messages.UserQuery;

import java.util.Set;

/**
 * RouterActor routes queries to appropriate domain actors or forwards to other nodes
 */
public class RouterActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final String nodeName;
    private final Set<String> nodeRoles;
    
    // Domain-specific actors (will be set by the node implementations)
    private ActorRef<UserQuery> moodTracker;
    private ActorRef<UserQuery> journalingActor;
    private ActorRef<UserQuery> mindfulnessActor;
    private ActorRef<UserQuery> plannerActor;
    private ActorRef<UserQuery> deadlineActor;
    private ActorRef<UserQuery> studyTipActor;
    
    // Remote router reference for forwarding
    private ActorRef<UserQuery> remoteRouter;
    
    public static Behavior<UserQuery> create(ActorRef<LogMessage> logger, String nodeName) {
        return Behaviors.setup(context -> new RouterActor(context, logger, nodeName));
    }
    
    private RouterActor(ActorContext<UserQuery> context, ActorRef<LogMessage> logger, String nodeName) {
        super(context);
        this.logger = logger;
        this.nodeName = nodeName;
        this.nodeRoles = Cluster.get(context.getSystem()).selfMember().getRoles();
        
        getContext().getLog().info("RouterActor started on node: {}", nodeName);
        
        // Log startup
        logger.tell(new LogMessage("INFO", "RouterActor started", "RouterActor", nodeName));
    }
    
    public void setDomainActors(
            ActorRef<UserQuery> moodTracker,
            ActorRef<UserQuery> journalingActor,
            ActorRef<UserQuery> mindfulnessActor,
            ActorRef<UserQuery> plannerActor,
            ActorRef<UserQuery> deadlineActor,
            ActorRef<UserQuery> studyTipActor) {
        this.moodTracker = moodTracker;
        this.journalingActor = journalingActor;
        this.mindfulnessActor = mindfulnessActor;
        this.plannerActor = plannerActor;
        this.deadlineActor = deadlineActor;
        this.studyTipActor = studyTipActor;
    }
    
    public void setRemoteRouter(ActorRef<UserQuery> remoteRouter) {
        this.remoteRouter = remoteRouter;
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        // Log incoming message
        logger.tell(new LogMessage("INFO", 
                "Received query: " + query.query, 
                "RouterActor", 
                nodeName));
        
        String domain = detectDomain(query.query);
        
        if (shouldHandleLocally(domain)) {
            routeLocally(query, domain);
            logger.tell(new LogMessage("INFO", 
                    "Routed locally to " + domain + " domain", 
                    "RouterActor", 
                    nodeName));
        } else {
            forwardToRemoteNode(query, domain);
            logger.tell(new LogMessage("INFO", 
                    "Forwarded to remote node for " + domain + " domain", 
                    "RouterActor", 
                    nodeName));
        }
        
        return this;
    }
    
    private String detectDomain(String query) {
        String lowerQuery = query.toLowerCase();
        
        // Wellness keywords
        if (lowerQuery.contains("mood") || lowerQuery.contains("feeling") || 
            lowerQuery.contains("emotion") || lowerQuery.contains("stress") ||
            lowerQuery.contains("anxious") || lowerQuery.contains("sad") ||
            lowerQuery.contains("happy") || lowerQuery.contains("journal") ||
            lowerQuery.contains("mindful") || lowerQuery.contains("breathe") ||
            lowerQuery.contains("meditation") || lowerQuery.contains("relax")) {
            return "wellness";
        }
        
        // Productivity keywords
        if (lowerQuery.contains("study") || lowerQuery.contains("exam") ||
            lowerQuery.contains("deadline") || lowerQuery.contains("plan") ||
            lowerQuery.contains("assignment") || lowerQuery.contains("project") ||
            lowerQuery.contains("schedule") || lowerQuery.contains("revision") ||
            lowerQuery.contains("tip") || lowerQuery.contains("learn") ||
            lowerQuery.contains("focus") || lowerQuery.contains("productive")) {
            return "productivity";
        }
        
        // Default to wellness if unclear
        return "wellness";
    }
    
    private boolean shouldHandleLocally(String domain) {
        if (domain.equals("wellness")) {
            return nodeRoles.contains("wellness-node");
        } else if (domain.equals("productivity")) {
            return nodeRoles.contains("productivity-node");
        }
        return false;
    }
    
    private void routeLocally(UserQuery query, String domain) {
        String lowerQuery = query.query.toLowerCase();
        
        if (domain.equals("wellness")) {
            // Route to specific wellness actors
            if (lowerQuery.contains("mood") || lowerQuery.contains("feeling")) {
                if (moodTracker != null) moodTracker.tell(query);
            } else if (lowerQuery.contains("journal") || lowerQuery.contains("write")) {
                if (journalingActor != null) journalingActor.tell(query);
            } else if (lowerQuery.contains("mindful") || lowerQuery.contains("breathe") || 
                       lowerQuery.contains("stress") || lowerQuery.contains("relax")) {
                if (mindfulnessActor != null) mindfulnessActor.tell(query);
            } else {
                // Default to mood tracker for wellness
                if (moodTracker != null) moodTracker.tell(query);
            }
        } else if (domain.equals("productivity")) {
            // Route to specific productivity actors
            if (lowerQuery.contains("plan") || lowerQuery.contains("schedule")) {
                if (plannerActor != null) plannerActor.tell(query);
            } else if (lowerQuery.contains("deadline") || lowerQuery.contains("due")) {
                if (deadlineActor != null) deadlineActor.tell(query);
            } else if (lowerQuery.contains("tip") || lowerQuery.contains("help") ||
                       lowerQuery.contains("study") || lowerQuery.contains("learn")) {
                if (studyTipActor != null) studyTipActor.tell(query);
            } else {
                // Default to planner for productivity
                if (plannerActor != null) plannerActor.tell(query);
            }
        }
    }
    
    private void forwardToRemoteNode(UserQuery query, String domain) {
        if (remoteRouter != null) {
            // Use forward to preserve original sender
            getContext().getLog().info("Forwarding query to remote node");
            remoteRouter.tell(query);
        } else {
            // Fallback: send error response if remote router not available
            query.replyTo.tell("Sorry, the " + domain + " service is currently unavailable.");
        }
    }
}
