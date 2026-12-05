package com.project.mindful.services;

import com.project.mindful.dtos.DoctorProfileDto;
import com.project.mindful.models.User;

import java.util.List;

public interface DoctorService {
    DoctorProfileDto getDoctorProfile(Long doctorId);
    void awardBadge(Long doctorId, String badgeTier);
    List<DoctorProfileDto> getTopDoctors();
    DoctorProfileDto updateCommunityCreation(User doctor);
    DoctorProfileDto updatePostCreation(User doctor);
    DoctorProfileDto updatePatientInteraction(User doctor);
    DoctorProfileDto recalculateRank(Long doctorId, Long callerId, boolean administrator);
    List<DoctorProfileDto> getLeaderboard(int limit);
    List<DoctorProfileDto> getAvailableDoctors();
}
