package com.example.support.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class AgentToolDemo {
    private final ChatClient chatClient;
    private final ToolCallbackProvider mcpTools;

    public AgentToolDemo(ChatClient.Builder builder, ToolCallbackProvider mcpTools) {
        this.chatClient = builder.build();
        this.mcpTools = mcpTools;
    }

    public String askAgentToInspectBilling(String customerId, String subscriptionId,
                                           String customerQuestion) {
        return chatClient.prompt()
            .system("""
                You are a billing support agent.
                Use the remote Billing MCP tool to verify the subscription before answering.
                Explain what the tool result means. Do not initiate a refund.
                """)
            .user("""
                Customer: %s
                Subscription: %s
                Request: %s
                """.formatted(customerId, subscriptionId, customerQuestion))
            .tools(mcpTools)
            .call()
            .content();
    }
}
