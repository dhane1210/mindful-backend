// AvailabilitySlotDto.java
package com.project.mindful.scheduling.internal.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilitySlotDto {
    private Long id;
    private Long doctorId;
    private HospitalDto hospital;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Boolean isAvailable;
}