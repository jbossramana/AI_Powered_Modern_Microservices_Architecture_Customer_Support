package com.example.support.dto;

public record SupportResponse(
        String ticketId,
        String category,
        String priority,
        String sentiment,
        String billingVerificationStatus,
        String duplicatePaymentStatus,
        String refundStatus,
        boolean humanApprovalRequired,
        String workflowStatus,
        String customerResponse,
        String note
) {
}