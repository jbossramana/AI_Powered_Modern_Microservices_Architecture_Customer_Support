package com.example.support.service;

import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.support.tools.CustomerSupportTools;

@Service
public class CustomerSupportService {

    private static final int MAX_ITERATIONS = 10;

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    private final ToolCallback[] toolCallbacks;
    private final String model;

    public CustomerSupportService(
            ChatModel chatModel,
            ToolCallingManager toolCallingManager,
            CustomerSupportTools customerSupportTools,
            @Value("${spring.ai.openai.chat.options.model:openai/gpt-oss-120b}") String model) {

        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.toolCallbacks = ToolCallbacks.from(customerSupportTools);
        this.model = model;
    }

    public String chat(String userMessage) {

        OpenAiChatOptions chatOptions = OpenAiChatOptions.builder()
                .model(model)
                .temperature(0.1)
                .toolCallbacks(toolCallbacks)
                .build();

        List<Message> messages = List.of(
                new SystemMessage("""
                    You are a helpful customer support assistant.
                    Use the provided tools to look up customer details, orders, payments, and create support tickets.
                    Never make up IDs or customer data.
                    """),
                new UserMessage(userMessage)
        );

        Prompt prompt = new Prompt(messages, chatOptions);
        ChatResponse response = chatModel.call(prompt);

        int iteration = 0;

        while (response.hasToolCalls() && iteration < MAX_ITERATIONS) {
            iteration++;

            int toolCount = response.getResult().getOutput().getToolCalls().size();
            System.out.println("\n========== TOOL ITERATION " + iteration
                    + " (Tools requested: " + toolCount + ") ==========");

            ToolExecutionResult toolResult =
                    toolCallingManager.executeToolCalls(prompt, response);

            // Rebuild AssistantMessages without metadata so Spring AI 2.0.2
            // does not serialize 'reasoningContent' as 'reasoning_content' to Groq
            List<Message> sanitizedHistory = sanitizeHistory(toolResult.conversationHistory());

            prompt = new Prompt(sanitizedHistory, chatOptions);
            response = chatModel.call(prompt);
        }

        if (response.hasToolCalls()) {
            return "Unable to complete the request within " + MAX_ITERATIONS + " iterations.";
        }

        String answer = response.getResult().getOutput().getText();
        return answer != null ? answer : "Sorry, I could not generate a response.";
    }

   // It strips hidden "thinking" metadata (reasoningContent) out of the AI's past messages while keeping 
   //  its actual text and tool calls intact, preventing Groq's API from crashing on the next turn.
    
    private List<Message> sanitizeHistory(List<Message> history) {
        return history.stream()
                .map(msg -> {
                    if (msg instanceof AssistantMessage am) {
                        return AssistantMessage.builder()
                                .content(am.getText() != null ? am.getText() : "")
                                .toolCalls(am.getToolCalls())
                                .build();
                    }
                    return msg;
                })
                .toList();
    }
}