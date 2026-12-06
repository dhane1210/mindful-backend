package com.project.mindful.accounts.internal.services;

import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.accounts.internal.models.User;

import java.util.List;
import java.util.Set;

public interface DoctorService {
    DoctorProfileDto getDoctorProfile(Long doctorId);
    void awardBadge(Long doctorId, String badgeTier);
    List<DoctorProfileDto> getTopDoctors();
    void creditCommunityCreation(Long doctorId);
    DoctorProfileDto updatePostCreation(User doctor);
    DoctorProfileDto updatePatientInteraction(User doctor);
    DoctorProfileDto recalculateRank(Long doctorId, Long callerId, boolean administrator);
    List<DoctorProfileDto> getLeaderboard(int limit);
    List<DoctorProfileDto> getActiveDoctorProfiles(Set<Long> doctorIds);
}
