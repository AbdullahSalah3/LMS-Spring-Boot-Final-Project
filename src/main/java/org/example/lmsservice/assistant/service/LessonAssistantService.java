package org.example.lmsservice.assistant.service;

import org.example.lmsservice.assistant.client.AssistantClient;
import org.example.lmsservice.assistant.client.AssistantUnavailableException;
import org.example.lmsservice.assistant.dto.AssistantAnswer;
import org.example.lmsservice.common.config.LmsProperties;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class LessonAssistantService {
    private final LessonRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssistantClient assistantClient;
    private final LmsProperties properties;
    private final ConcurrentHashMap<Long, RateWindow> rateWindows = new ConcurrentHashMap<>();

    public LessonAssistantService(LessonRepository lessonRepository, EnrollmentRepository enrollmentRepository,
                                  AssistantClient assistantClient, LmsProperties properties) {
        this.lessonRepository = lessonRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assistantClient = assistantClient;
        this.properties = properties;
    }

    public AssistantAnswer ask(Long lessonId, String question, LmsUser student) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Lesson not found"));
        Long courseId = lesson.getCourse().getId();
        if (!enrollmentRepository.existsForStudentAndCourseWithStatus(student.getId(), courseId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACTIVE_ENROLLMENT_REQUIRED",
                    "An active enrollment in this course is required");
        }
        if (!consumeRequest(student.getId())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ASSISTANT_RATE_LIMITED",
                    "Assistant question limit reached for this hour");
        }
        try {
            return new AssistantAnswer(assistantClient.askLessonQuestion(lesson.getTitle(), lesson.getContent(), question).content());
        } catch (AssistantUnavailableException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ASSISTANT_UNAVAILABLE",
                    "Assistant service is unavailable");
        }
    }

    private boolean consumeRequest(Long studentId) {
        Instant now = Instant.now();
        Duration window = properties.getAssistantRateWindow();
        AtomicBoolean accepted = new AtomicBoolean();
        rateWindows.compute(studentId, (key, existing) -> {
            if (existing == null || !now.isBefore(existing.startedAt().plus(window))) {
                accepted.set(true);
                return new RateWindow(now, 1);
            }
            if (existing.count() >= properties.getAssistantRateLimit()) {
                return existing;
            }
            accepted.set(true);
            return new RateWindow(existing.startedAt(), existing.count() + 1);
        });
        return accepted.get();
    }

    private record RateWindow(Instant startedAt, int count) {
    }
}