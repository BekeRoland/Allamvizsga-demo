package com.avp.security.service;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.HfAiRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

@Slf4j
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "ai.provider", havingValue = "ollama")
public class OllamaAiService implements AiService {

    private static final String OLLAMA_URL = "http://localhost:11434/api/chat";
    private static final String MODEL = "qwen3:8b";
    private final Semaphore aiLimiter = new Semaphore(1);

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(java.time.Duration.ofSeconds(10))
            .writeTimeout(java.time.Duration.ofSeconds(30))
            .readTimeout(java.time.Duration.ofSeconds(180))
            .callTimeout(java.time.Duration.ofSeconds(200))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public AiInsightResponse analyzeToJson(HfAiRequest request) {

        boolean acquired = false;
        try {
            aiLimiter.acquire();
            acquired = true;

            for (int attempt = 1; attempt <= 3; attempt++) {

                try {

                    String prompt = AiPromptBuilder.build(request);

                    Map<String, Object> payload = new HashMap<>();
                    payload.put("model", MODEL);
                    payload.put("messages", List.of(
                            Map.of("role", "system",
                                    "content", "Csak egyetlen érvényes JSON objektumot adj vissza."),
                            Map.of("role", "user",
                                    "content", prompt)
                    ));
                    payload.put("format", "json");
                    payload.put("stream", false);
                    payload.put("think", false);
                    payload.put("options", Map.of(
                            "temperature", 0.1,
                            "num_predict", 4096
                    ));

                    String bodyJson = mapper.writeValueAsString(payload);

                    Request httpRequest = new Request.Builder()
                            .url(OLLAMA_URL)
                            .post(RequestBody.create(bodyJson, MediaType.parse("application/json")))
                            .build();

                    try (Response response = client.newCall(httpRequest).execute()) {

                        if (!response.isSuccessful()) {
                            throw new RuntimeException("Ollama HTTP error: " + response.code());
                        }

                        String raw = response.body().string();
                        JsonNode root = mapper.readTree(raw);

                        JsonNode messageNode = root.get("message");
                        if (messageNode == null || messageNode.get("content") == null) {
                            log.warn("Ollama returned empty message on attempt {}", attempt);
                            throw new RuntimeException("Ollama returned empty message");
                        }

                        String content = messageNode.get("content").asText();

                        // Strip <think>...</think> tags (qwen3 thinking mode)
                        if (content != null) {
                            content = content.replaceAll("(?s)<think>.*?</think>", "").trim();
                        }

                        if (content == null || content.isBlank()) {
                            log.warn("Ollama returned blank content on attempt {} (after stripping think tags)", attempt);
                            throw new RuntimeException("Ollama returned blank content");
                        }


                        return mapper.readValue(content, AiInsightResponse.class);
                    }

                } catch (Exception e) {
                    log.warn("Ollama attempt {}/3 failed: {}", attempt, e.getMessage());

                    if (attempt == 3) {
                        throw new RuntimeException("Ollama AI error after retries", e);
                    }

                    Thread.sleep(1000);
                }
            }

            throw new RuntimeException("Unexpected AI error");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("AI limiter interrupted", e);

        } finally {
            if (acquired) aiLimiter.release();
        }
    }

}
