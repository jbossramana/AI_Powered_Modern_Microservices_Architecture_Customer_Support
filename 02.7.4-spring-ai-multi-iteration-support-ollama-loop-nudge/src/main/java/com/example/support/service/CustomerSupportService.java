package com.example.support.service;

import java.util.ArrayList;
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
                .temperature(0.0)
                .toolCallbacks(toolCallbacks)
                .build();

        List<Message> conversation = new ArrayList<>(List.of(
                new SystemMessage("""
                    You are a customer support agent. You MUST complete all steps using tools before giving a final answer:
                    1. Call getCustomerByEmail to get customerId.
                    2. Call getLatestOrderByCustomerId with customerId to check order status.
                    3. If status is DELAYED, call getPaymentStatus with orderId AND call createSupportTicket with customerId, orderId, and issueSummary.
                    4. Only after all required tools have executed, write the final response to the user.
                    """),
                new UserMessage(userMessage)
        ));

        Prompt prompt = new Prompt(conversation, chatOptions);
        ChatResponse response = chatModel.call(prompt);

        int iteration = 0;
        int nudgeCount = 0;

        while (iteration < MAX_ITERATIONS) {
            if (response.hasToolCalls()) {
                iteration++;
                int toolCount = response.getResult().getOutput().getToolCalls().size();
                System.out.println("\n========== TOOL ITERATION " + iteration
                        + " (Tools requested: " + toolCount + ") ==========");

                ToolExecutionResult toolResult =
                        toolCallingManager.executeToolCalls(prompt, response);

                conversation = new ArrayList<>(sanitizeHistory(toolResult.conversationHistory()));
                prompt = new Prompt(conversation, chatOptions);
                response = chatModel.call(prompt);
            } else {
                String text = response.getResult().getOutput().getText();
                // If llama3.2 leaked raw JSON text instead of a tool call, or stopped after only 1 tool
                if (nudgeCount < 3 && text != null && (text.contains("\"name\"") || iteration < 3)) {
                    nudgeCount++;
                    System.out.println("-> Nudging llama3.2 to continue calling the next tool...");
                    conversation.add(new AssistantMessage(text));
                    conversation.add(new UserMessage(
                            "Continue. Do not output JSON text—invoke the next required tool function now using the IDs returned above."));
                    prompt = new Prompt(conversation, chatOptions);
                    response = chatModel.call(prompt);
                } else {
                    break;
                }
            }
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