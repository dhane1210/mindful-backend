package com.project.mindful.services.impl;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.enums.BadgeTier;
import com.project.mindful.models.DoctorBadgeHistory;
import com.project.mindful.models.DoctorProfile;
import com.project.mindful.repositories.DoctorBadgeHistoryRepository;
import com.project.mindful.repositories.DoctorProfileRepository;
import com.project.mindful.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorProfileRepository profileRepository;
    private final DoctorBadgeHistoryRepository badgeHistoryRepository;
    private final ModelMapper modelMapper;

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

        profile.setBadgeTier(BadgeTier.valueOf(badgeTier.toUpperCase()));
        profileRepository.save(profile);

        badgeHistoryRepository.save(DoctorBadgeHistory.builder()
                .doctor(profile)
                .badgeTier(BadgeTier.valueOf(badgeTier.toUpperCase()))
                .build());
    }

    @Override
    public List<DoctorProfileDto> getTopDoctors() {
        return profileRepository.findTop5ByOrderByXpPointsDesc().stream()
                .map(p -> modelMapper.map(p, DoctorProfileDto.class))
                .toList();
    }
}
