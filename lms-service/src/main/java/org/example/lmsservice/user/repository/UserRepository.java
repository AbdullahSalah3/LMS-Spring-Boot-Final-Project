package org.example.lmsservice.user.repository;

import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<LmsUser, Long> {
    Optional<LmsUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}