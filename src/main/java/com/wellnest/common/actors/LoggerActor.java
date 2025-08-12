package com.wellnest.common.actors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.wellnest.common.messages.LogMessage;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.AbstractBehavior;
import akka.actor.typed.javadsl.ActorContext;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.javadsl.Receive;

/**
 * LoggerActor handles all logging in the system using tell (fire-and-forget) pattern
 */
public class LoggerActor extends AbstractBehavior<LogMessage> {
    
    private final Logger logger = LoggerFactory.getLogger(LoggerActor.class);
    
    public static Behavior<LogMessage> create() {
        return Behaviors.setup(LoggerActor::new);
    }
    
    private LoggerActor(ActorContext<LogMessage> context) {
        super(context);
        getContext().getLog().info("LoggerActor started");
    }
    
    @Override
    public Receive<LogMessage> createReceive() {
        return newReceiveBuilder()
                .onMessage(LogMessage.class, this::onLogMessage)
                .build();
    }
    
    private Behavior<LogMessage> onLogMessage(LogMessage message) {
        // Log to console and file based on level
        switch (message.level.toUpperCase()) {
            case "INFO":
                logger.info(message.toString());
                break;
            case "WARN":
                logger.warn(message.toString());
                break;
            case "ERROR":
                logger.error(message.toString());
                break;
            case "DEBUG":
                logger.debug(message.toString());
                break;
            default:
                logger.info(message.toString());
                break;
        }
        
        return this;
    }
}
