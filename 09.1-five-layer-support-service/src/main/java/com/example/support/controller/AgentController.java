package com.example.support.controller;

import com.example.support.agent.AgentToolDemo;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AgentController {
    private final AgentToolDemo agent;

    public AgentController(AgentToolDemo agent) {
        this.agent = agent;
    }

    @PostMapping("/billing-investigation")
    public Map<String, String> investigate(@RequestBody Map<String, String> request) {
        String answer = agent.askAgentToInspectBilling(
            request.get("customerId"),
            request.get("subscriptionId"),
            request.get("question"));
        return Map.of("agentResponse", answer);
    }
}
