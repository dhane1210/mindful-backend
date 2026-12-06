// HospitalRepository.java
package com.project.mindful.scheduling.internal.repositories;

import com.project.mindful.scheduling.internal.models.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HospitalRepository extends JpaRepository<Hospital, Long> {
}