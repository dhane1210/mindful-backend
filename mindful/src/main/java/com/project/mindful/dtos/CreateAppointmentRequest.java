package com.project.mindful.dtos;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateAppointmentRequest {
    private Long doctorId;
    private Long patientId;
    private LocalDateTime scheduledAt;
    private String reason;
}