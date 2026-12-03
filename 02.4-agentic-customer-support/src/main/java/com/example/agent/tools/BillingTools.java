package com.example.agent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class BillingTools {

    @Tool(description = "Check whether a customer has duplicate successful payments for a subscription. This is a read-only verification operation.")
    public String checkDuplicatePayment(String customerId, String subscriptionId) {
        if ("C1001".equals(customerId) && "SUB1001".equals(subscriptionId)) {
            return """
                {
                  "customerId": "C1001",
                  "subscriptionId": "SUB1001",
                  "possibleDuplicate": true,
                  "transactions": [
                    {"transactionId": "TX101", "amount": 5000, "status": "SUCCESS"},
                    {"transactionId": "TX102", "amount": 5000, "status": "SUCCESS"}
                  ],
                  "extraPaymentTransactionId": "TX102"
                }
                """;
        }

        return """
            {
              "customerId": "%s",
              "subscriptionId": "%s",
              "possibleDuplicate": false,
              "transactions": []
            }
            """.formatted(customerId, subscriptionId);
    }

    @Tool(description = "Evaluate whether a verified duplicate transaction meets refund policy. This is read-only: it must not create a refund request, approve a refund, or transfer money.")
    public String checkRefundEligibility(String customerId,
                                         String transactionId,
                                         double amount) {
        // Demo policy result. In a real system, call the authoritative
        // refund-policy service and validate transaction ownership/status.
        if ("C1001".equals(customerId)
                && "TX102".equals(transactionId)
                && amount == 5000.0) {
            return """
                {
                  "customerId": "C1001",
                  "transactionId": "TX102",
                  "amount": 5000,
                  "eligible": true,
                  "approvalRequired": true,
                  "message": "Duplicate payment meets the demo eligibility rules. An authorized billing employee must review and approve it."
                }
                """;
        }

        return """
            {
              "eligible": false,
              "approvalRequired": true,
              "message": "Eligibility could not be confirmed by the demo policy."
            }
            """;
    }
}
