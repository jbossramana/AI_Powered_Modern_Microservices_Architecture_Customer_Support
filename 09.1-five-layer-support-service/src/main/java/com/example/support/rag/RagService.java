package com.example.support.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RagService {
    private final RestClient ollama;
    private final String embeddingModel;

    private final List<String> knowledge = List.of(
        "Duplicate subscription charges must be verified against settled ledger transactions before a refund is approved.",
        "A refund request must reference the original transaction and customer account.",
        "Refunds above INR 10000 require manager approval before processing.",
        "Customers should receive a clear status update. Never state that a refund is complete until the billing system confirms completion.",
        "If duplicate payment cannot be confirmed, explain the review result and route the ticket to a billing specialist."
    );

    private volatile List<float[]> vectors;

    public RagService(RestClient.Builder builder,
                      @Value("${spring.ai.ollama.base-url:http://localhost:11434}") String baseUrl,
                      @Value("${app.ollama-embedding-model:nomic-embed-text}") String embeddingModel) {
        this.ollama = builder.baseUrl(baseUrl).build();
        this.embeddingModel = embeddingModel;
    }

    public Map<String, Object> retrieve(String question) {
        try {
            ensureIndexed();
            float[] query = embed(question);
            List<Map<String, Object>> ranked = new ArrayList<>();
            for (int i = 0; i < knowledge.size(); i++) {
                ranked.add(Map.of(
                    "text", knowledge.get(i),
                    "score", cosine(query, vectors.get(i))
                ));
            }
            ranked.sort((a, b) -> Double.compare(
                (double)b.get("score"), (double)a.get("score")));
            List<Map<String, Object>> top = ranked.stream().limit(3).toList();
            String context = top.stream().map(x -> (String)x.get("text"))
                .collect(Collectors.joining("\n"));
            return Map.of("context", context, "matches", top,
                "embeddingModel", embeddingModel, "mode", "Ollama embedding + cosine similarity");
        } catch (Exception ex) {
            String fallback = knowledge.stream()
                .filter(k -> overlap(k, question) > 0)
                .limit(3).collect(Collectors.joining("\n"));
            if (fallback.isBlank()) fallback = String.join("\n", knowledge.subList(0, 2));
            return Map.of("context", fallback, "matches", List.of(),
                "mode", "keyword fallback", "warning", ex.getMessage());
        }
    }

    private synchronized void ensureIndexed() {
        if (vectors == null) {
            vectors = knowledge.stream().map(this::embed).toList();
        }
    }

    @SuppressWarnings("unchecked")
    private float[] embed(String text) {
        Map response = ollama.post().uri("/api/embed")
            .body(Map.of("model", embeddingModel, "input", text))
            .retrieve().body(Map.class);
        List<List<Number>> embeddings = (List<List<Number>>) response.get("embeddings");
        List<Number> values = embeddings.get(0);
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) result[i] = values.get(i).floatValue();
        return result;
    }

    private double cosine(float[] a, float[] b) {
        int n = Math.min(a.length, b.length);
        double dot = 0, aa = 0, bb = 0;
        for (int i = 0; i < n; i++) {
            dot += a[i] * b[i]; aa += a[i] * a[i]; bb += b[i] * b[i];
        }
        return dot / (Math.sqrt(aa) * Math.sqrt(bb) + 1e-9);
    }

    private int overlap(String a, String b) {
        Set<String> words = Arrays.stream(b.toLowerCase().split("\\W+"))
            .filter(s -> s.length() > 3).collect(Collectors.toSet());
        return (int)Arrays.stream(a.toLowerCase().split("\\W+"))
            .filter(words::contains).count();
    }
}
