// AvailabilitySlotRepository.java
package com.project.mindful.scheduling.internal.repositories;

import com.project.mindful.scheduling.internal.models.AvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    @Query("select distinct a.doctorId from AvailabilitySlot a where a.isAvailable = true and a.startTime > CURRENT_TIMESTAMP")
    java.util.Set<Long> findDoctorIdsWithFutureSlots();

    List<AvailabilitySlot> findByDoctorIdAndStartTimeBetween(Long doctor, LocalDateTime start, LocalDateTime end);
    List<AvailabilitySlot> findByDoctorIdAndIsAvailableTrue(Long doctor);
    List<AvailabilitySlot> findByHospitalIdAndIsAvailableTrue(Long hospitalId);

    @Query("SELECT a FROM AvailabilitySlot a WHERE a.doctorId = :doctor AND a.hospital.id = :hospitalId AND a.isAvailable = true AND a.startTime >= :startTime")
    List<AvailabilitySlot> findAvailableSlots(@Param("doctor") Long doctor,
                                              @Param("hospitalId") Long hospitalId,
                                              @Param("startTime") LocalDateTime startTime);

    List<AvailabilitySlot> findByDoctorIdAndHospitalIdAndIsAvailableTrue(Long doctorId, Long hospitalId);

    boolean existsByDoctorIdAndStartTimeLessThanAndEndTimeGreaterThan(Long doctor, LocalDateTime end, LocalDateTime start);
    boolean existsByDoctorIdAndHospitalIdAndEndTimeAfter(Long doctorId, Long hospitalId, LocalDateTime time);
}