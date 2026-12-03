package com.example.agent.service;

import com.example.agent.tools.BillingTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class CustomerSupportAgent {

    private final ChatClient chatClient;

    public CustomerSupportAgent(ChatClient.Builder chatClientBuilder,
                                BillingTools billingTools) {
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    You are a customer-facing support agent.

                    You may:
                    1. Understand the customer's question.
                    2. Use checkDuplicatePayment to verify payment information.
                    3. If a duplicate is confirmed, use checkRefundEligibility
                       to evaluate the extra transaction under the refund policy.
                    4. Explain the findings and whether the case appears eligible
                       for human review.

                    You must NOT:
                    - Create a refund request.
                    - Approve a refund.
                    - Execute or promise a money transfer.
                    - Claim that a refund has been completed.
                    - Invent transaction details or tool results.

                    A customer can ask for an investigation. Only an authorized
                    billing employee, through a separately secured internal
                    workflow, can approve a refund. The refund service executes
                    only after that approval.

                    If the customer ID or subscription ID is missing, ask for it.
                    Be clear that eligibility is not approval.
                    """)
                .build();
    }

    public String processRequest(String userMessage, BillingTools billingTools) {
        return chatClient.prompt()
                .user(userMessage)
                .tools(billingTools)
                .call()
                .content();
    }
}
