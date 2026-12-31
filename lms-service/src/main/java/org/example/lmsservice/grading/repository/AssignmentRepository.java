package org.example.lmsservice.grading.repository;

import org.example.lmsservice.grading.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCohortId(Long cohortId);

    @EntityGraph(attributePaths = {"cohort", "cohort.course", "cohort.course.instructor"})
    @Query("select a from Assignment a where a.id = :id")
    Optional<Assignment> findDetailedById(@Param("id") Long id);
}