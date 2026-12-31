package org.example.lmsservice.catalog.repository;

import org.example.lmsservice.catalog.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {
    Optional<Course> findByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCase(String title);

}