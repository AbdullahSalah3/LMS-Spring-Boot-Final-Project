package org.example.lmsservice.enrollment.repository;

import jakarta.persistence.LockModeType;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CohortRepository extends JpaRepository<Cohort, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cohort c where c.id = :id")
    Optional<Cohort> findByIdForUpdate(@Param("id") Long id);
}