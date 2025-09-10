// AppointmentStatsDto.java
package com.project.mindful.dtos;

import lombok.Data;

@Data
public class AppointmentStatsDto {
    private long totalAppointments;
    private long pendingAppointments;
    private long confirmedAppointments;
    private long completedAppointments;
    private long cancelledAppointments;
}