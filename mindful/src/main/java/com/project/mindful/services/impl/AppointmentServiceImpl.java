package com.project.mindful.services.impl;

import com.project.mindful.dtos.AppointmentDto;
import com.project.mindful.dtos.CreateAppointmentRequest;
import com.project.mindful.models.Appointment;
import com.project.mindful.models.User;
import com.project.mindful.repositories.AppointmentRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepo;
    private final UserRepository userRepository;
    private final ModelMapper mapper;

    @Override
    public List<AppointmentDto> getAppointmentsForUser(Long userId) {
        return appointmentRepo.findByUserId(userId)
                .stream().map(a -> mapper.map(a, AppointmentDto.class))
                .toList();
    }

    @Override
    public List<AppointmentDto> getAppointmentsForDoctor(Long doctorId) {
        return appointmentRepo.findByDoctorId(doctorId) // Add this method to repository
                .stream().map(a -> mapper.map(a, AppointmentDto.class))
                .toList();
    }

    @Override
    public AppointmentDto createAppointment(CreateAppointmentRequest request) {
        User doctor = userRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        User patient = userRepository.findById(request.getPatientId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        Appointment appointment = Appointment.builder()
                .doctor(doctor)
                .user(patient)
                .scheduledAt(request.getScheduledAt())
                .reason(request.getReason())
                .build();

        Appointment savedAppointment = appointmentRepo.save(appointment);
        return mapper.map(savedAppointment, AppointmentDto.class);
    }
}
