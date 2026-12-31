package org.example.lmsservice.catalog.repository;

import org.example.lmsservice.catalog.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {
    Optional<Course> findByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCase(String title);

    @EntityGraph(attributePaths = {"instructor", "tags", "lessons"})
    @Query("select distinct c from Course c where c.id = :id")
    Optional<Course> findDetailedById(@Param("id") Long id);

}