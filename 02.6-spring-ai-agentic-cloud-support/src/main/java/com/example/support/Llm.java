package com.example.support;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

/**
 * Thin wrapper around Spring AI's ChatClient (talks to Ollama / llama3.2).
 * Messages are passed as objects, so curly braces in prompts or JSON are safe.
 */
@Component
public class Llm {

    private final ChatClient chatClient;

    public Llm(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String ask(String system, String user) {
        Prompt prompt = new Prompt(List.of(new SystemMessage(system), new UserMessage(user)));
        return chatClient.prompt(prompt).call().content();
    }
}
