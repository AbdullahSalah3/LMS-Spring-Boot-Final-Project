package org.example.lmsservice.grading.repository;

import org.example.lmsservice.grading.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCohortId(Long cohortId);
}