package com.avp.security;

import com.avp.security.dto.AiInsightResponse;
import com.avp.security.dto.Recommendation;
import com.avp.security.email.EmailService;
import com.avp.security.service.AiService;
import com.avp.security.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named = "RUN_DATABASE_TESTS", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.frontend-url=https://example.test/Allamvizsga",
        "app.cors-allowed-origins=https://example.test"
})
class DeploymentFlowTests {
    @LocalServerPort int port;
    @MockitoBean EmailService email;
    @MockitoBean AiService ai;
    @Autowired UserRepository users;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, Object body, String token) throws Exception {
        var b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (token != null) b.header("Authorization", "Bearer " + token);
        if (body != null) b.header("Content-Type", "application/json");
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void registrationVerificationLoginAnalysisCacheAndPasswordReset() throws Exception {
        String address = UUID.randomUUID() + "@example.test";
        Map<String, String> login = Map.of("email", address, "password", "TestPassword123!");
        assertEquals(200, request("POST", "/api/v1/auth/register", Map.of(
                "email", address, "password", login.get("password"), "firstName", "Teszt", "lastName", "Elek"), null).statusCode());
        assertFalse(request("POST", "/api/v1/auth/authenticate", login, null).statusCode() < 300);
        var body = ArgumentCaptor.forClass(String.class);
        verify(email).sendMail(eq(address), anyString(), body.capture());
        assertTrue(body.getValue().contains("https://example.test/Allamvizsga/verify.html?token="));
        String verification = body.getValue().split("token=")[1].split("\\s")[0];
        assertEquals(200, request("GET", "/api/v1/auth/verify?token=" + verification, null, null).statusCode());
        var response = request("POST", "/api/v1/auth/authenticate", login, null);
        assertEquals(200, response.statusCode(), response.body());
        String token = mapper.readTree(response.body()).path("token").asText();
        assertEquals(200, request("GET", "/api/v1/auth/me", null, token).statusCode());
        assertEquals(200, request("POST", "/api/incomes/monthly", Map.of("year", 2026, "month", 10, "amount", 1000), token).statusCode());
        assertEquals(200, request("POST", "/api/expenses/monthly", Map.of("year", 2026, "month", 10, "amount", 400), token).statusCode());
        when(ai.analyzeToJson(any())).thenReturn(new AiInsightResponse("low", "Stabil", List.of("600 lej profit"),
                List.of(new Recommendation("Ellenőrzés", "Költség", "low", "Csökkenés")), "5–10%", "Feltételes becslés"));
        for (int i = 0; i < 2; i++) {
            var insight = request("POST", "/api/insights/refresh?period=2026-10", null, token);
            assertEquals(200, insight.statusCode(), insight.body());
            assertEquals("Stabil", mapper.readTree(mapper.readTree(insight.body()).path("insightJson").asText()).path("mainIssue").asText());
        }
        verify(ai, times(1)).analyzeToJson(any());
        assertEquals(200, request("GET", "/api/insights?period=2026-10", null, token).statusCode());
        clearInvocations(email);
        assertEquals(200, request("POST", "/api/v1/auth/forgot-password", Map.of("email", address), null).statusCode());
        verify(email).sendMail(eq(address), anyString(), body.capture());
        assertTrue(body.getValue().contains("https://example.test/Allamvizsga/reset-password.html?token="));
        String reset = body.getValue().split("token=")[1].split("\\s")[0];
        var resetResult = request("POST", "/api/v1/auth/reset-password", Map.of("token", reset, "newPassword", "NewPassword456!"), null);
        assertEquals(200, resetResult.statusCode(), resetResult.body());
        assertEquals(200, request("POST", "/api/v1/auth/authenticate", Map.of("email", address, "password", "NewPassword456!"), null).statusCode());
    }

    @Test
    void failedEmailDoesNotLeaveAnUnusableRegisteredAccount() throws Exception {
        String address = UUID.randomUUID() + "@example.test";
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Mail unavailable"))
                .when(email).sendMail(anyString(), anyString(), anyString());
        assertEquals(503, request("POST", "/api/v1/auth/register", Map.of("email", address,
                "password", "Test123!", "firstName", "Teszt", "lastName", "Elek"), null).statusCode());
        assertTrue(users.findByEmail(address).isEmpty());
    }

    @Test
    void healthIsPublicAndCorsOnlyAllowsConfiguredOrigin() throws Exception {
        assertEquals(200, request("GET", "/health", null, null).statusCode());
        for (String origin : List.of("https://example.test", "https://untrusted.test")) {
            var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/authenticate"))
                    .header("Origin", origin).header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "content-type")
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
            var res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (origin.equals("https://example.test")) assertEquals(origin, res.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
            else assertEquals(403, res.statusCode());
        }
    }
}
