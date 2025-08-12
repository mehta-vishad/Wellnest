package com.wellnest.llm.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * OpenAI Service for calling GPT-4.1-nano API
 */
public class OpenAIService {
    
    private static final Logger logger = LoggerFactory.getLogger(OpenAIService.class);
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-4.1-nano";
    
    private final OkHttpClient client;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final boolean mockMode;
    
    public OpenAIService() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
        
        // Try to load API key from .env file, fallback to environment variable
        String envApiKey = loadApiKeyFromEnvFile();
        if (envApiKey == null) {
            envApiKey = System.getenv("OPENAI_API_KEY");
        }
        
        this.apiKey = envApiKey;
        this.mockMode = (apiKey == null || apiKey.trim().isEmpty());
        
        if (mockMode) {
            logger.warn("OPENAI_API_KEY not found - running in mock mode");
        } else {
            logger.info("OpenAI service initialized with API key");
        }
    }
    
    /**
     * Load API key from .env file
     */
    private String loadApiKeyFromEnvFile() {
        try {
            Path envFile = Paths.get(".env");
            if (Files.exists(envFile)) {
                String content = Files.readString(envFile);
                for (String line : content.split("\n")) {
                    line = line.trim();
                    if (line.startsWith("OPENAI_API_KEY=") && !line.startsWith("#")) {
                        String key = line.substring("OPENAI_API_KEY=".length()).trim();
                        if (!key.isEmpty()) {
                            logger.info("Loaded OPENAI_API_KEY from .env file");
                            return key;
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Could not read .env file: {}", e.getMessage());
        }
        return null;
    }
    
    public String generateResponse(String prompt, String context) throws IOException {
        if (mockMode) {
            return generateMockResponse(prompt, context);
        }
        
        return callOpenAI(prompt, context);
    }
    
    private String callOpenAI(String prompt, String context) throws IOException {
        String systemMessage = "You are WellNest, an AI assistant that helps with mental wellness and academic productivity.";
        String userMessage = context != null ? context + "\n\n" + prompt : prompt;
        
        String requestBody = String.format("""
            {
                "model": "%s",
                "messages": [
                    {"role": "system", "content": "%s"},
                    {"role": "user", "content": "%s"}
                ],
                "max_tokens": 150,
                "temperature": 0.7
            }""", MODEL, systemMessage, escapeJson(userMessage));
        
        Request request = new Request.Builder()
                .url(OPENAI_API_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.get("application/json")))
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("OpenAI API call failed: " + response.code() + " " + response.message());
            }
            
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("OpenAI API returned empty response body");
            }
            
            String responseBody = body.string();
            JsonNode jsonNode = objectMapper.readTree(responseBody);
            
            return jsonNode.path("choices")
                    .path(0)
                    .path("message")
                    .path("content")
                    .asText("Sorry, I couldn't generate a response.");
        }
    }
    
    private String generateMockResponse(String prompt, String context) {
        String lowerPrompt = prompt.toLowerCase();
        
        // Mock responses based on keywords
        if (lowerPrompt.contains("mood") || lowerPrompt.contains("feeling")) {
            return "I understand you're checking in on your mood. It's great that you're taking time for self-reflection. How are you feeling right now?";
        }
        
        if (lowerPrompt.contains("journal") || lowerPrompt.contains("write")) {
            return "Here's a journaling prompt for you: 'What three things brought you joy today, no matter how small?' Take a few minutes to reflect and write about them.";
        }
        
        if (lowerPrompt.contains("mindful") || lowerPrompt.contains("breathe") || lowerPrompt.contains("stress")) {
            return "Try this quick mindfulness exercise: Take 4 deep breaths, counting to 4 on the inhale and 6 on the exhale. Focus only on the sensation of breathing.";
        }
        
        if (lowerPrompt.contains("study") || lowerPrompt.contains("plan") || lowerPrompt.contains("exam")) {
            return "For effective studying, try the Pomodoro technique: 25 minutes of focused study followed by a 5-minute break. Break your material into manageable chunks.";
        }
        
        if (lowerPrompt.contains("deadline") || lowerPrompt.contains("due")) {
            return "I see you're asking about deadlines. Here are some upcoming mock deadlines: Math Assignment (3 days), History Essay (1 week), Science Project (2 weeks).";
        }
        
        if (lowerPrompt.contains("tip") || lowerPrompt.contains("help")) {
            return "Here's a helpful tip: Create a dedicated study space free from distractions. Use active recall techniques like flashcards or explaining concepts out loud.";
        }
        
        return "Thank you for reaching out to WellNest! I'm here to help with your mental wellness and academic productivity needs. Could you be more specific about what you'd like assistance with?";
    }
    
    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
