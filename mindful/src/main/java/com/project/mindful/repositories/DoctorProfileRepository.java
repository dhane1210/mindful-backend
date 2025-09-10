package com.project.mindful.repositories;

import com.project.mindful.models.DoctorProfile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    Optional<DoctorProfile> findByLicenseNo(String licenseNo);
    List<DoctorProfile> findTop5ByOrderByXpPointsDesc();

    // ✅ NEW: For ranking system
    @Query("SELECT dp FROM DoctorProfile dp ORDER BY dp.totalPoints DESC")
    List<DoctorProfile> findTopByOrderByTotalPointsDesc(Pageable pageable);

    // Alternative without @Query
    List<DoctorProfile> findTop10ByOrderByTotalPointsDesc();

    @Query("SELECT DISTINCT dp FROM DoctorProfile dp " +
            "JOIN User u ON dp.user.id = u.id " +
            "JOIN AvailabilitySlot a ON a.doctor.id = u.id " +
            "WHERE a.isAvailable = true AND a.startTime > CURRENT_TIMESTAMP")
    List<DoctorProfile> findDoctorsWithAvailability();
}
