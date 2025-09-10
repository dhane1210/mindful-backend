package com.project.mindful.controllers;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.models.Community;
import com.project.mindful.models.CommunityMember;
import com.project.mindful.models.NlpResult;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.NlpResultRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommunityService;
import com.project.mindful.services.DoctorService;
import com.project.mindful.services.NlpService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;
    private final CommunityService communityService;
    private final NlpService nlpService;
    private final UserRepository userRepository;
    private final CommunityRepository communityRepository;
    private final NlpResultRepository nlpResultRepository;
    private final ModelMapper modelMapper; // Add this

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
    public ResponseEntity<Map<String, Object>> getDoctorStats(@PathVariable Long id) {
        Map<String, Object> stats = new HashMap<>();

        // Get doctor's communities
        List<Community> communities = communityRepository.findByCreatedBy_Id(id);
        stats.put("totalCommunities", communities.size());

        // Get total members across all communities
        int totalMembers = communities.stream()
                .mapToInt(community -> community.getMembers().size())
                .sum();
        stats.put("totalMembers", totalMembers);

        // Get unique patients (users in doctor's communities)
        Set<User> patients = communities.stream()
                .flatMap(community -> community.getMembers().stream())
                .map(CommunityMember::getUser)  // ✅ extract User
                .collect(Collectors.toSet());
        stats.put("totalPatients", patients.size());

        // Get NLP analyses from doctor's communities
        List<NlpResult> nlpResults = nlpResultRepository.findByCommunityIdIn(
                communities.stream().map(Community::getId).collect(Collectors.toList())
        );
        stats.put("totalAnalyses", nlpResults.size());

        // Prediction distribution
        Map<String, Long> predictionDistribution = nlpResults.stream()
                .collect(Collectors.groupingBy(NlpResult::getPrediction, Collectors.counting()));
        stats.put("predictionDistribution", predictionDistribution);

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/{id}/patients")
    public ResponseEntity<List<UserDto>> getDoctorPatients(@PathVariable Long id) {
        System.out.println("Getting patients for doctor ID: " + id);

        try {
            List<Community> communities = communityRepository.findByCreatedBy_Id(id);
            System.out.println("Found communities: " + communities.size());

            Set<User> patients = communities.stream()
                    .flatMap(community -> community.getMembers().stream())
                    .map(CommunityMember::getUser)
                    .collect(Collectors.toSet());

            System.out.println("Found patients: " + patients.size());

            List<UserDto> patientDtos = patients.stream()
                    .map(user -> modelMapper.map(user, UserDto.class))
                    .toList();

            return ResponseEntity.ok(patientDtos);
        } catch (Exception e) {
            System.out.println("Error in getDoctorPatients: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{doctorId}/patients/{patientId}/analyses")
    public ResponseEntity<List<NlpResultDto>> getPatientAnalyses(
            @PathVariable Long doctorId,
            @PathVariable Long patientId) {

        // Verify doctor has access to this patient
        List<Community> doctorCommunities = communityRepository.findByCreatedBy_Id(doctorId);
        boolean hasAccess = doctorCommunities.stream()
                .anyMatch(community -> community.getMembers().stream()
                        .anyMatch(cm -> cm.getUser().getId().equals(patientId))); // ✅ fixed

        if (!hasAccess) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<NlpResultDto> analyses = nlpService.getResultsByUser(patientId);
        return ResponseEntity.ok(analyses);
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<DoctorProfileDto>> getLeaderboard(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(doctorService.getLeaderboard(limit));
    }

    @PostMapping("/{doctorId}/recalculate-rank")
    public ResponseEntity<DoctorProfileDto> recalculateRank(@PathVariable Long doctorId) {
        return ResponseEntity.ok(doctorService.recalculateRank(doctorId));
    }

    @GetMapping("/available")
    public ResponseEntity<List<DoctorProfileDto>> getAvailableDoctors() {
        return ResponseEntity.ok(doctorService.getAvailableDoctors());
    }


}
