package com.project.mindful.dtos;

import com.project.mindful.enums.BadgeTier;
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
    private UserDto user;
}
