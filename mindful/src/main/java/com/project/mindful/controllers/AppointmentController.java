package com.project.mindful.controllers;

import com.project.mindful.dtos.AppointmentDto;
import com.project.mindful.dtos.CreateAppointmentRequest;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {
    private final AppointmentService appointmentService;
    private final UserRepository userRepo;

    @GetMapping("/mine")
    public ResponseEntity<List<AppointmentDto>> myAppointments(Principal principal) {
        String email = principal.getName();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(appointmentService.getAppointmentsForUser(user.getId()));
    }

    @PostMapping
    public ResponseEntity<AppointmentDto> createAppointment(
            @RequestBody CreateAppointmentRequest request,
            Principal principal) {

        String email = principal.getName();
        User doctor = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        // Verify doctor is creating appointment for themselves
        if (!doctor.getId().equals(request.getDoctorId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(appointmentService.createAppointment(request));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<AppointmentDto>> getDoctorAppointments(
            @PathVariable Long doctorId,
            Principal principal) {

        String email = principal.getName();
        User doctor = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        // Verify doctor is accessing their own appointments
        if (!doctor.getId().equals(doctorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(appointmentService.getAppointmentsForDoctor(doctorId));
    }

}

