package com.project.mindful.scheduling.internal.services;

import com.project.mindful.scheduling.internal.dtos.AppointmentDto;
import com.project.mindful.scheduling.internal.dtos.AppointmentStatsDto;
import com.project.mindful.scheduling.internal.dtos.AvailabilitySlotDto;
import com.project.mindful.scheduling.internal.dtos.CreateAppointmentRequest;
import com.project.mindful.scheduling.internal.dtos.CreateAvailabilityRequest;
import com.project.mindful.scheduling.internal.dtos.HospitalDto;
import com.project.mindful.scheduling.internal.dtos.UpdateAppointmentStatusRequest;
import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentService {
    List<AppointmentDto> getAppointmentsForUser(Long userId);
    List<AppointmentDto> getAppointmentsForDoctor(Long doctorId);
    AppointmentDto createAppointment(CreateAppointmentRequest request, Long callerId);
    AppointmentDto updateAppointmentStatus(Long appointmentId, UpdateAppointmentStatusRequest request, Long callerId);

    List<AvailabilitySlotDto> getDoctorAvailability(Long doctorId);
    AvailabilitySlotDto createAvailabilitySlot(Long doctorId, CreateAvailabilityRequest request);
    void deleteAvailabilitySlot(Long slotId, Long doctorId);
    List<HospitalDto> getDoctorHospitals(Long doctorId);
    boolean addHospitalToDoctor(Long doctorId, Long hospitalId);
    boolean removeHospitalFromDoctor(Long doctorId, Long hospitalId);

    AppointmentStatsDto getDoctorAppointmentStats(Long doctorId);
    List<AvailabilitySlotDto> getDoctorAvailabilityForHospital(Long doctorId, Long hospitalId);

}