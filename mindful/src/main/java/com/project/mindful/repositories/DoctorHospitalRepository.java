// DoctorHospitalRepository.java
package com.project.mindful.repositories;

import com.project.mindful.models.DoctorHospital;
import com.project.mindful.accounts.internal.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorHospitalRepository extends JpaRepository<DoctorHospital, Long> {
    List<DoctorHospital> findByDoctor(User doctor);
    boolean existsByDoctorAndHospitalId(User doctor, Long hospitalId);
}