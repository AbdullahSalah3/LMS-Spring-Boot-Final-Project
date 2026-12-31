package org.example.lmsservice.common.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder {
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CohortRepository cohortRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    @PostConstruct
    void seed() {
        transactionTemplate.executeWithoutResult(status -> {
            if (userRepository.count() > 0) {
                return;
            }

            LmsUser admin = createUser("Route Admin", "admin@routelms.local", UserRole.ADMIN);
            userRepository.save(admin);
            List<LmsUser> instructors = List.of(
                    createUser("Instructor One", "instructor1@routelms.local", UserRole.INSTRUCTOR),
                    createUser("Instructor Two", "instructor2@routelms.local", UserRole.INSTRUCTOR));
            userRepository.saveAll(instructors);

            List<LmsUser> students = new ArrayList<>();
            for (int i = 1; i <= 5; i++) {
                students.add(createUser("Student " + i, "student" + i + "@routelms.local", UserRole.STUDENT));
            }
            userRepository.saveAll(students);

            List<Course> courses = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                Course course = new Course();
                course.setTitle("Route LMS Course " + i);
                course.setDescription("Seeded course content for local development.");
                course.setLevel(i == 1 ? CourseLevel.BEGINNER : CourseLevel.INTERMEDIATE);
                course.setStatus(CourseStatus.PUBLISHED);
                course.setInstructor(instructors.get((i - 1) % instructors.size()));
                for (int lessonNumber = 1; lessonNumber <= 3; lessonNumber++) {
                    Lesson lesson = new Lesson();
                    lesson.setCourse(course);
                    lesson.setTitle("Course " + i + " lesson " + lessonNumber);
                    lesson.setContent("Seed lesson " + lessonNumber + " for course " + i + ".");
                    lesson.setOrderIndex(lessonNumber);
                    lesson.setDurationMinutes(30);
                    course.getLessons().add(lesson);
                }
                courses.add(courseRepository.save(course));
            }

            Cohort cohort = new Cohort();
            cohort.setCourse(courses.getFirst());
            cohort.setName("Spring Boot — Dev Cohort");
            cohort.setStartDate(LocalDate.now().plusDays(7));
            cohort.setEndDate(LocalDate.now().plusDays(67));
            cohort.setCapacity(30);
            cohortRepository.save(cohort);
        });
    }

    private LmsUser createUser(String fullName, String email, UserRole role) {
        LmsUser user = new LmsUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("RouteLms2026"));
        user.setRole(role);
        return user;
    }
}