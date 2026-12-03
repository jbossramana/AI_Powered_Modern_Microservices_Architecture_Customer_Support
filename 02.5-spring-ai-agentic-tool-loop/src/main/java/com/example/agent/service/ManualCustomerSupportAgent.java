
package com.example.agent.service;

import com.example.agent.tools.BillingTools;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ManualCustomerSupportAgent {

    private static final int MAX_ITERATIONS = 3;

    private static final Pattern DUPLICATE_TRANSACTION_PATTERN =
            Pattern.compile(
                    "(?im)^Transaction ID:\\s*([^,\\s]+).*?Possible duplicate:\\s*true\\b"
            );

    private final BillingTools billingTools;

    private final ChatClient chatClient;

    private final ToolExecutionTracker tracker;

    public ManualCustomerSupportAgent(
            ChatClient.Builder chatClientBuilder,
            BillingTools billingTools,
            ToolExecutionTracker tracker) {

        this.billingTools = billingTools;
        this.tracker = tracker;

        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    You are an enterprise customer-support
                    billing assistant.

                    You will receive the results of a billing
                    investigation.

                    Explain:
                    1. Customer ID.
                    2. Subscription ID.
                    3. Duplicate payment evidence.
                    4. Suspected duplicate transaction ID.
                    5. Transaction amount.
                    6. Refund eligibility result.
                    7. Whether employee approval is required.

                    Never approve, initiate or execute a refund.
                    Never invent transaction details.
                    Clearly explain that an authorized billing
                    employee must approve any refund.
                    """)
                .build();
    }

    public String investigate(String customerMessage) {

        System.out.println(
                "\n========== MANUAL AGENT STARTED ==========");

        tracker.start();

        try {

            String customerId = extractValue(
                    customerMessage,
                    "customer\\s+([A-Za-z0-9_-]+)"
            );

            String subscriptionId = extractValue(
                    customerMessage,
                    "subscription\\s+([A-Za-z0-9_-]+)"
            );

            if (customerId == null || subscriptionId == null) {

                return "Please provide a valid customer ID "
                        + "and subscription ID.";
            }

            String duplicateResult = "";
            String refundResult = "";

            int iteration = 0;

            // -----------------------------------------
            // ITERATION 1: Duplicate Payment Check
            // -----------------------------------------

            iteration++;

            System.out.println(
                    "\n========== AGENT ITERATION "
                            + iteration + " ==========");

            System.out.println(
                    "Executing tool: checkDuplicatePayment");

            duplicateResult =
                    billingTools.checkDuplicatePayment(
                            customerId,
                            subscriptionId
                    );

            System.out.println(
                    "Tool execution completed: checkDuplicatePayment");

            System.out.println(duplicateResult);

            // -----------------------------------------
            // ITERATION 2: Refund Eligibility Check
            // -----------------------------------------

            String transactionId =
                    extractDuplicateTransactionId(duplicateResult);

            if (transactionId != null) {

                iteration++;

                System.out.println(
                        "\n========== AGENT ITERATION "
                                + iteration + " ==========");

                System.out.println(
                        "Executing tool: checkRefundEligibility");

                System.out.println(
                        "Tool arguments: transactionId="
                                + transactionId);

                refundResult =
                        billingTools.checkRefundEligibility(
                                transactionId
                        );

                System.out.println(
                        "Tool execution completed: checkRefundEligibility");

                System.out.println(refundResult);

            } else {

                System.out.println(
                        "\nNo suspected duplicate transaction found.");

                refundResult =
                        "Refund eligibility was not checked because "
                        + "no suspected duplicate transaction was found.";
            }

            // -----------------------------------------
            // ITERATION 3: LLM Final Response
            // -----------------------------------------

            iteration++;

            System.out.println(
                    "\n========== AGENT ITERATION "
                            + iteration + " ==========");

            System.out.println(
                    "No more tools required. Generating final response.");

            String investigationResults = """
                    Customer request:
                    %s

                    Customer ID:
                    %s

                    Subscription ID:
                    %s

                    Duplicate payment investigation:
                    %s

                    Refund eligibility investigation:
                    %s
                    """.formatted(
                    customerMessage,
                    customerId,
                    subscriptionId,
                    duplicateResult,
                    refundResult
            );

            String finalResponse = chatClient.prompt()
                    .user(investigationResults)
                    .call()
                    .content();

            System.out.println(
                    "\n========== MANUAL AGENT SUMMARY ==========");

            System.out.println(
                    "Total tools executed: "
                            + tracker.getCount());

            System.out.println(
                    "Executed tools: "
                            + tracker.getExecutedTools());

            System.out.println(
                    "\n========== MANUAL AGENT FINISHED ==========");

            return finalResponse;

        } finally {

            tracker.clear();
        }
    }

    private String extractDuplicateTransactionId(
            String duplicateResult) {

        Matcher matcher =
                DUPLICATE_TRANSACTION_PATTERN.matcher(
                        duplicateResult
                );

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    private String extractValue(
            String message,
            String regex) {

        Pattern pattern = Pattern.compile(
                regex,
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(message);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }
}
