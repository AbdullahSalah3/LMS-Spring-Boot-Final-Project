package org.example.lmsservice.enrollment.dto;

import java.math.BigDecimal;

public record LessonCompletionResponse(Long enrollmentId, Long lessonId, boolean completed,
                                       BigDecimal progressPercent) {
}