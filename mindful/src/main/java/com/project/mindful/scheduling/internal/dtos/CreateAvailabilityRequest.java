// CreateAvailabilityRequest.java
package com.project.mindful.scheduling.internal.dtos;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateAvailabilityRequest {
    private Long hospitalId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}