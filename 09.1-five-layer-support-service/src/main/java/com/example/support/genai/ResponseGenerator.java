package com.example.support.genai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class ResponseGenerator {
    private final ChatClient chatClient;

    public ResponseGenerator(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String generate(String ticket, String category, String priority,
                           String sentiment, String ragContext, String billingResult,
                           String workflowStatus) {
        return chatClient.prompt()
            .system("""
                You are an enterprise customer support assistant.
                Be concise, empathetic and factual.
                Use only the supplied ticket, policy and verified billing result.
                Never say a refund has been completed unless the billing result explicitly confirms completion.
                If approval is pending, say that the case is under review.
                Do not invent dates, transaction details or commitments.
                """)
            .user("""
                Customer ticket: %s
                Category: %s
                Priority: %s
                Sentiment: %s
                Retrieved policy:
                %s
                Billing verification:
                %s
                Workflow status: %s

                Draft the customer-facing response.
                """.formatted(ticket, category, priority, sentiment,
                    ragContext, billingResult, workflowStatus))
            .call().content();
    }
}
