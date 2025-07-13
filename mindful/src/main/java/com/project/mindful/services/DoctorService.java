package com.project.mindful.services;

import com.project.mindful.dtos.DoctorProfileDto;

import java.util.List;

public interface DoctorService {
    DoctorProfileDto getDoctorProfile(Long doctorId);
    void awardBadge(Long doctorId, String badgeTier);
    List<DoctorProfileDto> getTopDoctors();
}
