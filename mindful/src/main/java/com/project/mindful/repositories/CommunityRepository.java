package com.project.mindful.repositories;

import com.project.mindful.models.Community;
import com.project.mindful.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityRepository extends JpaRepository<Community, Long> {
    Optional<Community> findByName(String name);
    List<Community> findByCreatedBy_Id(Long userId); // Add this method
    User id(Long id);
}
