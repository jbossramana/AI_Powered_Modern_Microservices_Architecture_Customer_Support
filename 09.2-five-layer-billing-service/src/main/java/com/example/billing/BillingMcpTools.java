package com.example.billing;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class BillingMcpTools {
    private final BillingController billingController;

    public BillingMcpTools(BillingController billingController) {
        this.billingController = billingController;
    }

    @McpTool(name = "checkDuplicatePayment",
        description = "Check for possible duplicate settled subscription payments for a customer.")
    public Map<String, Object> checkDuplicatePayment(
        @McpToolParam(description = "Customer identifier", required = true) String customerId,
        @McpToolParam(description = "Subscription identifier", required = true) String subscriptionId) {
        return billingController.duplicateCheck(customerId, subscriptionId);
    }

    @McpTool(name = "createRefundRequest",
        description = "Create a simulated refund request. Requires a valid approval reference. Does not move money.")
    public Map<String, Object> createRefundRequest(
        @McpToolParam(description = "Customer identifier", required = true) String customerId,
        @McpToolParam(description = "Original transaction identifier", required = true) String transactionId,
        @McpToolParam(description = "Refund amount in INR", required = true) double amount,
        @McpToolParam(description = "Approval reference from an authorized approver", required = true) String approvalReference) {
        return billingController.createRefund(Map.of(
            "customerId", customerId,
            "transactionId", transactionId,
            "amount", amount,
            "approvalReference", approvalReference
        ));
    }
}
