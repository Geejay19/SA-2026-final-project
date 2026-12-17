package fi.tamk.swarch.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/** The only class that knows about Discord. */
@Component
public class DiscordClient {

    private final RestTemplate restTemplate;
    private final URI webhook;
    private final ObjectMapper objectMapper;

    public DiscordClient(RestTemplateBuilder builder, ObjectMapper objectMapper,
                         @Value("${app.discord.webhook-url}") String webhookUrl) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(20))
                .build();
        this.webhook = URI.create(webhookUrl);
        this.objectMapper = objectMapper;
    }

    public void send(String text) {
        try {
            // Serialised first, so the request has a known Content-Length instead of being chunked.
            byte[] body = objectMapper.writeValueAsString(Map.of("content", text)).getBytes(StandardCharsets.UTF_8);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setContentLength(body.length);
            restTemplate.postForLocation(webhook, new HttpEntity<>(body, headers));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not build the Discord message", e);
        } catch (RestClientException e) {
            // The original message contains the webhook address, which is a secret: keep it out of the logs.
            throw new IllegalStateException("Sending to Discord failed (" + e.getClass().getSimpleName() + ")");
        }
    }
}
