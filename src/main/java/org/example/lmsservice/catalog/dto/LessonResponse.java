package org.example.lmsservice.catalog.dto;

import org.example.lmsservice.catalog.entity.Lesson;

public record LessonResponse(Long id, String title, String content, Integer orderIndex, Integer durationMinutes) {
    public static LessonResponse from(Lesson lesson) {
        return new LessonResponse(lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getOrderIndex(),
                lesson.getDurationMinutes());
    }
}