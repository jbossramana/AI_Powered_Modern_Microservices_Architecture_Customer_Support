package com.example.support.agent;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
public class BillingTools {
    private final RestClient billing;

    public BillingTools(RestClient.Builder builder,
                        @Value("${app.billing-service-url}") String baseUrl) {
        this.billing = builder.baseUrl(baseUrl).build();
    }

    public Map checkDuplicatePayment(String customerId, String subscriptionId) {
        return billing.get()
            .uri("/api/billing/customers/{customerId}/subscriptions/{subscriptionId}/duplicate-check",
                customerId, subscriptionId)
            .retrieve().body(Map.class);
    }

    public Map createRefundRequest(String customerId, String transactionId,
                                   double amount, String approvalReference) {
        return billing.post().uri("/api/billing/refunds")
            .body(Map.of("customerId", customerId, "transactionId", transactionId,
                "amount", amount, "approvalReference", approvalReference))
            .retrieve().body(Map.class);
    }
}
