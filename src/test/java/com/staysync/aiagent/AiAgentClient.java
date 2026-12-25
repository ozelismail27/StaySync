package com.staysync.aiagent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AiAgentClient {

    public record AiAnalysisResult(
            String testId,
            String title,
            String providerMode,
            String status,
            String summary,
            List<String> findings,
            List<String> recommendations,
            Map<String, Object> metrics
    ) {
    }

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiAgentClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public AiAnalysisResult analyze(
            String testId,
            String title,
            String prompt,
            AiAnalysisResult deterministicFallback
    ) {
        Optional<String> llmText = tryCallConfiguredLlm(prompt);
        if (llmText.isPresent() && !llmText.get().isBlank()) {
            return new AiAnalysisResult(
                    testId,
                    title,
                    resolveProviderLabel(),
                    deterministicFallback.status(),
                    llmText.get().trim(),
                    deterministicFallback.findings(),
                    deterministicFallback.recommendations(),
                    deterministicFallback.metrics()
            );
        }
        return deterministicFallback;
    }

    private String resolveProviderLabel() {
        String geminiKey = getConfig("GEMINI_API_KEY");
        if (geminiKey != null && !geminiKey.isBlank()) {
            return "GEMINI_API";
        }
        String ollamaUrl = getConfig("OLLAMA_BASE_URL");
        if (ollamaUrl != null && !ollamaUrl.isBlank()) {
            return "OLLAMA_LOCAL";
        }
        return "DETERMINISTIC_FALLBACK";
    }

    private Optional<String> tryCallConfiguredLlm(String prompt) {
        String geminiKey = getConfig("GEMINI_API_KEY");
        if (geminiKey != null && !geminiKey.isBlank()) {
            return callGemini(geminiKey, prompt);
        }
        String ollamaUrl = getConfig("OLLAMA_BASE_URL");
        if (ollamaUrl != null && !ollamaUrl.isBlank()) {
            String model = Optional.ofNullable(getConfig("OLLAMA_MODEL")).orElse("llama3.2");
            return callOllama(ollamaUrl, model, prompt);
        }
        return Optional.empty();
    }

    private Optional<String> callGemini(String apiKey, String prompt) {
        try {
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + apiKey;
            String body = objectMapper.writeValueAsString(Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", prompt))
                    ))
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
                if (!textNode.isMissingNode()) {
                    return Optional.of(textNode.asText());
                }
            }
        } catch (Exception ignored) {
            // Fall back deterministically so CI/local pipeline never breaks
        }
        return Optional.empty();
    }

    private Optional<String> callOllama(String baseUrl, String model, String prompt) {
        try {
            String normalizedUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            String body = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalizedUrl + "/api/generate"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode textNode = root.path("response");
                if (!textNode.isMissingNode()) {
                    return Optional.of(textNode.asText());
                }
            }
        } catch (Exception ignored) {
            // Fall back deterministically so CI/local pipeline never breaks
        }
        return Optional.empty();
    }

    private String getConfig(String key) {
        String prop = System.getProperty(key);
        return (prop != null && !prop.isBlank()) ? prop : System.getenv(key);
    }
}
