package com.example.support.web;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.support.agentic.AgenticOrchestrator;

/** Section 6 of the document: "Agentic AI prompts" (a goal, many steps). */
@RestController
@RequestMapping("/api/agentic")
public class AgenticController {

    public record GoalRequest(String goal) {}

    private final AgenticOrchestrator orchestrator;

    public AgenticController(AgenticOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/solve")
    public AgenticOrchestrator.Result solve(@RequestBody GoalRequest r) {
        return orchestrator.solve(r.goal());
    }
}
