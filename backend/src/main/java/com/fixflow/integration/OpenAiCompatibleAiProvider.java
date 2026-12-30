package com.fixflow.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容协议的 AI 服务适配器（覆盖 OpenAI / DeepSeek / 通义千问兼容模式 / 本地 vLLM 等）。
 * 通过 fixflow.ai.provider / base-url / api-key / model 配置；密钥不落库、不写死、不下发前端。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAiCompatibleAiProvider implements AiProvider {
    private final ObjectMapper objectMapper;

    @Value("${fixflow.ai.provider:none}")
    private String provider;
    @Value("${fixflow.ai.base-url:}")
    private String baseUrl;
    @Value("${fixflow.ai.api-key:}")
    private String apiKey;
    @Value("${fixflow.ai.model:}")
    private String model;
    @Value("${fixflow.ai.timeout-seconds:20}")
    private long timeoutSeconds;

    @Override
    public String providerName() {
        return provider == null || provider.isBlank() ? "none" : provider;
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public boolean isConfigured() {
        return provider != null && !"none".equalsIgnoreCase(provider) && !provider.isBlank()
                && baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("AI 服务未配置");
        }
        String endpoint = baseUrl.endsWith("/") ? baseUrl + "chat/completions" : baseUrl + "/chat/completions";
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(timeoutSeconds, 10)))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("AI 服务返回错误状态: " + response.statusCode());
        }
        JsonNode root = objectMapper.readTree(response.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new IllegalStateException("AI 服务返回内容为空");
        }
        return content.asText();
    }
}
