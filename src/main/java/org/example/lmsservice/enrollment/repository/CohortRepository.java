package org.example.lmsservice.enrollment.repository;

import org.example.lmsservice.enrollment.entity.Cohort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CohortRepository extends JpaRepository<Cohort, Long> {
}