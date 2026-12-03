package com.example.agent.controller;

import com.example.agent.service.AutomaticCustomerSupportAgent;
import com.example.agent.service.ManualCustomerSupportAgent;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AutomaticCustomerSupportAgent automaticAgent;
    private final ManualCustomerSupportAgent manualAgent;

    public AgentController(
            AutomaticCustomerSupportAgent automaticAgent,
            ManualCustomerSupportAgent manualAgent) {
        this.automaticAgent = automaticAgent;
        this.manualAgent = manualAgent;
    }

    @PostMapping("/automatic")
    public Map<String, String> automatic(@RequestBody Map<String, String> request) {
        String message = requiredMessage(request);
        return Map.of("approach", "automatic", "response",
                automaticAgent.investigate(message));
    }

    @PostMapping("/manual")
    public Map<String, String> manual(@RequestBody Map<String, String> request) {
        String message = requiredMessage(request);
        return Map.of("approach", "manual", "response",
                manualAgent.investigate(message));
    }

    private String requiredMessage(Map<String, String> request) {
        String message = request.get("message");
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Request field 'message' is required");
        }
        return message;
    }
}
