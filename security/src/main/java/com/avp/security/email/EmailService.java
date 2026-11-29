package com.avp.security.email;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;



@Service
public class EmailService {

    private final String apiKey;
    private final String apiUrl;
    private final String from;
    private final String fromName;
    private final ObjectMapper mapper = new ObjectMapper();
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .callTimeout(Duration.ofSeconds(20))
            .retryOnConnectionFailure(false)
            .build();

    public EmailService(@Value("${email.api-key}") String apiKey,
                        @Value("${email.api-url}") String apiUrl,
                        @Value("${email.from}") String from,
                        @Value("${email.from-name}") String fromName) {
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.from = from;
        this.fromName = fromName;
    }

    public void sendMail(String to, String subject, String body) {
        if (apiKey.isBlank() || from.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A levélküldés még nincs beállítva. Próbáld újra később.");
        }
        try {
            Map<String, Object> payload = Map.of(
                    "sender", Map.of("email", from, "name", fromName),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "textContent", body);
            Request request = new Request.Builder().url(apiUrl)
                    .header("api-key", apiKey)
                    .post(RequestBody.create(mapper.writeValueAsString(payload), MediaType.get("application/json")))
                    .build();
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) throw new IOException("Email provider rejected request");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A levelet most nem sikerült elküldeni. Próbáld újra később.");
        }
    }
}
