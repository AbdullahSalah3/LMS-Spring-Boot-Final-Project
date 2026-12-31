package org.example.lmsservice.enrollment.service;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.dto.CohortCreateRequest;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CohortServiceTest {
    @Mock
    private CohortRepository cohortRepository;
    @Mock
    private CourseRepository courseRepository;
    @InjectMocks
    private CohortService cohortService;

    @Test
    void createsOpenCohortForPublishedCourse() {
        Course course = course(CourseStatus.PUBLISHED);
        when(courseRepository.findById(3L)).thenReturn(Optional.of(course));
        when(cohortRepository.save(any(Cohort.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var cohort = cohortService.create(new CohortCreateRequest(3L, "Autumn", LocalDate.now(),
                LocalDate.now().plusDays(30), 20));

        assertEquals(CohortStatus.OPEN, cohort.status());
        assertEquals(20, cohort.capacity());
    }

    @Test
    void rejectsEndDateThatDoesNotFollowStartDate() {
        ApiException exception = assertThrows(ApiException.class, () -> cohortService.create(
                new CohortCreateRequest(3L, "Autumn", LocalDate.now(), LocalDate.now(), 20)));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
        assertEquals("INVALID_COHORT_DATES", exception.getCode());
    }

    @Test
    void onlyAllowsSpecifiedStatusTransitions() {
        Cohort cohort = new Cohort();
        cohort.setId(8L);
        cohort.setCourse(course(CourseStatus.PUBLISHED));
        cohort.setName("Autumn");
        cohort.setStartDate(LocalDate.now());
        cohort.setEndDate(LocalDate.now().plusDays(30));
        cohort.setCapacity(20);
        cohort.setStatus(CohortStatus.COMPLETED);
        when(cohortRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(cohort));

        ApiException exception = assertThrows(ApiException.class,
                () -> cohortService.changeStatus(8L, CohortStatus.IN_PROGRESS));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("INVALID_COHORT_STATUS_TRANSITION", exception.getCode());
    }

    private Course course(CourseStatus status) {
        Course course = new Course();
        course.setId(3L);
        course.setTitle("Published Course");
        course.setDescription("Course content");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(status);
        return course;
    }
}