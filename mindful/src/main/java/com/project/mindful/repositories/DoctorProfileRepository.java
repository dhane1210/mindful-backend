package com.project.mindful.repositories;

import com.project.mindful.models.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    Optional<DoctorProfile> findByLicenseNo(String licenseNo);
    List<DoctorProfile> findTop5ByOrderByXpPointsDesc();
}
