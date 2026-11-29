package com.avp.security;

import com.avp.security.dto.HfAiRequest;
import com.avp.security.email.EmailService;
import com.avp.security.service.OpenRouterAiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ProviderHttpTests {
    private HttpServer server;
    private String url;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> mailKey = new AtomicReference<>();
    private int status = 200;
    private String reply = "{}";

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            mailKey.set(exchange.getRequestHeaders().getFirst("api-key"));
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    @AfterEach
    void stopServer() { server.stop(0); }

    private OpenRouterAiService ai(String key) {
        return new OpenRouterAiService(key, "openrouter/free", url);
    }

    private HfAiRequest input() { return new HfAiRequest(null, List.of(), List.of()); }

    @Test
    void sendsAuthenticatedChatRequestAndParsesHungarianJson() throws Exception {
        String content = """
                {"riskLevel":"low","mainIssue":"Stabil bevétel","insights":["Nőtt a bevétel."],
                 "recommendations":[{"action":"Ellenőrzés","target":"Költségek","priority":"low","expectedImpact":"Csökkenés"}],
                 "trendInterval":"5–10%","trendForecast":"Ha a trend fennmarad, növekedés várható."}
                """;
        reply = mapper.writeValueAsString(Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
        assertEquals("Stabil bevétel", ai("test-key").analyzeToJson(input()).mainIssue());
        JsonNode sent = mapper.readTree(body.get());
        assertEquals("Bearer test-key", authorization.get());
        assertEquals("openrouter/free", sent.path("model").asText());
        assertEquals("json_object", sent.path("response_format").path("type").asText());
        assertFalse(sent.has("format"));
    }

    @Test
    void rateLimitIsNotRetriedAndDoesNotLeakProviderBody() {
        status = 429;
        reply = "private-provider-details";
        var ex = assertThrows(ResponseStatusException.class, () -> ai("test-key").analyzeToJson(input()));
        assertEquals(429, ex.getStatusCode().value());
        assertFalse(ex.getReason().contains(reply));
        assertEquals(1, calls.get());
    }

    @Test
    void malformedResponseFailsCleanlyAndReleasesConcurrencySlot() {
        reply = "not-json";
        var service = ai("test-key");
        for (int i = 0; i < 2; i++) {
            var ex = assertThrows(ResponseStatusException.class, () -> service.analyzeToJson(input()));
            assertEquals(503, ex.getStatusCode().value());
        }
        assertEquals(2, calls.get());
    }

    @Test
    void rejectsIncompleteInsight() throws Exception {
        reply = mapper.writeValueAsString(Map.of("choices", List.of(Map.of("message", Map.of("content", "{}")))));
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> ai("test-key").analyzeToJson(input())).getStatusCode().value());
    }

    @Test
    void missingAiKeyNeverMakesHttpRequest() {
        assertThrows(ResponseStatusException.class, () -> ai("").analyzeToJson(input()));
        assertEquals(0, calls.get());
    }

    @Test
    void sendsEmailExactlyOnceOverHttp() throws Exception {
        status = 201;
        new EmailService("mail-test-key", url, "sender@example.test", "Vizsga")
                .sendMail("recipient@example.test", "Megerősítés", "Teszt szöveg");
        JsonNode sent = mapper.readTree(body.get());
        assertEquals("mail-test-key", mailKey.get());
        assertEquals("recipient@example.test", sent.path("to").path(0).path("email").asText());
        assertEquals("Teszt szöveg", sent.path("textContent").asText());
        assertEquals(1, calls.get());
    }

    @Test
    void mailFailureIsSanitizedAndNotRetried() {
        status = 401;
        reply = "secret-provider-response";
        var ex = assertThrows(ResponseStatusException.class,
                () -> new EmailService("test", url, "sender@example.test", "Vizsga").sendMail("a@example.test", "test", "test"));
        assertEquals(503, ex.getStatusCode().value());
        assertFalse(ex.getReason().contains(reply));
        assertEquals(1, calls.get());
    }
}
