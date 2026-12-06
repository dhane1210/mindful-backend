package com.project.mindful.scheduling.internal.controllers;

import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.scheduling.internal.dtos.AppointmentDto;
import com.project.mindful.scheduling.internal.dtos.AppointmentStatsDto;
import com.project.mindful.scheduling.internal.dtos.AvailabilitySlotDto;
import com.project.mindful.scheduling.internal.dtos.CreateAppointmentRequest;
import com.project.mindful.scheduling.internal.dtos.CreateAvailabilityRequest;
import com.project.mindful.scheduling.internal.dtos.HospitalDto;
import com.project.mindful.scheduling.internal.dtos.UpdateAppointmentStatusRequest;
import com.project.mindful.scheduling.internal.services.AppointmentService;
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
    private final AccountLookup accounts;

    @GetMapping("/mine")
    public ResponseEntity<List<AppointmentDto>> myAppointments(Principal principal) {
        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        return ResponseEntity.ok(appointmentService.getAppointmentsForUser(user.id()));
    }

    @PostMapping
    public ResponseEntity<AppointmentDto> createAppointment(
            @RequestBody CreateAppointmentRequest request,
            Principal principal) {

        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Account not found"));



        return ResponseEntity.ok(appointmentService.createAppointment(request, user.id()));
    }

    @GetMapping("/doctor/my-appointments")
    public ResponseEntity<List<AppointmentDto>> getMyDoctorAppointments(Principal principal) {
        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getAppointmentsForDoctor(doctor.id()));
    }

    @PatchMapping("/{appointmentId}/status")
    @CrossOrigin(origins = "http://localhost:5173")
    public ResponseEntity<AppointmentDto> updateAppointmentStatus(
            @PathVariable Long appointmentId,
            @RequestBody UpdateAppointmentStatusRequest request,
            Principal principal) {

        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.updateAppointmentStatus(appointmentId, request, doctor.id()));
    }

    @GetMapping("/doctor/availability")
    public ResponseEntity<List<AvailabilitySlotDto>> getMyAvailability(Principal principal) {
        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorAvailability(doctor.id()));
    }

    @PostMapping("/doctor/availability")
    public ResponseEntity<AvailabilitySlotDto> createAvailability(
            @RequestBody CreateAvailabilityRequest request,
            Principal principal) {

        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.createAvailabilitySlot(doctor.id(), request));
    }

    @DeleteMapping("/doctor/availability/{slotId}")
    public ResponseEntity<Void> deleteAvailability(
            @PathVariable Long slotId,
            Principal principal) {

        String email = principal.getName();
        Account doctor = doctor(email);

        appointmentService.deleteAvailabilitySlot(slotId, doctor.id());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/doctor/hospitals")
    public ResponseEntity<List<HospitalDto>> getMyHospitals(Principal principal) {
        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorHospitals(doctor.id()));
    }

    @PostMapping("/doctor/hospitals/{hospitalId}")
    public ResponseEntity<Void> addHospital(
            @PathVariable Long hospitalId,
            Principal principal) {

        String email = principal.getName();
        Account doctor = doctor(email);

        boolean added = appointmentService.addHospitalToDoctor(doctor.id(), hospitalId);
        return added ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @DeleteMapping("/doctor/hospitals/{hospitalId}")
    public ResponseEntity<Void> removeHospital(
            @PathVariable Long hospitalId,
            Principal principal) {

        String email = principal.getName();
        Account doctor = doctor(email);

        boolean removed = appointmentService.removeHospitalFromDoctor(doctor.id(), hospitalId);
        return removed ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }


    @GetMapping("/doctor/stats")
    public ResponseEntity<AppointmentStatsDto> getMyStats(Principal principal) {
        String email = principal.getName();
        Account doctor = doctor(email);

        return ResponseEntity.ok(appointmentService.getDoctorAppointmentStats(doctor.id()));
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

    private Account doctor(String email) {
        return accounts.findByEmail(email)
                .filter(Account::activeDoctor)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN));
    }
}

