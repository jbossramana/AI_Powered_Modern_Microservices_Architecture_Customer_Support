package com.example.support.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.support.tools.CustomerSupportTools;

@Service
public class CustomerSupportService {

    private final ChatClient chatClient;
    private final CustomerSupportTools customerSupportTools;

    public CustomerSupportService(
            ChatClient.Builder chatClientBuilder,
            CustomerSupportTools customerSupportTools,
            @Value("${spring.ai.ollama.chat.options.model:llama3.2:latest}") String model) {

        this.customerSupportTools = customerSupportTools;

        this.chatClient = chatClientBuilder
                .defaultOptions(OllamaChatOptions.builder()
                        .model(model)
                        .temperature(0.1))
                .defaultSystem("""
                    You are a helpful customer support assistant.
                    Use the provided tools to look up customer details, orders, payments, and create support tickets.
                    Never make up IDs or customer data.
                    """)
                .build();
    }

    public String chat(String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .tools(customerSupportTools)
                .call()
                .content();
    }
}