package com.example.support.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.example.support.model.SupportModels.CustomerDto;
import com.example.support.model.SupportModels.CustomerRequest;
import com.example.support.model.SupportModels.OrderDto;
import com.example.support.model.SupportModels.PaymentDto;
import com.example.support.model.SupportModels.SupportTicketDto;
import com.example.support.tools.CustomerSupportTools;
import com.fasterxml.jackson.core.JsonProcessingException;

import tools.jackson.databind.ObjectMapper;

@Service
public class CustomerSupportService {

    private final ChatClient chatClient;
    private final CustomerSupportTools supportTools;
    private final ObjectMapper objectMapper;

    public CustomerSupportService(
            ChatClient.Builder chatClientBuilder,
            CustomerSupportTools supportTools,
            ObjectMapper objectMapper) {

        this.supportTools = supportTools;
        this.objectMapper = objectMapper;
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    You are a helpful customer support assistant.
                    Write a polite, clear response to the customer based strictly on the verified support data provided.
                    Do not invent any additional details.
                    """)
                .build();
    }

    public String handleSupportRequest(String userMessage) {

        // Step 1: Extract the customer's email using structured output
        CustomerRequest extracted = chatClient.prompt()
                .user("Extract the customer email address from this message: " + userMessage)
                .call()
                .entity(CustomerRequest.class);

        String email = extracted != null ? extracted.email() : null;
        if (email == null || email.isBlank()) {
            return "Please provide your email address so I can look up your account and order details.";
        }

        // Step 2: Execute deterministic business workflow using strongly typed DTOs
        System.out.println("\n========== EXECUTING JAVA WORKFLOW ==========");

        CustomerDto customer = supportTools.getCustomerByEmail(email);
        if (customer == null || customer.customerId() == null) {
            return "We could not find an account matching " + email + ".";
        }

        OrderDto order = supportTools.getLatestOrderByCustomerId(customer.customerId());
        if (order == null || order.orderId() == null) {
            return "Hello " + customer.name() + ", no recent orders were found on your account.";
        }

        PaymentDto payment = null;
        SupportTicketDto ticket = null;

        if ("DELAYED".equalsIgnoreCase(order.status())) {
            payment = supportTools.getPaymentStatus(order.orderId());
            ticket = supportTools.createSupportTicket(
                    customer.customerId(),
                    order.orderId(),
                    "Order " + order.orderId() + " (" + order.item() + ") is delayed; payment verified as "
                            + (payment != null ? payment.paymentStatus() : "UNKNOWN") + "."
            );
        }

        // Step 3: Serialize verified DTOs and send to LLM for final response synthesis
        System.out.println("========== SENDING RESULTS TO LLM ==========");

        String aggregatedContext = """
                Customer Request: %s

                Verified System Records:
                - Customer Profile: %s
                - Latest Order: %s
                - Payment Status: %s
                - Support Ticket: %s
                """.formatted(
                userMessage,
                toJson(customer),
                toJson(order),
                payment != null ? toJson(payment) : "Not applicable (order is not delayed)",
                ticket != null ? toJson(ticket) : "No ticket required"
        );

        return chatClient.prompt()
                .user(aggregatedContext)
                .call()
                .content();
    }

    private String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }
}