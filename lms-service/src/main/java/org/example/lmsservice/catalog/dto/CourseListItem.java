package org.example.lmsservice.catalog.dto;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;

import java.time.Instant;

public record CourseListItem(Long id, String title, String description, CourseLevel level, CourseStatus status,
                             Instant createdAt) {
    public static CourseListItem from(Course course) {
        return new CourseListItem(course.getId(), course.getTitle(), course.getDescription(), course.getLevel(),
                course.getStatus(), course.getCreatedAt());
    }
}