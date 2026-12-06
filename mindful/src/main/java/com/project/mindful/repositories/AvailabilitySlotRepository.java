// AvailabilitySlotRepository.java
package com.project.mindful.repositories;

import com.project.mindful.models.AvailabilitySlot;
import com.project.mindful.accounts.internal.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    List<AvailabilitySlot> findByDoctorAndStartTimeBetween(User doctor, LocalDateTime start, LocalDateTime end);
    List<AvailabilitySlot> findByDoctorAndIsAvailableTrue(User doctor);
    List<AvailabilitySlot> findByHospitalIdAndIsAvailableTrue(Long hospitalId);

    @Query("SELECT a FROM AvailabilitySlot a WHERE a.doctor = :doctor AND a.hospital.id = :hospitalId AND a.isAvailable = true AND a.startTime >= :startTime")
    List<AvailabilitySlot> findAvailableSlots(@Param("doctor") User doctor,
                                              @Param("hospitalId") Long hospitalId,
                                              @Param("startTime") LocalDateTime startTime);

    List<AvailabilitySlot> findByDoctorIdAndHospitalIdAndIsAvailableTrue(Long doctorId, Long hospitalId);

    boolean existsByDoctorAndStartTimeLessThanAndEndTimeGreaterThan(User doctor, LocalDateTime end, LocalDateTime start);
    boolean existsByDoctorIdAndHospitalIdAndEndTimeAfter(Long doctorId, Long hospitalId, LocalDateTime time);
}