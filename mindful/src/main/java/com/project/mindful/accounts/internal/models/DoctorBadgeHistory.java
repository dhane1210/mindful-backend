package com.project.mindful.accounts.internal.models;

import com.project.mindful.accounts.internal.enums.BadgeTier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "doctor_badge_history")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorBadgeHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private DoctorProfile doctor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BadgeTier badgeTier;

    @Column(nullable = false)
    @Builder.Default
    private Instant awardedAt = Instant.now();
}
