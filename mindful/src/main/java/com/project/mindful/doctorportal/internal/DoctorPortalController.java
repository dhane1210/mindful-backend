package com.project.mindful.doctorportal.internal;

import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.accounts.DoctorProfiles;
import com.project.mindful.accounts.DoctorProfiles.Profile;
import com.project.mindful.accounts.RequestAccount;
import com.project.mindful.community.CommunityQueries;
import com.project.mindful.community.CommunityQueries.CommunityMembership;
import com.project.mindful.scheduling.DoctorAvailability;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorPortalController {
    private final DoctorProfiles doctors;
    private final DoctorAvailability availability;
    private final AccountLookup accounts;
    private final RequestAccount requestAccount;
    private final CommunityQueries communities;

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
                    .map(memberId -> accounts.findById(memberId).orElseThrow())
                    .map(account -> new RosterUserDto(
                            account.id(), account.displayName(), account.role(), account.createdAt()))
                    .toList());
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private List<Long> memberIds(List<CommunityMembership> memberships) {
        return memberships.stream().flatMap(membership -> membership.memberIds().stream()).distinct().toList();
    }

    private void requireOwnDoctor(Long id, Principal principal) {
        if (!id.equals(requestAccount.id(principal))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping("/{doctorId}/patients/{patientId}/analyses")
    public ResponseEntity<Void> getPatientAnalyses() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @GetMapping("/available")
    public ResponseEntity<List<Profile>> getAvailableDoctors() {
        return ResponseEntity.ok(doctors.findActiveProfiles(availability.doctorIdsWithFutureSlots()));
    }

    private record RosterUserDto(Long id, String username, String role, Instant createdAt) {}
}
