package com.example.support.model;

public class SupportModels {

    public record CustomerRequest(String email) {}

    public record CustomerDto(
            String customerId,
            String name,
            String email,
            String tier
    ) {}

    public record OrderDto(
            String orderId,
            String customerId,
            String item,
            String status
    ) {}

    public record PaymentDto(
            String orderId,
            String paymentStatus,
            double amount
    ) {}

    public record SupportTicketDto(
            String ticketId,
            String customerId,
            String orderId,
            String status,
            String summary
    ) {}
}