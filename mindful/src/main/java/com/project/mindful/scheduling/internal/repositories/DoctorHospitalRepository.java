// DoctorHospitalRepository.java
package com.project.mindful.scheduling.internal.repositories;

import com.project.mindful.scheduling.internal.models.DoctorHospital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorHospitalRepository extends JpaRepository<DoctorHospital, Long> {
    List<DoctorHospital> findByDoctorId(Long doctor);
    boolean existsByDoctorIdAndHospitalId(Long doctor, Long hospitalId);
}