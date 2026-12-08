package com.project.mindful.accounts.internal.repositories;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    java.util.Optional<User> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByStatusAndRole(UserStatus status, Role role);
    List<User> findByRoleInOrderByCreatedAtDescIdDesc(List<Role> roles);
    boolean existsByUsername(String username);
}
