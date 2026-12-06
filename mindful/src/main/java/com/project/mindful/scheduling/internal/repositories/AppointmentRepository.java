package com.project.mindful.scheduling.internal.repositories;

import com.project.mindful.scheduling.internal.enums.AppointmentStatus;
import com.project.mindful.scheduling.internal.models.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByUserId(Long userId);
    List<Appointment> findByDoctorId(Long doctorId);
    List<Appointment> findByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);

    @Query("SELECT a FROM Appointment a WHERE a.doctorId = :doctorId AND a.scheduledAt BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndDateRange(@Param("doctorId") Long doctorId,
                                                 @Param("start") LocalDateTime start,
                                                 @Param("end") LocalDateTime end);

    long countByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);
    boolean existsByDoctorIdAndHospitalIdAndStatusIn(Long doctorId, Long hospitalId, List<AppointmentStatus> states);

    @Query("""
            select count(a) > 0 from Appointment a left join a.availabilitySlot s
            where a.doctorId = :doctor and a.status in ('PENDING', 'CONFIRMED')
            and ((s.id is not null and s.startTime < :end and s.endTime > :start)
              or (s.id is null and a.scheduledAt >= :start and a.scheduledAt < :end))
            """)
    boolean hasReservationOverlap(@Param("doctor") Long doctor, @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);
}
