package com.example.support.rag;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class KnowledgeBaseConfig {

    @Bean
    VectorStore supportKnowledgeBase(EmbeddingModel embeddingModel) {
        VectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        store.add(List.of(
                new Document("Refund policy: A customer may request a refund review within 7 calendar days of the transaction. Eligibility depends on payment verification and the merchant's terms. Support staff must verify the transaction before promising a refund."),
                new Document("Duplicate payment guidance: Ask the customer for the order ID, transaction date, amount, and the last four digits of the payment method. Never ask for a full card number, CVV, PIN, or password. A payment specialist must verify duplicate settlement."),
                new Document("Account access guidance: Ask the customer to use the password reset flow. Support staff must never ask for or request the customer's password or one-time passcode."),
                new Document("Ticket handling policy: Ticket T1001 is an illustrative open login ticket. Ticket T1002 is an illustrative resolved duplicate-payment ticket. These sample records are not connected to a live ticketing system.")
        ));
        return store;
    }
}
