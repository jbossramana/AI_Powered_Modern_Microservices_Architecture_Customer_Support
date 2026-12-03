package com.example.billing;

import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final List<Map<String, Object>> transactions = List.of(
        Map.of("transactionId", "TX101", "customerId", "C1001",
               "subscriptionId", "SUB1001", "amount", 4999,
               "currency", "INR", "status", "SETTLED",
               "createdAt", "2026-11-20T10:00:00Z"),
        Map.of("transactionId", "TX102", "customerId", "C1001",
               "subscriptionId", "SUB1001", "amount", 4999,
               "currency", "INR", "status", "SETTLED",
               "createdAt", "2026-11-20T10:02:00Z")
    );

    private final Map<String, Map<String, Object>> refundRequests =
        new ConcurrentHashMap<>();

    @GetMapping("/customers/{customerId}/subscriptions/{subscriptionId}/duplicate-check")
    public Map<String, Object> duplicateCheck(
            @PathVariable String customerId,
            @PathVariable String subscriptionId) {

        List<Map<String, Object>> matches = transactions.stream()
            .filter(t -> customerId.equals(t.get("customerId")))
            .filter(t -> subscriptionId.equals(t.get("subscriptionId")))
            .toList();

        boolean possibleDuplicate = matches.size() > 1;
        return Map.of(
            "customerId", customerId,
            "subscriptionId", subscriptionId,
            "possibleDuplicate", possibleDuplicate,
            "transactions", matches,
            "verificationStatus", possibleDuplicate ? "REVIEW_REQUIRED" : "NO_DUPLICATE_FOUND"
        );
    }

    @PostMapping("/refunds")
    public Map<String, Object> createRefund(@RequestBody Map<String, Object> request) {
        String approval = Objects.toString(request.get("approvalReference"), "");
        if (approval.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN,
                "An approvalReference is required for this demo endpoint"
            );
        }
        String transactionId = Objects.toString(request.get("transactionId"), "");
        boolean exists = transactions.stream()
            .anyMatch(t -> transactionId.equals(t.get("transactionId")));
        if (!exists) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Transaction not found");
        }

        String id = "RF-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> result = Map.of(
            "refundRequestId", id,
            "transactionId", transactionId,
            "amount", request.getOrDefault("amount", 0),
            "status", "SIMULATED_REQUEST_CREATED",
            "approvalReference", approval,
            "createdAt", Instant.now().toString(),
            "note", "Demo only: no money movement occurs"
        );
        refundRequests.put(id, result);
        return result;
    }

    @GetMapping("/refunds/{refundRequestId}")
    public Map<String, Object> getRefund(@PathVariable String refundRequestId) {
        Map<String, Object> result = refundRequests.get(refundRequestId);
        if (result == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Refund request not found");
        }
        return result;
    }
}
