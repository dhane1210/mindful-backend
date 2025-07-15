package com.project.mindful.controllers;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping("/{id}")
    public ResponseEntity<DoctorProfileDto> getDoctor(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getDoctorProfile(id));
    }

    @PostMapping("/{id}/badge")
    public ResponseEntity<?> awardBadge(@PathVariable Long id, @RequestParam String tier) {
        doctorService.awardBadge(id, tier);
        return ResponseEntity.ok("Badge awarded");
    }

    //This must need remove
    @GetMapping("/profile/{doctorId}")
    public ResponseEntity<DoctorProfileDto> getDoctorProfile(@PathVariable Long doctorId) {
        return ResponseEntity.ok(doctorService.getDoctorProfile(doctorId));
    }
}
