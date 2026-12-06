package com.project.mindful.accounts.internal.repositories;

import com.project.mindful.accounts.internal.models.DoctorBadgeHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorBadgeHistoryRepository extends JpaRepository<DoctorBadgeHistory, Long> {
    List<DoctorBadgeHistory> findByDoctorId(Long doctorId);
}