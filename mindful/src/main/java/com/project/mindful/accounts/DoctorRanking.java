package com.project.mindful.accounts;

import com.project.mindful.accounts.internal.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DoctorRanking {
    private final DoctorService doctors;

    public void creditCommunityCreation(Long doctorId) {
        doctors.creditCommunityCreation(doctorId);
    }
}
