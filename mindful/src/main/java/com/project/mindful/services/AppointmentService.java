package com.project.mindful.services;

import com.project.mindful.dtos.AppointmentDto;

import java.util.List;

public interface AppointmentService {
    List<AppointmentDto> getAppointmentsForUser(Long userId);
}
