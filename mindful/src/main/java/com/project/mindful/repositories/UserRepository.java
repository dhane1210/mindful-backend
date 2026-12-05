package com.project.mindful.repositories;

import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByStatusAndRole(UserStatus status, Role role);
    boolean existsByUsername(String username);
}
