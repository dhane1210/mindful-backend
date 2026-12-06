package com.project.mindful.accounts.internal.controllers;

import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.accounts.internal.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorProfileController {
    private final DoctorService doctorService;
    private final AccountLookup accounts;

    @GetMapping("/{id}")
    public ResponseEntity<DoctorProfileDto> getDoctor(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getDoctorProfile(id));
    }

    @PostMapping("/{id}/badge")
    public ResponseEntity<?> awardBadge(@PathVariable Long id, @RequestParam String tier) {
        doctorService.awardBadge(id, tier);
        return ResponseEntity.ok("Badge awarded");
    }

    @GetMapping("/profile/{doctorId}")
    public ResponseEntity<DoctorProfileDto> getDoctorProfile(@PathVariable Long doctorId) {
        return ResponseEntity.ok(doctorService.getDoctorProfile(doctorId));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<DoctorProfileDto>> getLeaderboard(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(doctorService.getLeaderboard(limit));
    }

    @PostMapping("/{doctorId}/recalculate-rank")
    public ResponseEntity<DoctorProfileDto> recalculateRank(@PathVariable Long doctorId, Principal principal) {
        var caller = accounts.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return ResponseEntity.ok(doctorService.recalculateRank(doctorId, caller.id(), "ADMIN".equals(caller.role())));
    }
}
