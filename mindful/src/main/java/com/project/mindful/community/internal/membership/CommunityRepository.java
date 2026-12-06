package com.project.mindful.community.internal.membership;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityRepository extends JpaRepository<Community, Long> {
    Optional<Community> findByName(String name);

    // If you have the ID field directly:
    List<Community> findByCreatedById(Long createdById);
}
