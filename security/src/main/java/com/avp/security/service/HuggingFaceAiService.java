/*

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.HfAiRequest;
import com.fasterxml.jackson.databind.JsonNode;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public String analyze(HfAiRequest request) {
        try {
            String prompt = buildPrompt(request);

            // HashMap kell, mert Map.of immutable
            Map<String, Object> payload = new HashMap<>();
            payload.put("model", model);
            payload.put("messages", List.of(
                    Map.of(
                            "role", "system",
                            "content", """
You MUST respond in HUNGARIAN.
If any text is not Hungarian, the answer is INVALID.

Return ONLY one valid JSON object (RFC 8259).
Use double quotes only.
No markdown, no explanation.

All text fields MUST be Hungarian:
- mainIssue
- insights
- recommendations.action
- recommendations.target
- recommendations.expectedImpact

Allowed values:
riskLevel, priority = low | medium | high
""" ),
                    Map.of(
                            "role", "user",
                            "content", prompt
                    )
            ));
            payload.put("temperature", 0.2);
            payload.put("max_tokens", 900);

            // ✅ 1) próbáljuk kikényszeríteni a JSON-t (ha támogatott)
            payload.put("response_format", Map.of("type", "json_object"));

            String bodyJson = mapper.writeValueAsString(payload);

            Request httpRequest = new Request.Builder()
                    .url(apiUrl)
                    .post(RequestBody.create(bodyJson, MediaType.parse("application/json")))
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = client.newCall(httpRequest).execute()) {
                String resp = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    throw new RuntimeException("HF HTTP " + response.code() + ": " + resp);
                }
                return resp;
            }

        } catch (Exception e) {
            throw new RuntimeException("Hugging Face AI error", e);
        }
    }


    public AiInsightResponse analyzeToJson(HfAiRequest request) {
        try {
            String raw = analyze(request);
            String content = extractAssistantContent(raw);
            String jsonOnly = extractFirstJsonObject(content);

            try {
                return mapper.readValue(jsonOnly, AiInsightResponse.class);
            } catch (Exception firstFail) {
                String fixed = pythonDictToJson(jsonOnly);
                return mapper.readValue(fixed, AiInsightResponse.class);
            }

        } catch (Exception e) {
            System.out.println("HF analyzeToJson failed: " + e.getMessage());
            throw new RuntimeException("HF AI JSON parse failed", e);
        }
    }

    private String extractAssistantContent(String raw) throws Exception {
        JsonNode node = mapper.readTree(raw);

        if (node.has("error")) {
            JsonNode err = node.get("error");
            String msg = (err != null && err.has("message")) ? err.get("message").asText() : String.valueOf(err);
            throw new IllegalStateException("HF error: " + msg);
        }

        JsonNode choices = node.get("choices");
        if (choices != null && choices.isArray() && choices.size() > 0) {
            JsonNode first = choices.get(0);

            JsonNode msg = first.get("message");
            if (msg != null && msg.has("content")) {
                return msg.get("content").asText();
            }

            if (first.has("text")) {
                return first.get("text").asText();
            }
        }

        throw new IllegalStateException("No choices/message.content in response: " + raw);
    }

    private String extractFirstJsonObject(String text) {
        if (text == null) throw new IllegalArgumentException("AI response text is null");

        String cleaned = text
                .replace("```json", "")
                .replace("```", "")
                .trim();

        int start = cleaned.indexOf('{');
        if (start < 0) throw new IllegalArgumentException("No JSON object start found in: " + cleaned);

        int depth = 0;
        for (int i = start; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return cleaned.substring(start, i + 1).trim();
                }
            }
        }
        throw new IllegalArgumentException("Unclosed JSON object in: " + cleaned);
    }

    private String pythonDictToJson(String s) {
        if (s == null) return null;
        String cleaned = s.trim();

        // 'key':  -> "key":
        cleaned = cleaned.replaceAll("'([A-Za-z0-9_]+)'\\s*:", "\"$1\":");

        // : 'value' -> : "value"
        cleaned = cleaned.replaceAll(":\\s*'([^']*)'", ": \"$1\"");

        // python bool/None -> json
        cleaned = cleaned.replace(": None", ": null")
                .replace(": True", ": true")
                .replace(": False", ": false");

        return cleaned;
    }

    private String buildPrompt(HfAiRequest r) {
        return """
FONTOS: HA A VÁLASZBAN BÁRMELY SZÖVEG ANGOL, A VÁLASZ ÉRVÉNYTELEN.
A TELJES VÁLASZ MAGYAR NYELVŰ LEGYEN.

                JSON schema:
                {
                  "riskLevel": "low|medium|high",
                  "mainIssue": "string",
                  "insights": ["string", "..."],
                  "recommendations": [
                    {
                      "action": "string",
                      "target": "string",
                      "priority": "low|medium|high",
                      "expectedImpact": "string"
                    }
                  ]
                }

                DATA:
                {
                  "year": %d,
                  "month": %d,
                  "income": "%s",
                  "expense": "%s",
                  "profit": "%s",
                  "profitMarginPct": "%s",
                  "incomeChangePct": "%s",
                  "expenseChangePct": "%s",
                  "profitChangePct": "%s",
                  "flags": %s,
                  "products": %s
                }

                Produce 3-6 insights and 3-6 recommendations.
                """.formatted(
                r.summary().year(),
                r.summary().month(),
                r.summary().totalIncome(),
                r.summary().totalExpense(),
                r.summary().profit(),
                r.summary().profitMargin(),
                r.summary().incomeChangePct(),
                r.summary().expenseChangePct(),
                r.summary().profitChangePct(),
                r.flags(),
                r.summary().products()
        );
    }

    public String testCall() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", model);
        payload.put("messages", List.of(
                Map.of("role", "system", "content", "Return ONLY valid JSON. Use double quotes."),
                Map.of("role", "user", "content",
                        "Return ONLY valid JSON: {\"riskLevel\":\"low\",\"mainIssue\":\"test\",\"insights\":[\"ok\"],\"recommendations\":[]}"
                )
        ));
        payload.put("temperature", 0.0);
        payload.put("max_tokens", 200);
        payload.put("response_format", Map.of("type", "json_object"));

        try {
            String bodyJson = mapper.writeValueAsString(payload);

            Request req = new Request.Builder()
                    .url(apiUrl)
                    .post(RequestBody.create(bodyJson, MediaType.parse("application/json")))
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response res = client.newCall(req).execute()) {
                String resp = res.body() != null ? res.body().string() : "";
                if (!res.isSuccessful()) {
                    throw new RuntimeException("HF HTTP " + res.code() + ": " + resp);
                }
                return resp;
            }
        } catch (Exception e) {
            throw new RuntimeException("HF testCall failed", e);
        }
    }
}
*/