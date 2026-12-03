
package com.example.agent.tools;

import com.example.agent.service.ToolExecutionTracker;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class BillingTools {

    private final ToolExecutionTracker tracker;

    // Mock billing transaction data
    private final Map<String, Transaction> transactions =
            new LinkedHashMap<>();

    public BillingTools(ToolExecutionTracker tracker) {

        this.tracker = tracker;

        transactions.put(
                "TX101",
                new Transaction(
                        "TX101",
                        "C1001",
                        "SUB1001",
                        new BigDecimal("5000"),
                        "SUCCESS",
                        false
                )
        );

        transactions.put(
                "TX102",
                new Transaction(
                        "TX102",
                        "C1001",
                        "SUB1001",
                        new BigDecimal("5000"),
                        "SUCCESS",
                        true
                )
        );

        transactions.put(
                "TX103",
                new Transaction(
                        "TX103",
                        "C1002",
                        "SUB1002",
                        new BigDecimal("3000"),
                        "SUCCESS",
                        false
                )
        );
    }

    @Tool(description = """
            Check whether a customer has duplicate payments
            for a particular subscription.

            Provide customerId and subscriptionId.
            Returns matching transactions and duplicate status.
            """)
    public String checkDuplicatePayment(
            String customerId,
            String subscriptionId) {

        tracker.record("checkDuplicatePayment");

        System.out.println(
                "Checking duplicate payment for customer: "
                        + customerId);

        System.out.println(
                "Subscription: " + subscriptionId);

        var matchingTransactions =
                transactions.values()
                        .stream()
                        .filter(t ->
                                t.customerId().equals(customerId)
                                && t.subscriptionId()
                                    .equals(subscriptionId))
                        .toList();

        if (matchingTransactions.isEmpty()) {
            return """
                    No transactions found for the given customer
                    and subscription.
                    """;
        }

        boolean possibleDuplicate =
                matchingTransactions.stream()
                        .anyMatch(Transaction::possibleDuplicate);

        StringBuilder result = new StringBuilder();

        result.append("Customer ID: ")
                .append(customerId)
                .append("\n");

        result.append("Subscription ID: ")
                .append(subscriptionId)
                .append("\n");

        result.append("Possible duplicate: ")
                .append(possibleDuplicate)
                .append("\n");

        result.append("Transactions:\n");

        matchingTransactions.forEach(t ->
                result.append(
                        "Transaction ID: ")
                        .append(t.transactionId())
                        .append(", Amount: INR ")
                        .append(t.amount())
                        .append(", Status: ")
                        .append(t.status())
                        .append(", Possible duplicate: ")
                        .append(t.possibleDuplicate())
                        .append("\n")
        );

        return result.toString();
    }

    @Tool(description = """
            Check refund eligibility for a transaction.

            Provide the transactionId returned by the duplicate
            payment investigation.

            This tool only checks eligibility.
            It does not approve or execute refunds.
            """)
    public String checkRefundEligibility(
            String transactionId) {

        tracker.record("checkRefundEligibility");

        System.out.println(
                "Checking refund eligibility for: "
                        + transactionId);

        Transaction transaction =
                transactions.get(transactionId);

        if (transaction == null) {
            return "Transaction not found: " + transactionId;
        }

        if (!transaction.possibleDuplicate()) {

            return """
                    Refund eligibility: NOT ELIGIBLE
                    Reason: Transaction is not identified
                    as a possible duplicate.
                    """;
        }

        return """
                Transaction ID: %s
                Customer ID: %s
                Amount: INR %s
                Transaction Status: %s
                Possible Duplicate: YES
                Refund Eligibility: ELIGIBLE FOR REVIEW
                Approval Required: YES
                Refund Executed: NO

                An authorized billing employee must review
                and approve the refund.
                """.formatted(
                transaction.transactionId(),
                transaction.customerId(),
                transaction.amount(),
                transaction.status()
        );
    }

    // Transaction model
    private record Transaction(
            String transactionId,
            String customerId,
            String subscriptionId,
            BigDecimal amount,
            String status,
            boolean possibleDuplicate
    ) {
    }
}
