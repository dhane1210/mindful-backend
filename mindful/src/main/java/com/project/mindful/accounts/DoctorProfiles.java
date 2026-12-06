package com.project.mindful.accounts;

import com.project.mindful.accounts.internal.dtos.DoctorProfileDto;
import com.project.mindful.accounts.internal.services.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DoctorProfiles {
    private final DoctorService doctors;

    public List<Profile> findActiveProfiles(Set<Long> ids) {
        return doctors.getActiveDoctorProfiles(ids).stream().map(DoctorProfiles::toProfile).toList();
    }

    private static Profile toProfile(DoctorProfileDto profile) {
        var user = profile.getUser();
        return new Profile(profile.getId(), profile.getLicenseNo(), profile.getSpecialty(), profile.getXpPoints(),
                profile.getBadgeTier() == null ? null : profile.getBadgeTier().name(),
                new RosterUser(user.id(), user.username(), user.role() == null ? null : user.role().name(), user.createdAt()),
                profile.getTotalPoints(), profile.getCommunitiesCreated(), profile.getPostsCreated(),
                profile.getPatientsHelped(), profile.getEngagementScore());
    }

    public record Profile(Long id, String licenseNo, String specialty, Integer xpPoints, String badgeTier,
                          RosterUser user, Integer totalPoints, Integer communitiesCreated, Integer postsCreated,
                          Integer patientsHelped, Integer engagementScore) {}

    public record RosterUser(Long id, String username, String role, Instant createdAt) {}
}
