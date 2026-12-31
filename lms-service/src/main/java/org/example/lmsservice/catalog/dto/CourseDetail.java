package org.example.lmsservice.catalog.dto;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public record CourseDetail(Long id, String title, String description, CourseLevel level, CourseStatus status,
                           String instructorName, Set<String> tags, List<LessonResponse> lessons,
                           Instant createdAt, Instant updatedAt) {
    public static CourseDetail from(Course course) {
        Set<String> tags = course.getTags().stream().map(tag -> tag.getName())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        List<LessonResponse> lessons = course.getLessons().stream()
                .sorted(Comparator.comparing(Lesson -> Lesson.getOrderIndex()))
                .map(LessonResponse::from).toList();
        return new CourseDetail(course.getId(), course.getTitle(), course.getDescription(), course.getLevel(),
                course.getStatus(), course.getInstructor().getFullName(), tags, lessons,
                course.getCreatedAt(), course.getUpdatedAt());
    }
}