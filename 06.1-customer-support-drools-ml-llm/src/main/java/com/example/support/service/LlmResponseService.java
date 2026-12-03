
package com.example.support.service;

import com.example.support.model.TicketFacts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class LlmResponseService {

    private static final Logger log =
            LoggerFactory.getLogger(LlmResponseService.class);

    private final ChatClient chatClient;

    public LlmResponseService(ChatClient.Builder builder) {
        chatClient = builder.build();
    }

    // Single Spring AI Tool
    @Tool(description = """
        Retrieve the actual ticket processing decisions
        produced by the ML classifier and Drools.
        Returns category, priority, assigned team,
        escalation and human approval requirements.
        """)
    public String checkTicketStatus(ToolContext context) {

        log.info("======================================");
        log.info("SPRING AI TOOL INVOKED: checkTicketStatus");
        log.info("======================================");

        TicketFacts f = (TicketFacts)
                context.getContext().get("ticketFacts");

        if (f == null) {
            log.error("TicketFacts not found in ToolContext");
            return "Ticket processing information unavailable.";
        }

        String result = """
            Category: %s
            Priority: %s
            Confidence: %s
            Assigned Team: %s
            Escalation Required: %s
            Human Approval Required: %s
            Reason: %s
            """.formatted(
                f.getCategory(),
                f.getPriority(),
                f.getConfidence(),
                f.getAssignedTeam(),
                f.isEscalate(),
                f.isHumanApprovalRequired(),
                f.getReason()
        );

        log.info("TOOL RESPONSE:");
        log.info("\n{}", result);
        log.info("======================================");

        return result;
    }

    public String draftReply(
            String ticketText,
            TicketFacts f) {

        log.info("Starting LLM response generation");
        log.info("Ticket category: {}", f.getCategory());
        log.info("Ticket priority: {}", f.getPriority());

        String prompt = """
            You are an enterprise customer support assistant.

            Draft a concise and professional response.

            Instructions:

            1. Acknowledge the customer's issue.
            2. Invoke checkTicketStatus tool to retrieve
               the actual application processing decisions.
            3. Follow the decisions returned by the tool.
            4. Do not claim that a fix is complete.
            5. Do not invent resolution timelines.
            6. If human approval is required, explain
               that the request needs human review.
            7. Never override business decisions.

            Customer Ticket:
            %s
            """.formatted(ticketText);

        String answer = chatClient.prompt()
                .user(prompt)
                .tools(this)
                .toolContext(Map.of("ticketFacts", f))
                .call()
                .content();

        if (answer == null || answer.isBlank()) {
            log.warn("LLM returned empty response");

            return "Thank you for reporting this issue. " +
                    "Our support team will review it.";
        }

        log.info("LLM CUSTOMER RESPONSE GENERATED");

        return answer;
    }
}
