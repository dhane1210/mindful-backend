package com.project.mindful.scheduling.internal.dtos;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateAppointmentRequest {
    private Long doctorId;
    private Long patientId;
    private Long hospitalId;
    private Long availabilitySlotId;
    private LocalDateTime scheduledAt;
    private String reason;
}