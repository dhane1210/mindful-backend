package com.project.mindful.analysis.internal.services.impl;

import com.project.mindful.analysis.internal.models.NlpResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class NlpResultProvenance {
    private static final Pattern STORED_PREDICTION = Pattern.compile("v1:([^:]{1,100}):([0-9a-f]{64})");

    private final SecretKeySpec key;

    NlpResultProvenance(@Value("${nlp.result.key:${jwt.secret}}") String secret) {
        if (!secret.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("NLP result key must contain 32 hexadecimal bytes");
        }
        key = new SecretKeySpec(HexFormat.of().parseHex(secret), "HmacSHA256");
    }

    String seal(NlpResult result, String label) {
        return "v1:" + label + ":" + HexFormat.of().formatHex(signature(result, label));
    }

    public Optional<String> verifiedLabel(NlpResult result) {
        var stored = STORED_PREDICTION.matcher(result.getPrediction());
        if (!stored.matches() || result.getUserId() == null) {
            return Optional.empty();
        }
        String label = stored.group(1);
        byte[] expected = signature(result, label);
        byte[] actual = HexFormat.of().parseHex(stored.group(2));
        return MessageDigest.isEqual(expected, actual) ? Optional.of(label) : Optional.empty();
    }

    private byte[] signature(NlpResult result, String label) {
        Long communityId = result.getCommunityId();
        // The text is last so its contents cannot shift the signed metadata fields.
        String payload = String.join("\n", "mindful-nlp-result-v1", result.getUserId().toString(),
                result.getSourceId().toString(), result.getContentType().name(), String.valueOf(communityId),
                result.getConfidenceScore().toString(), label, result.getAnalyzedText());
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("NLP result signing unavailable");
        }
    }
}
