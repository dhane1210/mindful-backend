package com.project.mindful.controllers;

import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.DoctorService;
import com.project.mindful.scheduling.DoctorAvailability;
import com.project.mindful.community.CommunityQueries;
import com.project.mindful.community.CommunityQueries.CommunityMembership;
import lombok.RequiredArgsConstructor;
import com.project.mindful.dtos.RosterUserDto;
import com.project.mindful.accounts.internal.enums.Role;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;
    private final DoctorAvailability availability;
    private final UserRepository userRepository;
    private final CommunityQueries communities;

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


    @GetMapping("/{id}/stats")
    public ResponseEntity<Map<String, Object>> getDoctorStats(@PathVariable Long id, Principal principal) {
        requireOwnDoctor(id, principal);
        var memberships = communities.membershipsByCreator(id);
        int totalMembers = memberships.stream().mapToInt(membership -> membership.memberIds().size()).sum();
        return ResponseEntity.ok(Map.of("totalCommunities", memberships.size(),
                "totalMembers", totalMembers, "totalPatients", memberIds(memberships).size()));
    }

    @GetMapping("/{id}/patients")
    public ResponseEntity<List<RosterUserDto>> getDoctorPatients(@PathVariable Long id, Principal principal) {
        requireOwnDoctor(id, principal);
        try {
            return ResponseEntity.ok(memberIds(communities.membershipsByCreator(id)).stream()
                    .map(memberId -> userRepository.findById(memberId).orElseThrow())
                    .map(RosterUserDto::from).toList());
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private List<Long> memberIds(List<CommunityMembership> memberships) {
        return memberships.stream().flatMap(membership -> membership.memberIds().stream()).distinct().toList();
    }

    private void requireOwnDoctor(Long id, Principal principal) {
        if (!id.equals(caller(principal).getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private User caller(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @GetMapping("/{doctorId}/patients/{patientId}/analyses")
    public ResponseEntity<Void> getPatientAnalyses() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<DoctorProfileDto>> getLeaderboard(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(doctorService.getLeaderboard(limit));
    }

    @PostMapping("/{doctorId}/recalculate-rank")
    public ResponseEntity<DoctorProfileDto> recalculateRank(@PathVariable Long doctorId, Principal principal) {
        User caller = caller(principal);
        return ResponseEntity.ok(doctorService.recalculateRank(doctorId, caller.getId(), caller.getRole() == Role.ADMIN));
    }

    @GetMapping("/available")
    public ResponseEntity<List<DoctorProfileDto>> getAvailableDoctors() {
        return ResponseEntity.ok(doctorService.getActiveDoctorProfiles(availability.doctorIdsWithFutureSlots()));
    }
}
