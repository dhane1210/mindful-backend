// UpdateAppointmentStatusRequest.java
package com.project.mindful.scheduling.internal.dtos;

import com.project.mindful.scheduling.internal.enums.AppointmentStatus;
import lombok.Data;

@Data
public class UpdateAppointmentStatusRequest {
    private AppointmentStatus status;
    private String notes;
}