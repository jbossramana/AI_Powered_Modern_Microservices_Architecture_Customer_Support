package com.example.support.workflow;

import com.example.support.agent.BillingTools;
import com.example.support.client.MlClient;
import com.example.support.genai.ResponseGenerator;
import com.example.support.policy.PolicyService;
import com.example.support.rag.RagService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class SupportWorkflow {
    private final MlClient ml;
    private final RagService rag;
    private final BillingTools billing;
    private final PolicyService policy;
    private final ResponseGenerator responseGenerator;
    private final JdbcTemplate jdbc;

    public SupportWorkflow(MlClient ml, RagService rag, BillingTools billing,
                           PolicyService policy, ResponseGenerator responseGenerator,
                           JdbcTemplate jdbc) {
        this.ml = ml; this.rag = rag; this.billing = billing;
        this.policy = policy; this.responseGenerator = responseGenerator;
        this.jdbc = jdbc;
    }

    public Map<String, Object> resolve(String customerId, String subscriptionId,
                                       String ticket, double refundAmount) {
        String ticketId = "T-" + UUID.randomUUID().toString().substring(0, 8);

        // Layer 1: supervised ML prediction.
        Map mlResult = ml.classify(ticket);
        String category = Objects.toString(mlResult.get("category"), "GENERAL");
        String predictedPriority = Objects.toString(mlResult.get("priority"), "MEDIUM");

        // Layer 2: transformer sentiment and semantic representation.
        Map dlResult = ml.analyze(ticket);
        String sentiment = Objects.toString(dlResult.get("sentiment"), "UNKNOWN");

        // RAG: retrieve policy context for the LLM.
        Map ragResult = rag.retrieve(ticket);
        String ragContext = Objects.toString(ragResult.get("context"), "");

        // Layer 4: call Billing tool (the tool is also available to the LLM agent).
        Map billingResult = billing.checkDuplicatePayment(customerId, subscriptionId);
        boolean duplicate = Boolean.TRUE.equals(billingResult.get("possibleDuplicate"));

        // Deterministic business policy checks.
        Map<String, Object> policyResult =
            policy.evaluate(category, duplicate, refundAmount);

        String workflowStatus = duplicate
            ? "PENDING_HUMAN_APPROVAL" : "BILLING_REVIEW_REQUIRED";
        String refundStatus = duplicate ? "PENDING_APPROVAL" : "NOT_INITIATED";

        // Layer 3: generate grounded response.
        String customerResponse = responseGenerator.generate(
            ticket, category, predictedPriority, sentiment,
            ragContext, billingResult.toString(), workflowStatus);

        // Persist a minimal ticket record.
        jdbc.update("""
            INSERT INTO support_ticket(ticket_id, customer_id, category, priority, workflow_status)
            VALUES (?, ?, ?, ?, ?)
            """, ticketId, customerId, category, predictedPriority, workflowStatus);

        // Layer 5: supervisor returns the coordinated workflow state.
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticketId", ticketId);
        result.put("category", category);
        result.put("predictedPriority", predictedPriority);
        result.put("ml", mlResult);
        result.put("deepLearning", dlResult);
        result.put("rag", ragResult);
        result.put("billingVerification", billingResult);
        result.put("duplicatePayment", duplicate);
        result.put("policy", policyResult);
        result.put("refundStatus", refundStatus);
        result.put("humanApprovalRequired", policyResult.get("approvalRequired"));
        result.put("workflowStatus", workflowStatus);
        result.put("customerResponse", customerResponse);
        result.put("note", "Refund is not automatically executed by this workflow.");
        return result;
    }
}
