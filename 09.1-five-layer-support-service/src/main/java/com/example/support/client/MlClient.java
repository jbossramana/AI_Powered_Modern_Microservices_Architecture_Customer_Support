package com.example.support.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
public class MlClient {
    private final RestClient client;

    public MlClient(RestClient.Builder builder,
                    @Value("${app.ml-service-url}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    public Map classify(String text) {
        return client.post().uri("/ml/classify")
            .body(Map.of("ticketText", text))
            .retrieve().body(Map.class);
    }

    public Map analyze(String text) {
        return client.post().uri("/dl/analyze")
            .body(Map.of("ticketText", text))
            .retrieve().body(Map.class);
    }
}
