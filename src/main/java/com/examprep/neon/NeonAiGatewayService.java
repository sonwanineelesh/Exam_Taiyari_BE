package com.examprep.neon;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class NeonAiGatewayService {
    private final RestClient restClient;
    private final String baseUrl;
    private final String token;

    public NeonAiGatewayService(Environment environment) {
        this.baseUrl = environment.getProperty("NEON_AI_GATEWAY_BASE_URL", "");
        this.token = environment.getProperty("NEON_AI_GATEWAY_TOKEN", "");
        this.restClient = RestClient.create();
    }

    public JsonNode listModels() {
        requireConfiguration();
        return restClient.get()
            .uri(baseUrl + "/v1/models")
            .headers(headers -> headers.setBearerAuth(token))
            .retrieve()
            .body(JsonNode.class);
    }

    public JsonNode chat(String model, String message) {
        requireConfiguration();
        return restClient.post()
            .uri(baseUrl + "/v1/chat/completions")
            .headers(headers -> headers.setBearerAuth(token))
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", message))
            ))
            .retrieve()
            .body(JsonNode.class);
    }

    private void requireConfiguration() {
        if (!StringUtils.hasText(baseUrl) || !StringUtils.hasText(token)) {
            throw new IllegalStateException("Neon AI Gateway environment variables are not configured");
        }
    }
}
