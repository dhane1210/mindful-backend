package com.project.mindful.services.impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class FlaskNlpClient {
    private final RestTemplate restTemplate;
    private final ObjectReader responseReader;
    private final String url;
    private final Set<String> allowedPredictions;
    private final int maxInputCharacters;

    FlaskNlpClient(RestTemplate restTemplate, ObjectMapper mapper,
                   @Value("${nlp.service.url}") String url,
                   @Value("${nlp.service.allowed-predictions:}") String allowedPredictions,
                   @Value("${nlp.service.max-input-characters:5000}") int maxInputCharacters) {
        this.restTemplate = restTemplate;
        this.responseReader = mapper.readerFor(JsonNode.class).with(
                DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY,
                DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.url = url;
        this.allowedPredictions = Arrays.stream(allowedPredictions.split(","))
                .map(String::strip)
                .filter(label -> !label.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        if (this.allowedPredictions.stream().anyMatch(label -> label.length() > 100
                || label.indexOf(':') >= 0 || label.codePoints().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("Invalid NLP prediction allowlist");
        }
        if (maxInputCharacters <= 0 || maxInputCharacters > 5000) {
            throw new IllegalArgumentException("NLP input limit must be between 1 and 5000");
        }
        this.maxInputCharacters = maxInputCharacters;
    }

    Prediction predict(String text) {
        if (text == null || text.isBlank() || text.codePointCount(0, text.length()) > maxInputCharacters) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (allowedPredictions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        JsonNode response;
        try {
            var upstream = restTemplate.postForEntity(url, new HttpEntity<>(new Request(text), headers), byte[].class);
            if (!upstream.getStatusCode().is2xxSuccessful() || upstream.getBody() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            }
            response = responseReader.readValue(upstream.getBody());
        } catch (RestClientException | IOException | IllegalArgumentException ex) {
            // Upstream exceptions can contain response bodies, the URL or the analyzed text.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }

        if (response == null || !response.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
        JsonNode label = response.path("prediction");
        JsonNode confidence = response.path("confidence");
        double score = confidence.doubleValue();
        if (!label.isTextual() || !allowedPredictions.contains(label.textValue()) || !confidence.isNumber()
                || !Double.isFinite(score) || confidence.decimalValue().signum() < 0
                || confidence.decimalValue().compareTo(BigDecimal.ONE) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
        return new Prediction(label.textValue(), score == 0 ? 0 : score);
    }

    private record Request(String text) {
        @Override
        public String toString() {
            return "NLP prediction request";
        }
    }

    record Prediction(String label, double confidence) {
    }
}
