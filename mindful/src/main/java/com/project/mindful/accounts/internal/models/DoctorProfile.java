package com.project.mindful.accounts.internal.models;

import com.project.mindful.accounts.internal.enums.BadgeTier;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "doctor_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorProfile {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "id")
    private User user;

    @NotBlank
    @Size(max = 40)
    @Column(nullable = false, length = 40)
    private String licenseNo;

    @NotBlank
    @Size(max = 60)
    @Column(nullable = false, length = 60)
    private String specialty;

    @Builder.Default
    private Integer xpPoints = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private BadgeTier badgeTier = BadgeTier.NOVICE;

    @Builder.Default
    private Integer totalPoints = 0;

    @Builder.Default
    private Integer communitiesCreated = 0;

    @Builder.Default
    private Integer postsCreated = 0;

    @Builder.Default
    private Integer patientsHelped = 0;

    @Builder.Default
    private Integer engagementScore = 0;
}
