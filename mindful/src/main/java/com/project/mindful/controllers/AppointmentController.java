package com.project.mindful.controllers;

import com.project.mindful.dtos.AppointmentDto;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}

