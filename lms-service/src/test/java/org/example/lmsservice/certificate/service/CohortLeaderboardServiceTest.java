package org.example.lmsservice.certificate.service;

import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.grading.service.GradeCalculator;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CohortLeaderboardServiceTest {
    @Mock
    private CohortRepository cohortRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private SubmissionRepository submissionRepository;
    private final GradeCalculator gradeCalculator = new GradeCalculator();
    @InjectMocks
    private CohortLeaderboardService leaderboardService;

    @Test
    void sortsGradesDescendingAndNamesAscendingForTies() {
        LmsUser instructor = user(90L, "Course Instructor", UserRole.INSTRUCTOR);
        Cohort cohort = cohort(instructor);
        LmsUser viewer = user(2L, "Zed Student", UserRole.STUDENT);
        Enrollment zed = enrollment(viewer, cohort, new BigDecimal("80.00"));
        Enrollment amy = enrollment(user(1L, "Amy Student", UserRole.STUDENT), cohort, new BigDecimal("80.00"));
        when(cohortRepository.findById(4L)).thenReturn(Optional.of(cohort));
        when(enrollmentRepository.findByStudentIdAndCohortId(2L, 4L)).thenReturn(Optional.of(zed));
        when(assignmentRepository.findByCohortId(4L)).thenReturn(List.of());
        when(enrollmentRepository.findAllByCohortId(4L)).thenReturn(List.of(zed, amy));

        var result = leaderboardService.leaderboard(4L, viewer);

        assertEquals("Amy Student", result.getFirst().studentName());
        assertEquals(1, result.getFirst().rank());
        assertEquals("Zed Student", result.get(1).studentName());
    }

    private Cohort cohort(LmsUser instructor) {
        Course course = new Course();
        course.setId(3L);
        course.setTitle("Course");
        course.setDescription("Description");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(instructor);
        Cohort cohort = new Cohort();
        cohort.setId(4L);
        cohort.setCourse(course);
        cohort.setName("Cohort");
        cohort.setStatus(CohortStatus.IN_PROGRESS);
        cohort.setCapacity(10);
        return cohort;
    }

    private Enrollment enrollment(LmsUser user, Cohort cohort, BigDecimal grade) {
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(user);
        enrollment.setCohort(cohort);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setFinalGrade(grade);
        return enrollment;
    }

    private LmsUser user(Long id, String name, UserRole role) {
        LmsUser user = new LmsUser();
        user.setId(id);
        user.setFullName(name);
        user.setEmail("user" + id + "@example.com");
        user.setRole(role);
        return user;
    }
}