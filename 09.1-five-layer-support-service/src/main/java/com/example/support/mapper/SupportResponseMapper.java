package com.example.support.mapper;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.example.support.dto.SupportResponse;

@Component
public class SupportResponseMapper {

    public SupportResponse toResponse(Map<String, Object> result) {

        Map<String, Object> deepLearning =
                getMap(result, "deepLearning");

        Map<String, Object> billing =
                getMap(result, "billingVerification");

        String duplicateStatus =
                Boolean.TRUE.equals(result.get("duplicatePayment"))
                        ? "POSSIBLE_DUPLICATE_FOUND"
                        : "NO_DUPLICATE_FOUND";

        return new SupportResponse(
                stringValue(result, "ticketId"),
                stringValue(result, "category"),
                stringValue(result, "predictedPriority"),
                stringValue(deepLearning, "sentiment"),
                stringValue(billing, "verificationStatus"),
                duplicateStatus,
                stringValue(result, "refundStatus"),
                Boolean.TRUE.equals(
                        result.get("humanApprovalRequired")),
                stringValue(result, "workflowStatus"),
                stringValue(result, "customerResponse"),
                stringValue(result, "note")
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getMap(
            Map<String, Object> source,
            String key) {

        Object value = source.get(key);

        if (value instanceof Map<?, ?>) {
            return (Map<String, Object>) value;
        }

        return Map.of();
    }

    private String stringValue(
            Map<String, Object> source,
            String key) {

        Object value = source.get(key);

        return value == null ? null : value.toString();
    }
}