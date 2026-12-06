package com.project.mindful.community.internal.discussion;

import com.project.mindful.community.internal.membership.Community;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "posts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @NotBlank
    @Size(max = 120)
    private String title;

    private String imageUrl;

    @NotBlank
    @Lob
    private String body;

    @Builder.Default
    private boolean anonymous = false;

    @Builder.Default
    private Boolean isDeleted = false;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant updatedAt;

    @PrePersist void onCreate() { updatedAt = createdAt = Instant.now(); }
    @PreUpdate  void onUpdate() { updatedAt = Instant.now(); }
}