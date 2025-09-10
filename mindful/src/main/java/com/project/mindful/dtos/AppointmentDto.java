package com.project.mindful.dtos;

import com.project.mindful.enums.AppointmentStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentDto {
    private Long id;
    private Long doctorId;
    private String doctorName;
    private Long userId;
    private String userName;
    private HospitalDto hospital;
    private LocalDateTime scheduledAt;
    private String reason;
    private AppointmentStatus status;
    private String notes;
}