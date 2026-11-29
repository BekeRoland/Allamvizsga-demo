package com.avp.security.service;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.HfAiRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Semaphore;

@Service
@ConditionalOnProperty(name = "ai.provider", havingValue = "openrouter", matchIfMissing = true)
public class OpenRouterAiService implements AiService {
    private final String apiKey;
    private final String model;
    private final String apiUrl;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Semaphore limiter = new Semaphore(1);
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(90))
            .callTimeout(Duration.ofSeconds(100))
            .retryOnConnectionFailure(false)
            .build();

    public OpenRouterAiService(
            @Value("${ai.openrouter.api-key}") String apiKey,
            @Value("${ai.openrouter.model}") String model,
            @Value("${ai.openrouter.url}") String apiUrl) {
        this.apiKey = apiKey;
        this.model = model;
        this.apiUrl = apiUrl;
    }

    @Override
    public AiInsightResponse analyzeToJson(HfAiRequest request) {
        if (apiKey.isBlank()) {
            throw unavailable("Az AI-szolgáltatás még nincs beállítva.");
        }
        if (!limiter.tryAcquire()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Egy elemzés már folyamatban van. Próbáld újra később.");
        }
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", "Magyarul válaszolj, egyetlen érvényes JSON objektummal."),
                            Map.of("role", "user", "content", AiPromptBuilder.build(request))),
                    "temperature", 0.1,
                    "max_tokens", 4096,
                    "response_format", Map.of("type", "json_object"),
                    "provider", Map.of("require_parameters", true));
            Request httpRequest = new Request.Builder().url(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .post(RequestBody.create(mapper.writeValueAsString(payload), MediaType.get("application/json")))
                    .build();
            try (Response response = client.newCall(httpRequest).execute()) {
                if (response.code() == 429) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Az AI ingyenes kerete vagy kapacitása elfogyott. Próbáld újra később.");
                }
                if (!response.isSuccessful() || response.body() == null) {
                    throw unavailable("Az AI-szolgáltatás átmenetileg nem elérhető.");
                }
                JsonNode root = mapper.readTree(response.body().string());
                JsonNode choice = root.path("choices").path(0);
                if (root.has("error") || "length".equals(choice.path("finish_reason").asText())) {
                    throw unavailable("Az AI nem adott teljes választ. Próbáld újra később.");
                }
                String content = choice.path("message").path("content").asText("").trim();
                if (content.startsWith("```")) {
                    content = content.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
                }
                AiInsightResponse result = mapper.readValue(content, AiInsightResponse.class);
                validate(result);
                return result;
            }
        } catch (IOException | IllegalArgumentException e) {
            // Do not expose provider response bodies, credentials or business data.
            throw unavailable("Az AI válasza nem feldolgozható, vagy a kérés időtúllépés miatt megszakadt.");
        } finally {
            limiter.release();
        }
    }

    private void validate(AiInsightResponse result) {
        Set<String> levels = Set.of("low", "medium", "high");
        if (result == null || result.riskLevel() == null || !levels.contains(result.riskLevel())
                || result.mainIssue() == null || result.mainIssue().isBlank()
                || result.insights() == null || result.insights().isEmpty()
                || result.insights().stream().anyMatch(s -> s == null || s.isBlank())
                || result.recommendations() == null || result.recommendations().isEmpty()
                || result.recommendations().stream().anyMatch(r -> r == null
                    || r.priority() == null || !levels.contains(r.priority())
                    || r.action() == null || r.action().isBlank()
                    || r.target() == null || r.expectedImpact() == null)) {
            throw new IllegalArgumentException("Incomplete AI response");
        }
    }

    private ResponseStatusException unavailable(String message) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
