package com.example.agent.controller;

import com.example.agent.service.CustomerSupportAgent;
import com.example.agent.tools.BillingTools;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final CustomerSupportAgent agent;
    private final BillingTools billingTools;

    public AgentController(CustomerSupportAgent agent, BillingTools billingTools) {
        this.agent = agent;
        this.billingTools = billingTools;
    }

    @PostMapping("/chat")
    public AgentResponse chat(@RequestBody AgentRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        return new AgentResponse(agent.processRequest(request.message(), billingTools));
    }

    public record AgentRequest(String message) {}
    public record AgentResponse(String response) {}
}
