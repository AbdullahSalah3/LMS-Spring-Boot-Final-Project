package org.example.lmsservice.catalog.repository;

import org.example.lmsservice.catalog.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    boolean existsByCourseIdAndOrderIndexGreaterThanEqual(Long courseId, Integer orderIndex);

    long countByCourseId(Long courseId);
}