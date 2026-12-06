package com.project.mindful.analysis.internal.services.impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class FlaskNlpClient {
    private final ObjectMapper mapper;
    private final int connectTimeout;
    private final int readTimeout;
    private final ObjectReader responseReader;
    private final URI url;
    private final Set<String> allowedPredictions;
    private final int maxInputCharacters;
    private final int maxResponseBytes;

    FlaskNlpClient(ObjectMapper mapper,
                   @Value("${nlp.service.connect-timeout-ms:2000}") int connectTimeout,
                   @Value("${nlp.service.read-timeout-ms:10000}") int readTimeout,
                   @Value("${nlp.service.url}") String url,
                   @Value("${nlp.service.allowed-predictions:}") String allowedPredictions,
                   @Value("${nlp.service.max-input-characters:5000}") int maxInputCharacters,
                   @Value("${nlp.service.max-response-bytes:16384}") int maxResponseBytes) {
        this.mapper = mapper;
        if (connectTimeout <= 0 || readTimeout <= 0) {
            throw new IllegalArgumentException("NLP timeouts must be positive");
        }
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
        this.responseReader = mapper.readerFor(JsonNode.class).with(
                DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY,
                DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.url = URI.create(url);
        if (!"http".equalsIgnoreCase(this.url.getScheme()) && !"https".equalsIgnoreCase(this.url.getScheme())) {
            throw new IllegalArgumentException("NLP URL must use HTTP or HTTPS");
        }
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
        if (maxResponseBytes <= 0 || maxResponseBytes > 1_048_576) {
            throw new IllegalArgumentException("NLP response limit must be between 1 and 1048576 bytes");
        }
        this.maxResponseBytes = maxResponseBytes;
    }

    Prediction predict(String text) {
        if (text == null || text.isBlank() || text.codePointCount(0, text.length()) > maxInputCharacters) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (allowedPredictions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }

        JsonNode response;
        try {
            response = readPrediction(text);
        } catch (IOException | IllegalArgumentException ex) {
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

    private JsonNode readPrediction(String text) throws IOException {
        byte[] request = mapper.writeValueAsBytes(java.util.Map.of("text", text));
        HttpURLConnection connection = (HttpURLConnection) url.toURL().openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(request.length);
            try (var output = connection.getOutputStream()) {
                output.write(request);
            }
            if (connection.getResponseCode() / 100 != 2) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            }
            try (var input = connection.getInputStream()) {
                byte[] body = input.readNBytes(maxResponseBytes + 1);
                if (body.length > maxResponseBytes) {
                    connection.disconnect();
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
                }
                return responseReader.readValue(body);
            }
        } finally {
            connection.disconnect();
        }
    }

    record Prediction(String label, double confidence) {
    }
}
