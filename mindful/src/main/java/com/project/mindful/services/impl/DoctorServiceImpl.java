package com.project.mindful.services.impl;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.enums.BadgeTier;
import com.project.mindful.models.Community;
import com.project.mindful.models.DoctorBadgeHistory;
import com.project.mindful.models.DoctorProfile;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.DoctorBadgeHistoryRepository;
import com.project.mindful.repositories.DoctorProfileRepository;
import com.project.mindful.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorProfileRepository profileRepository;
    private final DoctorBadgeHistoryRepository badgeHistoryRepository;
    private final ModelMapper modelMapper;
    private final CommunityRepository communityRepository;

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
}
