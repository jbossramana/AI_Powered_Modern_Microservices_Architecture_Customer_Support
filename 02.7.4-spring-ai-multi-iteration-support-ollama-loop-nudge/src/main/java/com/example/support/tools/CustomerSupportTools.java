package com.example.support.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class CustomerSupportTools {

    @Tool(description = "Get customer profile and customerId by email address.")
    public String getCustomerByEmail(
            @ToolParam(description = "Customer email address") String email) {

        System.out.println("-> Executing getCustomerByEmail for: " + email);
        return "{\"customerId\": \"CUST-101\", \"name\": \"Alice Sharma\", \"tier\": \"Gold\"}";
    }

    @Tool(description = "Get latest order details and orderId using a customerId.")
    public String getLatestOrderByCustomerId(
            @ToolParam(description = "The customerId returned from getCustomerByEmail") String customerId) {

        System.out.println("-> Executing getLatestOrderByCustomerId for: " + customerId);
        return "{\"orderId\": \"ORD-555\", \"item\": \"Wireless Headphones\", \"status\": \"DELAYED\"}";
    }

    @Tool(description = "Get payment status using an orderId.")
    public String getPaymentStatus(
            @ToolParam(description = "The orderId returned from getLatestOrderByCustomerId") String orderId) {

        System.out.println("-> Executing getPaymentStatus for: " + orderId);
        return "{\"orderId\": \"ORD-555\", \"paymentStatus\": \"PAID\", \"amount\": 249.99}";
    }

    @Tool(description = "Create a support ticket for a delayed or problematic order.")
    public String createSupportTicket(
            @ToolParam(description = "The customerId") String customerId,
            @ToolParam(description = "The orderId") String orderId,
            @ToolParam(description = "Summary of the issue") String issueSummary) {

        System.out.println("-> Executing createSupportTicket for order: " + orderId);
        return "{\"ticketId\": \"TKT-9988\", \"status\": \"OPEN\", \"summary\": \"" + issueSummary + "\"}";
    }
}
