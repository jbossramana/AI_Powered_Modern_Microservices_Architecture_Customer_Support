package com.example.support.policy;

import org.springframework.stereotype.Service;
import java.util.Map;

@Service
public class PolicyService {
    public Map<String, Object> evaluate(String category, boolean duplicate,
                                        double refundAmount) {
        boolean securityEscalation = "SECURITY".equalsIgnoreCase(category);
        boolean approvalRequired = duplicate || refundAmount > 10000 || securityEscalation;
        String priority = securityEscalation ? "CRITICAL" :
            (duplicate && "BILLING".equalsIgnoreCase(category) ? "HIGH" : "MEDIUM");

        return Map.of(
            "priorityAfterRules", priority,
            "approvalRequired", approvalRequired,
            "escalationRequired", securityEscalation,
            "ruleSource", "PolicyService.java; equivalent example rules in rules/TicketRules.drl"
        );
    }
}
