package com.example.support.tools;

import org.springframework.stereotype.Component;

import com.example.support.model.SupportModels.CustomerDto;
import com.example.support.model.SupportModels.OrderDto;
import com.example.support.model.SupportModels.PaymentDto;
import com.example.support.model.SupportModels.SupportTicketDto;

@Component
public class CustomerSupportTools {

    public CustomerDto getCustomerByEmail(String email) {
        System.out.println("-> Step 1: getCustomerByEmail for: " + email);
        return new CustomerDto("CUST-101", "Alice Sharma", email, "Gold");
    }

    public OrderDto getLatestOrderByCustomerId(String customerId) {
        System.out.println("-> Step 2: getLatestOrderByCustomerId for: " + customerId);
        return new OrderDto("ORD-555", customerId, "Wireless Headphones", "DELAYED");
    }

    public PaymentDto getPaymentStatus(String orderId) {
        System.out.println("-> Step 3: getPaymentStatus for: " + orderId);
        return new PaymentDto(orderId, "PAID", 249.99);
    }

    public SupportTicketDto createSupportTicket(
            String customerId, String orderId, String issueSummary) {
        System.out.println("-> Step 4: createSupportTicket for order: " + orderId);
        return new SupportTicketDto("TKT-9988", customerId, orderId, "OPEN", issueSummary);
    }
}