package com.edusynapse.service;

import com.edusynapse.dto.AiDto;
import com.edusynapse.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import java.time.Duration;
import java.util.List;

/** Calls the Python AI service (FastAPI + LangGraph). The service only proposes; this backend owns all writes. */
@Component
public class AiClient {
    private final RestClient client;
    private final String baseUrl;
    private final String apiKey;

    public AiClient(@Value("${edusynapse.ai.base-url}") String baseUrl,
                    @Value("${edusynapse.ai.api-key:}") String apiKey,
                    @Value("${edusynapse.ai.timeout-seconds:120}") int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).defaultHeader("X-API-Key", apiKey).build();
    }

    public AiDto.PyResponse analyze(List<String> agents) {
        if (apiKey == null || apiKey.isBlank())
            throw new ServiceUnavailableException("AI integration is not configured: set EDUSYNAPSE_AI_API_KEY (it must match the AI service's AI_SERVICE_API_KEY).");
        try {
            AiDto.PyResponse r = client.post().uri("/analyze").contentType(MediaType.APPLICATION_JSON)
                    .body(new AiDto.AnalyzeRequest(agents)).retrieve().body(AiDto.PyResponse.class);
            if (r == null) throw new ServiceUnavailableException("AI service returned an empty response");
            return r;
        } catch (ResourceAccessException e) {
            throw new ServiceUnavailableException("AI service is not reachable at " + baseUrl + ". Start it first (see README).");
        } catch (RestClientResponseException e) {
            int code = e.getStatusCode().value();
            throw new ServiceUnavailableException(code == 401
                    ? "AI service rejected the request (401). EDUSYNAPSE_AI_API_KEY must equal the AI service's AI_SERVICE_API_KEY."
                    : "AI service returned an error (HTTP " + code + "). Check the AI service log.");
        }
    }
}
