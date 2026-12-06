package com.project.mindful.accounts.internal.dtos;

import com.project.mindful.accounts.internal.enums.BadgeTier;
import com.project.mindful.dtos.RosterUserDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorProfileDto {
    private Long id;
    private String licenseNo;
    private String specialty;
    private Integer xpPoints;
    private BadgeTier badgeTier;
    private RosterUserDto user;

    // ✅ NEW: Ranking fields
    private Integer totalPoints;
    private Integer communitiesCreated;
    private Integer postsCreated;
    private Integer patientsHelped;
    private Integer engagementScore;
}
