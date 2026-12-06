package com.project.mindful.analysis.internal.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "nlp_results")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NlpResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long sourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentType contentType;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "community_id")
    private Long communityId;

    @Column(nullable = false, length = 5000)
    private String analyzedText;

    @Column(nullable = false)
    private String prediction;

    @Column(nullable = false)
    private Double confidenceScore;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();


    public enum ContentType {
        POST, BLOG
    }
}
