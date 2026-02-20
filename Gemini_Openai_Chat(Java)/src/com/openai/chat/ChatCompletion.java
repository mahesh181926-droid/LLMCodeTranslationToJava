package com.openai.chat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.output.Response;

/**
 * Mimics openai.ChatCompletion.create(), but routes to Gemini via LangChain4j.
 */
public class ChatCompletion {

    /**
     * Creates a chat completion response using the Google Gemini model via LangChain4j.
     *
     * @param model Gemini model name (e.g., 'gemini-pro')
     * @param messages List of maps with 'role' and 'content' keys, mimicking OpenAI message format.
     * @param temperature Sampling temperature (0.0 to 1.0)
     * @param maxTokens Max tokens in response
     * @param apiKey Google Generative AI API Key. It's recommended to manage API keys securely,
     *               e.g., via environment variables, rather than hardcoding.
     * @return A map mimicking the OpenAI ChatCompletion response structure.
     */
    public static Map<String, Object> create(String model,
                                             List<Map<String, String>> messages,
                                             double temperature, // Python float -> Java double
                                             int maxTokens,
                                             String apiKey) {
        // Prepare LangChain4j Gemini Chat Model
        // LangChain4j uses a builder pattern for model configuration.
        ChatLanguageModel chat = GoogleAiGeminiChatModel.builder()
                .modelName(model)
                .temperature(temperature)
                .maxOutputTokens(maxTokens) // Corresponds to Python's max_output_tokens
                .apiKey(apiKey)
                // .logRequests(true) // Optional: for debugging
                // .logResponses(true) // Optional: for debugging
                .build();

        // Convert OpenAI-style messages (List<Map<String, String>>) to LangChain4j messages (List<ChatMessage>)
        List<ChatMessage> lcMessages = new ArrayList<>();
        for (Map<String, String> msg : messages) {
            String role = msg.get("role");
            String content = msg.get("content");

            if ("system".equals(role)) { // Use .equals() for String comparison in Java
                lcMessages.add(SystemMessage.from(content));
            } else if ("user".equals(role)) {
                lcMessages.add(UserMessage.from(content));
            } else {
                // Gemini may not support 'assistant' as input for some models,
                // or it might expect a different format. As per Python, we skip it.
                // If you need to include 'assistant' messages for multi-turn conversations,
                // you might need to use AiMessage.from(content) if the model supports it as input.
                System.out.println("Warning: Skipping unsupported message role: " + role);
            }
        }

        Response<AiMessage> responseContent = null;
        try {
            // Get Gemini response
            // LangChain4j's generate method for ChatLanguageModel directly returns the content string
            responseContent = chat.generate(lcMessages);
        } catch (Exception e) {
            System.err.println("Error calling Gemini model: " + e.getMessage());
            // You might want to throw a custom exception or return an error response
            // For now, we'll return an error-like structure or null content.
            // Or re-throw: throw new RuntimeException("Failed to get chat completion", e);
        }


        // Format response to mimic OpenAI
        Map<String, Object> choicesMessage = new HashMap<>();
        choicesMessage.put("role", "assistant");
        choicesMessage.put("content", responseContent);

        Map<String, Object> choice = new HashMap<>();
        choice.put("index", 0);
        choice.put("message", choicesMessage);
        choice.put("finish_reason", "stop"); // Using "stop" string for mimicry

        List<Map<String, Object>> choices = new ArrayList<>();
        choices.add(choice);

        Map<String, Object> usage = new HashMap<>();
        usage.put("prompt_tokens", null); // LangChain4j doesn't easily expose token counts directly in this simple call
        usage.put("completion_tokens", null);
        usage.put("total_tokens", null);

        Map<String, Object> finalResponse = new HashMap<>();
        finalResponse.put("id", "chatcmpl-gemini");
        finalResponse.put("object", "chat-completion");
        finalResponse.put("created", System.currentTimeMillis() / 1000); // Current Unix timestamp
        finalResponse.put("model", model);
        finalResponse.put("choices", choices);
        finalResponse.put("usage", usage);

        return finalResponse;
    }
    
    
    //main method
    @SuppressWarnings("unchecked")
	public static void main(String[] args) {
        // !!! REPLACE WITH YOUR ACTUAL GOOGLE_API_KEY !!!
        // It's highly recommended to use environment variables for API keys:
        // String apiKey = System.getenv("GOOGLE_API_KEY");
        String apiKey = "AIzaSyABwoDPRHAo0he5CazlsZ_WasGLrj7-p3c"; // DON'T COMMIT THIS!

        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_GOOGLE_GENERATIVE_AI_API_KEY")) {
            System.err.println("Error: GOOGLE_API_KEY is not set. Please provide your API key.");
            return;
        }

        // Prepare messages in OpenAI-style format
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", "You are a helpful assistant.");
        messages.add(systemMessage);

        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", "What is the capital of France?");
        messages.add(userMessage);

        // Call the create method
        Map<String, Object> completionResponse = ChatCompletion.create(
                "gemini-2.5-flash", // Or "gemini-1.5-pro-latest", etc.
                messages,
                0.7,   // temperature
                1024,  // maxTokens
                apiKey
        );

        // Print the response
        System.out.println("Gemini Chat Completion Response (mimicking OpenAI):");
        System.out.println(completionResponse);

        // Access the content
        if (completionResponse != null && completionResponse.containsKey("choices")) {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) completionResponse.get("choices");
            if (!choices.isEmpty()) {
                Map<String, Object> firstChoice = choices.get(0);
                Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                Response<AiMessage> content = (Response<AiMessage>) message.get("content");
                AiMessage msg = (AiMessage) content.content();
                System.out.println("\nAssistant's content: " + msg.text());
            }
        }
    }
    
}
