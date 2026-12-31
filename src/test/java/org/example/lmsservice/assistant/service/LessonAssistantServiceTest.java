package org.example.lmsservice.assistant.service;

import org.example.lmsservice.assistant.client.AssistantClient;
import org.example.lmsservice.assistant.client.AssistantUnavailableException;
import org.example.lmsservice.assistant.dto.AssistantResponse;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.common.config.LmsProperties;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonAssistantServiceTest {
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private AssistantClient assistantClient;
    private LessonAssistantService lessonAssistantService;

    @BeforeEach
    void setUp() {
        LmsProperties properties = new LmsProperties();
        properties.setAssistantRateLimit(10);
        properties.setAssistantRateWindow(Duration.ofHours(1));
        lessonAssistantService = new LessonAssistantService(lessonRepository, enrollmentRepository,
                assistantClient, properties);
    }

    @Test
    void mapsAssistantFailureToServiceUnavailable() {
        LmsUser student = student();
        when(lessonRepository.findById(2L)).thenReturn(Optional.of(lesson()));
        when(enrollmentRepository.existsForStudentAndCourseWithStatus(10L, 3L,
                org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus.ACTIVE)).thenReturn(true);
        when(assistantClient.askLessonQuestion("Lesson", "Lesson content", "Question"))
                .thenThrow(new AssistantUnavailableException());

        var exception = assertThrows(org.example.lmsservice.common.error.ApiException.class,
                () -> lessonAssistantService.ask(2L, "Question", student));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("ASSISTANT_UNAVAILABLE", exception.getCode());
    }

    @Test
    void enforcesTenQuestionsPerStudentPerHour() {
        LmsUser student = student();
        when(lessonRepository.findById(2L)).thenReturn(Optional.of(lesson()));
        when(enrollmentRepository.existsForStudentAndCourseWithStatus(10L, 3L,
                org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus.ACTIVE)).thenReturn(true);
        when(assistantClient.askLessonQuestion("Lesson", "Lesson content", "Question"))
                .thenReturn(new AssistantResponse("Answer"));

        for (int request = 0; request < 10; request++) {
            assertEquals("Answer", lessonAssistantService.ask(2L, "Question", student).answer());
        }
        var exception = assertThrows(org.example.lmsservice.common.error.ApiException.class,
                () -> lessonAssistantService.ask(2L, "Question", student));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
        assertEquals("ASSISTANT_RATE_LIMITED", exception.getCode());
    }

    private Lesson lesson() {
        Course course = new Course();
        course.setId(3L);
        Lesson lesson = new Lesson();
        lesson.setId(2L);
        lesson.setCourse(course);
        lesson.setTitle("Lesson");
        lesson.setContent("Lesson content");
        return lesson;
    }

    private LmsUser student() {
        LmsUser student = new LmsUser();
        student.setId(10L);
        student.setEmail("student@example.com");
        return student;
    }
}