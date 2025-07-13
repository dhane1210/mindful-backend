package com.project.mindful.models;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Data
@Entity
@Table(name = "nlp_predictions")
public class NLPResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    private String sourceType; // "post", "comment", "blog"

    private Long sourceId;

    private String detectedCondition; // e.g., "Depression"

    private Instant analyzedAt;
}
