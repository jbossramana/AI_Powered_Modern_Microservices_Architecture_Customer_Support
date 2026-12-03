
package com.example.support.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.support.dto.SupportResponse;
import com.example.support.mapper.SupportResponseMapper;
import com.example.support.workflow.SupportWorkflow;
import com.example.support.rag.RagService;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportWorkflow supportWorkflow;
    private final SupportResponseMapper responseMapper;
    private final RagService ragService;

    public SupportController(
            SupportWorkflow supportWorkflow,
            SupportResponseMapper responseMapper,
            RagService ragService) {

        this.supportWorkflow = supportWorkflow;
        this.responseMapper = responseMapper;
        this.ragService = ragService;
    }

    // Existing support workflow endpoint
    @PostMapping("/resolve")
    public ResponseEntity<SupportResponse> resolve(
            @RequestBody Map<String, Object> request) {

        String customerId =
                (String) request.get("customerId");

        String subscriptionId =
                (String) request.get("subscriptionId");

        String ticket =
                (String) request.get("ticket");

        double refundAmount =
                Double.parseDouble(
                        request.get("refundAmount").toString());

        Map<String, Object> workflowResult =
                supportWorkflow.resolve(
                        customerId,
                        subscriptionId,
                        ticket,
                        refundAmount);

        return ResponseEntity.ok(
                responseMapper.toResponse(workflowResult));
    }

    // New RAG knowledge retrieval endpoint
    @GetMapping("/knowledge")
    public ResponseEntity<Map<String, Object>> retrieveKnowledge(
            @RequestParam("question") String question) {

        Map<String, Object> result =
                ragService.retrieve(question);

        return ResponseEntity.ok(result);
    }
}
