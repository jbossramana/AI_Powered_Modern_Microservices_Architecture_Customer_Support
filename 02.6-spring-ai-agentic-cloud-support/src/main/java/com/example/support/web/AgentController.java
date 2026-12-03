package com.example.support.web;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.support.agent.SupportAgents;

/** Section 6 of the document: "AI agent prompts" (one task each). */
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    public record InputRequest(String input) {}

    private final SupportAgents agents;

    public AgentController(SupportAgents agents) {
        this.agents = agents;
    }

    @PostMapping("/classify")
    public Map<String, String> classify(@RequestBody InputRequest r) {
        return Map.of("agent", "ticket-classification", "result", agents.classifyTicket(r.input()));
    }

    @PostMapping("/knowledge")
    public Map<String, String> knowledge(@RequestBody InputRequest r) {
        return Map.of("agent", "knowledge-retrieval", "result", agents.findArticles(r.input()));
    }

    @PostMapping("/account")
    public Map<String, String> account(@RequestBody InputRequest r) {
        return Map.of("agent", "account-lookup", "result", agents.lookupAccount(r.input()));
    }

    @PostMapping("/password-reset")
    public Map<String, String> passwordReset(@RequestBody InputRequest r) {
        return Map.of("agent", "password-reset", "result", agents.resetPassword(r.input()));
    }

    @PostMapping("/summarize")
    public Map<String, String> summarize(@RequestBody InputRequest r) {
        return Map.of("agent", "summarization", "result", agents.summarize(r.input()));
    }
}
