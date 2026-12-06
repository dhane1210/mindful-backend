package com.project.mindful.controllers;

import com.project.mindful.dtos.*;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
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
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));



        return ResponseEntity.ok(appointmentService.createAppointment(request, user.getId()));
    }

    @GetMapping("/doctor/my-appointments")
    public ResponseEntity<List<AppointmentDto>> getMyDoctorAppointments(Principal principal) {
        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getAppointmentsForDoctor(doctor.getId()));
    }

    @PatchMapping("/{appointmentId}/status")
    @CrossOrigin(origins = "http://localhost:5173")
    public ResponseEntity<AppointmentDto> updateAppointmentStatus(
            @PathVariable Long appointmentId,
            @RequestBody UpdateAppointmentStatusRequest request,
            Principal principal) {

        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.updateAppointmentStatus(appointmentId, request, doctor.getId()));
    }

    @GetMapping("/doctor/availability")
    public ResponseEntity<List<AvailabilitySlotDto>> getMyAvailability(Principal principal) {
        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorAvailability(doctor.getId()));
    }

    @PostMapping("/doctor/availability")
    public ResponseEntity<AvailabilitySlotDto> createAvailability(
            @RequestBody CreateAvailabilityRequest request,
            Principal principal) {

        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.createAvailabilitySlot(doctor, request));
    }

    @DeleteMapping("/doctor/availability/{slotId}")
    public ResponseEntity<Void> deleteAvailability(
            @PathVariable Long slotId,
            Principal principal) {

        String email = principal.getName();
        User doctor = doctor(email);

        appointmentService.deleteAvailabilitySlot(slotId, doctor);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/doctor/hospitals")
    public ResponseEntity<List<HospitalDto>> getMyHospitals(Principal principal) {
        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorHospitals(doctor.getId()));
    }

    @PostMapping("/doctor/hospitals/{hospitalId}")
    public ResponseEntity<Void> addHospital(
            @PathVariable Long hospitalId,
            Principal principal) {

        String email = principal.getName();
        User doctor = doctor(email);

        boolean added = appointmentService.addHospitalToDoctor(doctor, hospitalId);
        return added ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @DeleteMapping("/doctor/hospitals/{hospitalId}")
    public ResponseEntity<Void> removeHospital(
            @PathVariable Long hospitalId,
            Principal principal) {

        String email = principal.getName();
        User doctor = doctor(email);

        boolean removed = appointmentService.removeHospitalFromDoctor(doctor, hospitalId);
        return removed ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }


    @GetMapping("/doctor/stats")
    public ResponseEntity<AppointmentStatsDto> getMyStats(Principal principal) {
        String email = principal.getName();
        User doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorAppointmentStats(doctor.getId()));
    }

    @GetMapping("/doctor/{doctorId}/hospitals")
    public ResponseEntity<List<HospitalDto>> getDoctorHospitals(@PathVariable Long doctorId) {
        return ResponseEntity.ok(appointmentService.getDoctorHospitals(doctorId));
    }

    @GetMapping("/availability")
    public ResponseEntity<List<AvailabilitySlotDto>> getDoctorAvailability(
            @RequestParam Long doctorId,
            @RequestParam Long hospitalId) {

        return ResponseEntity.ok(appointmentService.getDoctorAvailabilityForHospital(doctorId, hospitalId));
    }

    private User doctor(String email) {
        return userRepo.findByEmail(email)
                .filter(user -> user.getRole() == com.project.mindful.accounts.internal.enums.Role.DOCTOR
                        && user.getStatus() == com.project.mindful.accounts.internal.enums.UserStatus.ACTIVE)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN));
    }
}

