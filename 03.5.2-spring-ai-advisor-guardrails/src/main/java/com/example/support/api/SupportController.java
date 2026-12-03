package com.example.support.api;

import com.example.support.guardrail.InputGuardrail;
import com.example.support.guardrail.OutputGuardrail;
import com.example.support.tools.SupportTools;
import jakarta.validation.Valid;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final ChatClient chatClient;
    private final InputGuardrail inputGuardrail;
    private final OutputGuardrail outputGuardrail;
    private final SupportTools supportTools;

    public SupportController(ChatClient supportChatClient, InputGuardrail inputGuardrail,
                             OutputGuardrail outputGuardrail, SupportTools supportTools) {
        this.chatClient = supportChatClient;
        this.inputGuardrail = inputGuardrail;
        this.outputGuardrail = outputGuardrail;
        this.supportTools = supportTools;
    }

    @PostMapping(value = "/ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AskResponse ask(@Valid @RequestBody AskRequest request,
                           @RequestHeader(value = "X-Conversation-Id", required = false) String suppliedConversationId) {
        // Custom policy checks are explicit backend checks, not a claim that an LLM can enforce security.
        inputGuardrail.validate(request.question());
        String conversationId = (suppliedConversationId == null || suppliedConversationId.isBlank())
                ? UUID.randomUUID().toString() : suppliedConversationId.trim();

        // Request transformation: trim and normalize the user text before the advisor chain sees it.
        String normalizedQuestion = request.question().trim().replaceAll("\\s+", " ");

        String rawAnswer = chatClient.prompt()
                .user(normalizedQuestion)
                .tools(supportTools)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();

        String safeAnswer = outputGuardrail.validateAndSanitize(rawAnswer);
        return new AskResponse(safeAnswer, conversationId,
                "MessageChatMemoryAdvisor + QuestionAnswerAdvisor (RAG) + SimpleLoggerAdvisor; tool loop auto-managed by ChatClient; input/output policy checks run in the controller.");
    }
}
