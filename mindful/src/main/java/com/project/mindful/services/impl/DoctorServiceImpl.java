package com.project.mindful.services.impl;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.enums.BadgeTier;
import com.project.mindful.models.*;
import com.project.mindful.repositories.DoctorBadgeHistoryRepository;
import com.project.mindful.repositories.DoctorProfileRepository;
import com.project.mindful.services.DoctorService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorProfileRepository profileRepository;
    private final DoctorBadgeHistoryRepository badgeHistoryRepository;
    private final ModelMapper modelMapper;

    // Points configuration
    private static final int COMMUNITY_CREATION_POINTS = 50;
    private static final int POST_CREATION_POINTS = 10;
    private static final int PATIENT_HELPED_POINTS = 5;
    private static final int ENGAGEMENT_BONUS_POINTS = 20;

    // Tier thresholds
    private static final int NOVICE_THRESHOLD = 0;
    private static final int INTERMEDIATE_THRESHOLD = 100;
    private static final int EXPERT_THRESHOLD = 300;
    private static final int MASTER_THRESHOLD = 600;
    private static final int GRANDMASTER_THRESHOLD = 1000;



    @Override
    public DoctorProfileDto getDoctorProfile(Long doctorId) {
        return profileRepository.findById(doctorId)
                .map(p -> modelMapper.map(p, DoctorProfileDto.class))
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
    }

    @Override
    public void awardBadge(Long doctorId, String badgeTier) {
        DoctorProfile profile = profileRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        // Fix: Handle case sensitivity properly
        String normalizedTier = badgeTier.toUpperCase().trim();

        try {
            BadgeTier tier = BadgeTier.valueOf(normalizedTier);
            profile.setBadgeTier(tier);
            profileRepository.save(profile);

            badgeHistoryRepository.save(DoctorBadgeHistory.builder()
                    .doctor(profile)
                    .badgeTier(tier)
                    .build());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid badge tier: " + badgeTier);
        }
    }

    @Override
    public List<DoctorProfileDto> getTopDoctors() {
        return profileRepository.findTop5ByOrderByXpPointsDesc().stream()
                .map(p -> modelMapper.map(p, DoctorProfileDto.class))
                .toList();
    }

    // Add these helper methods if needed for the controller
//    public Map<String, Object> getDoctorStats(Long doctorId) {
//        Map<String, Object> stats = new HashMap<>();
//
//        List<Community> communities = communityRepository.findByCreatedBy(doctorId);
//        stats.put("totalCommunities", communities.size());
//
//        // ... other stats logic
//        return stats;
//    }


    // ✅ NEW: Ranking methods
    @Override
    @Transactional
    public DoctorProfileDto updateCommunityCreation(User doctor) {
        DoctorProfile profile = getDoctorProfileEntity(doctor.getId());
        profile.setCommunitiesCreated(profile.getCommunitiesCreated() + 1);
        profile.setTotalPoints(profile.getTotalPoints() + COMMUNITY_CREATION_POINTS);
        return updateRankAndSave(profile);
    }

    @Override
    @Transactional
    public DoctorProfileDto updatePostCreation(User doctor) {
        DoctorProfile profile = getDoctorProfileEntity(doctor.getId());
        profile.setPostsCreated(profile.getPostsCreated() + 1);
        profile.setTotalPoints(profile.getTotalPoints() + POST_CREATION_POINTS);

        // Engagement bonus every 10 posts
        if (profile.getPostsCreated() % 10 == 0) {
            profile.setEngagementScore(profile.getEngagementScore() + 1);
            profile.setTotalPoints(profile.getTotalPoints() + ENGAGEMENT_BONUS_POINTS);
        }

        return updateRankAndSave(profile);
    }

    @Override
    @Transactional
    public DoctorProfileDto updatePatientInteraction(User doctor) {
        DoctorProfile profile = getDoctorProfileEntity(doctor.getId());
        profile.setPatientsHelped(profile.getPatientsHelped() + 1);
        profile.setTotalPoints(profile.getTotalPoints() + PATIENT_HELPED_POINTS);
        return updateRankAndSave(profile);
    }

    @Override
    @Transactional
    public DoctorProfileDto recalculateRank(Long doctorId) {
        DoctorProfile profile = getDoctorProfileEntity(doctorId);
        return updateRankAndSave(profile);
    }

    @Override
    public List<DoctorProfileDto> getLeaderboard(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<DoctorProfile> topDoctors = profileRepository.findTopByOrderByTotalPointsDesc(pageable);
        return topDoctors.stream()
                .map(p -> modelMapper.map(p, DoctorProfileDto.class))
                .toList();
    }

    private DoctorProfile getDoctorProfileEntity(Long doctorId) {
        return profileRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
    }

    private BadgeTier calculateBadgeTier(Integer totalPoints) {
        if (totalPoints >= GRANDMASTER_THRESHOLD) {
            return BadgeTier.GRANDMASTER;
        } else if (totalPoints >= MASTER_THRESHOLD) {
            return BadgeTier.MASTER;
        } else if (totalPoints >= EXPERT_THRESHOLD) {
            return BadgeTier.EXPERT;
        } else if (totalPoints >= INTERMEDIATE_THRESHOLD) {
            return BadgeTier.INTERMEDIATE;
        } else {
            return BadgeTier.NOVICE;
        }
    }

    private DoctorProfileDto updateRankAndSave(DoctorProfile profile) {
        // Calculate new badge tier based on total points
        BadgeTier newTier = calculateBadgeTier(profile.getTotalPoints());

        // Update both badge systems for consistency
        profile.setBadgeTier(newTier);

        // Also update xpPoints to maintain backward compatibility
        profile.setXpPoints(profile.getTotalPoints());

        DoctorProfile savedProfile = profileRepository.save(profile);
        return modelMapper.map(savedProfile, DoctorProfileDto.class);
    }

    @Override
    public List<DoctorProfileDto> getAvailableDoctors() {
        // Get doctors who have available time slots
        List<DoctorProfile> availableDoctors = profileRepository.findDoctorsWithAvailability();

        return availableDoctors.stream()
                .map(profile -> modelMapper.map(profile, DoctorProfileDto.class))
                .collect(Collectors.toList());
    }
}
