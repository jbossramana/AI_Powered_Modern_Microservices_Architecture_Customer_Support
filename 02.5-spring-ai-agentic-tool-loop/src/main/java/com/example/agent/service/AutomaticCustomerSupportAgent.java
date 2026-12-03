
package com.example.agent.service;

import com.example.agent.tools.BillingTools;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AutomaticCustomerSupportAgent {

    private final ChatClient chatClient;

    private final BillingTools billingTools;

    private final ToolExecutionTracker tracker;

    private static final Pattern DUPLICATE_TRANSACTION_PATTERN =
            Pattern.compile(
                    "Transaction ID:\\s*(\\S+).*?Possible duplicate:\\s*true",
                    Pattern.CASE_INSENSITIVE
            );

    public AutomaticCustomerSupportAgent(
            ChatClient.Builder chatClientBuilder,
            BillingTools billingTools,
            ToolExecutionTracker tracker) {

        this.billingTools = billingTools;
        this.tracker = tracker;

        // ChatClient is used for final response generation.
        // Business workflow is controlled by Java.
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    You are an enterprise customer-support
                    billing assistant.

                    Analyze the supplied billing investigation
                    results and provide a clear customer response.

                    Explain:
                    1. Customer and subscription details.
                    2. Duplicate payment evidence.
                    3. Suspected duplicate transaction ID.
                    4. Transaction amount.
                    5. Refund eligibility result.
                    6. Whether employee approval is required.

                    Never approve, initiate or execute a refund.
                    Do not invent transaction details.
                    """)
                .build();
    }

    public String investigate(String customerMessage) {

        System.out.println(
                "\n========== AUTOMATIC AGENT STARTED ==========");

        tracker.start();

        try {

            // STEP 1: Extract customer and subscription IDs.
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

            // STEP 2: Execute duplicate payment tool.
            System.out.println(
                    "\n========== AGENT STEP 1 ==========");

            System.out.println(
                    "Executing: checkDuplicatePayment");

            String duplicateResult =
                    billingTools.checkDuplicatePayment(
                            customerId,
                            subscriptionId
                    );

            System.out.println(
                    "Duplicate payment investigation completed.");

            System.out.println(duplicateResult);

            // STEP 3: Identify the suspected duplicate.
            String transactionId =
                    extractDuplicateTransactionId(duplicateResult);

            String refundResult;

            if (transactionId != null) {

                // STEP 4: Execute refund eligibility tool.
                System.out.println(
                        "\n========== AGENT STEP 2 ==========");

                System.out.println(
                        "Executing: checkRefundEligibility");

                System.out.println(
                        "Transaction ID: " + transactionId);

                refundResult =
                        billingTools.checkRefundEligibility(
                                transactionId
                        );

                System.out.println(
                        "Refund eligibility check completed.");

                System.out.println(refundResult);

            } else {

                refundResult =
                        "Refund eligibility was not checked "
                        + "because no suspected duplicate "
                        + "transaction was identified.";
            }

            // STEP 5: Prepare investigation results.
            String investigationResults = """
                    Customer request:
                    %s

                    Duplicate payment investigation:
                    %s

                    Refund eligibility investigation:
                    %s
                    """.formatted(
                    customerMessage,
                    duplicateResult,
                    refundResult
            );

            // STEP 6: LLM generates final response.
            System.out.println(
                    "\n========== AGENT STEP 3 ==========");

            System.out.println(
                    "Generating final response using LLM.");

            String finalResponse = chatClient.prompt()
                    .user(investigationResults)
                    .call()
                    .content();

            // STEP 7: Display execution summary.
            System.out.println(
                    "\n========== AUTOMATIC AGENT SUMMARY ==========");

            System.out.println(
                    "Total tools executed: " + tracker.getCount());

            System.out.println(
                    "Executed tools: " + tracker.getExecutedTools());

            System.out.println(
                    "\n========== AUTOMATIC AGENT FINISHED ==========");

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
