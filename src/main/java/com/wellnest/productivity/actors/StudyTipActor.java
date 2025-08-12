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
import java.util.concurrent.CompletionStage;

/**
 * StudyTipActor provides study methods and academic advice using ask pattern with LLMActor
 */
public class StudyTipActor extends AbstractBehavior<UserQuery> {
    
    private final ActorRef<LogMessage> logger;
    private final ActorRef<LLMRequest> llmActor;
    private final String nodeName;
    
    public static Behavior<UserQuery> create(
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        return Behaviors.setup(context -> new StudyTipActor(context, logger, llmActor, nodeName));
    }
    
    private StudyTipActor(
            ActorContext<UserQuery> context, 
            ActorRef<LogMessage> logger, 
            ActorRef<LLMRequest> llmActor, 
            String nodeName) {
        super(context);
        this.logger = logger;
        this.llmActor = llmActor;
        this.nodeName = nodeName;
        
        getContext().getLog().info("StudyTipActor started");
        logger.tell(new LogMessage("INFO", "StudyTipActor started", "StudyTipActor", nodeName));
    }
    
    @Override
    public Receive<UserQuery> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .build();
    }
    
    private Behavior<UserQuery> onUserQuery(UserQuery query) {
        logger.tell(new LogMessage("INFO", 
                "Processing study tip query: " + query.query, 
                "StudyTipActor", 
                nodeName));
        
        // Check if it's a general tip request or subject-specific
        if (isGeneralTipRequest(query.query)) {
            query.replyTo.tell(getGeneralStudyTip());
        } else {
            generatePersonalizedTips(query);
        }
        
        return this;
    }
    
    private boolean isGeneralTipRequest(String query) {
        String lowerQuery = query.toLowerCase();
        return lowerQuery.equals("tip") || 
               lowerQuery.equals("study tip") || 
               lowerQuery.equals("help me study") ||
               lowerQuery.equals("study better");
    }
    
    private String getGeneralStudyTip() {
        String[] tips = {
            "📚 **Active Recall**: Test yourself regularly instead of just re-reading notes. " +
            "Quiz yourself or explain concepts out loud to identify knowledge gaps.",
            
            "📚 **Pomodoro Technique**: Study for 25 minutes, then take a 5-minute break. " +
            "After 4 cycles, take a longer 15-30 minute break.",
            
            "📚 **Spaced Repetition**: Review material at increasing intervals. " +
            "Study new material today, review tomorrow, then in 3 days, then a week later.",
            
            "📚 **Feynman Technique**: Explain concepts in simple terms as if teaching a child. " +
            "If you can't explain it simply, you don't understand it well enough.",
            
            "📚 **Environment Optimization**: Find a quiet, dedicated study space with good lighting. " +
            "Remove distractions and keep your phone in another room.",
            
            "📚 **Mind Mapping**: Create visual connections between concepts. " +
            "This helps you see the big picture and remember relationships between ideas."
        };
        
        int randomIndex = (int) (Math.random() * tips.length);
        return tips[randomIndex];
    }
    
    private void generatePersonalizedTips(UserQuery query) {
        String prompt = buildStudyTipPrompt(query.query);
        String context = "Provide specific, actionable study advice tailored to the student's needs.";
        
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
                        "StudyTipActor", 
                        nodeName));
                query.replyTo.tell(getFallbackStudyTip(query.query));
            } else if (llmResponse.success) {
                query.replyTo.tell("📚 **Study Tips**: " + llmResponse.response);
            } else {
                logger.tell(new LogMessage("WARN", 
                        "LLM returned error: " + llmResponse.error, 
                        "StudyTipActor", 
                        nodeName));
                query.replyTo.tell(getFallbackStudyTip(query.query));
            }
        });
    }
    
    private String buildStudyTipPrompt(String query) {
        String lowerQuery = query.toLowerCase();
        
        // Subject-specific tips
        if (lowerQuery.contains("math") || lowerQuery.contains("calculus") || lowerQuery.contains("algebra")) {
            return "Provide specific study tips for mathematics. Include practice strategies, " +
                   "problem-solving approaches, and ways to understand mathematical concepts better.";
        }
        
        if (lowerQuery.contains("science") || lowerQuery.contains("physics") || 
            lowerQuery.contains("chemistry") || lowerQuery.contains("biology")) {
            return "Give study tips for science subjects. Include laboratory work, " +
                   "understanding scientific concepts, and memorizing scientific facts.";
        }
        
        if (lowerQuery.contains("history") || lowerQuery.contains("social studies")) {
            return "Provide study strategies for history and social studies. Include techniques for " +
                   "remembering dates, understanding cause and effect, and analyzing historical events.";
        }
        
        if (lowerQuery.contains("language") || lowerQuery.contains("english") || lowerQuery.contains("literature")) {
            return "Give study tips for language arts and literature. Include reading comprehension, " +
                   "writing skills, vocabulary building, and literary analysis techniques.";
        }
        
        if (lowerQuery.contains("programming") || lowerQuery.contains("computer science") || lowerQuery.contains("coding")) {
            return "Provide study tips for programming and computer science. Include coding practice, " +
                   "debugging strategies, and understanding algorithms and data structures.";
        }
        
        // Study method specific
        if (lowerQuery.contains("memory") || lowerQuery.contains("memorize") || lowerQuery.contains("remember")) {
            return "Give memory enhancement techniques for studying. Include mnemonics, " +
                   "visualization, and spaced repetition strategies.";
        }
        
        if (lowerQuery.contains("concentration") || lowerQuery.contains("focus")) {
            return "Provide tips for improving concentration and focus while studying. " +
                   "Include environment setup, attention management, and dealing with distractions.";
        }
        
        if (lowerQuery.contains("note") || lowerQuery.contains("notes")) {
            return "Give effective note-taking strategies. Include different note-taking methods, " +
                   "organization techniques, and ways to review notes effectively.";
        }
        
        if (lowerQuery.contains("exam") || lowerQuery.contains("test") || lowerQuery.contains("quiz")) {
            return "Provide exam preparation and test-taking strategies. Include study schedules, " +
                   "practice techniques, and managing test anxiety.";
        }
        
        if (lowerQuery.contains("motivation") || lowerQuery.contains("motivated")) {
            return "Give advice on staying motivated while studying. Include goal setting, " +
                   "reward systems, and maintaining long-term academic motivation.";
        }
        
        // General study improvement
        return "Provide general study tips and techniques to improve academic performance. " +
               "Include practical strategies that can be applied across different subjects.";
    }
    
    private String getFallbackStudyTip(String query) {
        String lowerQuery = query.toLowerCase();
        
        if (lowerQuery.contains("math") || lowerQuery.contains("calculus") || lowerQuery.contains("algebra")) {
            return "📚 **Math Study Tips:**\n\n" +
                   "1. **Practice daily:** Math is like a muscle - use it or lose it\n" +
                   "2. **Start with examples:** Work through sample problems before attempting homework\n" +
                   "3. **Show your work:** Write every step, even if it seems obvious\n" +
                   "4. **Check your answers:** Substitute back into original equations when possible\n" +
                   "5. **Form study groups:** Explaining math to others reinforces your understanding\n" +
                   "6. **Use multiple resources:** Textbook, online videos, and practice problems";
        }
        
        if (lowerQuery.contains("memory") || lowerQuery.contains("memorize") || lowerQuery.contains("remember")) {
            return "📚 **Memory Enhancement Tips:**\n\n" +
                   "1. **Spaced repetition:** Review at increasing intervals (1 day, 3 days, 1 week)\n" +
                   "2. **Create associations:** Link new info to things you already know\n" +
                   "3. **Use mnemonics:** 'Roy G. Biv' for rainbow colors, etc.\n" +
                   "4. **Visual aids:** Draw diagrams, mind maps, or flowcharts\n" +
                   "5. **Teach someone else:** Explaining helps cement the information\n" +
                   "6. **Sleep well:** Memory consolidation happens during sleep";
        }
        
        if (lowerQuery.contains("concentration") || lowerQuery.contains("focus")) {
            return "📚 **Focus & Concentration Tips:**\n\n" +
                   "1. **Remove distractions:** Phone in another room, close unnecessary tabs\n" +
                   "2. **Set specific goals:** 'Read chapter 5' vs 'study biology'\n" +
                   "3. **Use timers:** 25-50 minute focused sessions with breaks\n" +
                   "4. **Prime your environment:** Good lighting, comfortable temperature\n" +
                   "5. **Take care of basics:** Eat, hydrate, and rest before studying\n" +
                   "6. **Start with easiest task:** Build momentum with quick wins";
        }
        
        if (lowerQuery.contains("exam") || lowerQuery.contains("test") || lowerQuery.contains("quiz")) {
            return "📚 **Exam Preparation Tips:**\n\n" +
                   "1. **Start early:** Begin reviewing at least a week before\n" +
                   "2. **Practice tests:** Simulate exam conditions when possible\n" +
                   "3. **Review mistakes:** Understand why you got questions wrong\n" +
                   "4. **Study groups:** Quiz each other and share different perspectives\n" +
                   "5. **Summarize key points:** Create cheat sheets (even if you can't use them)\n" +
                   "6. **Manage anxiety:** Deep breathing, positive self-talk, adequate sleep";
        }
        
        // Default fallback
        return "📚 **Universal Study Tips:**\n\n" +
               "1. **Active learning:** Summarize, question, and connect ideas\n" +
               "2. **Regular schedule:** Consistent daily study time\n" +
               "3. **Take breaks:** Your brain needs rest to process information\n" +
               "4. **Stay organized:** Clean workspace, organized notes and materials\n" +
               "5. **Mix subjects:** Alternate between different topics to stay engaged\n" +
               "6. **Reward progress:** Celebrate small wins to maintain motivation";
    }
}
