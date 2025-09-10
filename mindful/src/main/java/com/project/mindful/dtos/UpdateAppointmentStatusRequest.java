// UpdateAppointmentStatusRequest.java
package com.project.mindful.dtos;

import com.project.mindful.enums.AppointmentStatus;
import lombok.Data;

@Data
public class UpdateAppointmentStatusRequest {
    private AppointmentStatus status;
    private String notes;
}