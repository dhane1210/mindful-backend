package com.project.mindful.services;

import com.project.mindful.dtos.AppointmentDto;
import com.project.mindful.dtos.CreateAppointmentRequest;

import java.util.List;

public interface AppointmentService {
    List<AppointmentDto> getAppointmentsForUser(Long userId);
    List<AppointmentDto> getAppointmentsForDoctor(Long doctorId); // Add this method
    AppointmentDto createAppointment(CreateAppointmentRequest request); // Add this method
}
