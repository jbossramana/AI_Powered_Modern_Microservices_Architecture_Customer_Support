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
import org.springframework.ai.ollama.api.OllamaChatOptions;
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
            @Value("${spring.ai.ollama.chat.options.model:llama3.2:latest}") String model) {

        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.toolCallbacks = ToolCallbacks.from(customerSupportTools);
        this.model = model;
    }

    public String chat(String userMessage) {

        OllamaChatOptions chatOptions = OllamaChatOptions.builder()
                .model(model)
                .temperature(0.1)
                .toolCallbacks(toolCallbacks)
                .build();

        List<Message> messages = List.of(
                new SystemMessage("""
                    You are a customer support tool-calling assistant.
                    Always invoke the registered function tools to gather data.
                    Never write JSON tool calls in plain text and never invent IDs.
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

            // Strip any plain-text narration from AssistantMessages with tool calls
            // so llama3.2 stays in native tool-calling mode on turn 2+
            List<Message> cleanHistory = sanitizeHistory(toolResult.conversationHistory());

            prompt = new Prompt(cleanHistory, chatOptions);
            response = chatModel.call(prompt);
        }

        if (response.hasToolCalls()) {
            return "Unable to complete the request within " + MAX_ITERATIONS + " iterations.";
        }

        String answer = response.getResult().getOutput().getText();
        return answer != null ? answer : "Sorry, I could not generate a response.";
    }

    private List<Message> sanitizeHistory(List<Message> history) {
        return history.stream()
                .map(msg -> {
                    if (msg instanceof AssistantMessage am && am.hasToolCalls()) {
                        return AssistantMessage.builder()
                                .content("")
                                .toolCalls(am.getToolCalls())
                                .build();
                    }
                    return msg;
                })
                .toList();
    }
}
