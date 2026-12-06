package com.project.mindful.services;

import com.project.mindful.dtos.*;
import com.project.mindful.accounts.internal.models.User;
import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentService {
    List<AppointmentDto> getAppointmentsForUser(Long userId);
    List<AppointmentDto> getAppointmentsForDoctor(Long doctorId);
    AppointmentDto createAppointment(CreateAppointmentRequest request, Long callerId);
    AppointmentDto updateAppointmentStatus(Long appointmentId, UpdateAppointmentStatusRequest request, Long callerId);

    List<AvailabilitySlotDto> getDoctorAvailability(Long doctorId);
    AvailabilitySlotDto createAvailabilitySlot(User doctor, CreateAvailabilityRequest request);
    void deleteAvailabilitySlot(Long slotId, User doctor);
    List<HospitalDto> getDoctorHospitals(Long doctorId);
    boolean addHospitalToDoctor(User doctor, Long hospitalId);
    boolean removeHospitalFromDoctor(User doctor, Long hospitalId);

    AppointmentStatsDto getDoctorAppointmentStats(Long doctorId);
    List<AvailabilitySlotDto> getDoctorAvailabilityForHospital(Long doctorId, Long hospitalId);

}