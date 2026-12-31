package org.example.lmsservice.catalog.service;

import org.example.lmsservice.catalog.dto.CourseCreateRequest;
import org.example.lmsservice.catalog.dto.CourseUpdateRequest;
import org.example.lmsservice.catalog.dto.LessonRequest;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Tag;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.catalog.repository.TagRepository;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private TagRepository tagRepository;
    @InjectMocks
    private CourseService courseService;

    @Test
    void createsDraftOwnedByInstructorAndResolvesTags() {
        LmsUser instructor = user(11L, UserRole.INSTRUCTOR);
        when(courseRepository.findByTitleIgnoreCase("Java Course")).thenReturn(Optional.empty());
        when(tagRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = courseService.create(new CourseCreateRequest("Java Course", "Description", CourseLevel.BEGINNER,
                null, Set.of("Java")), instructor);

        assertEquals(CourseStatus.DRAFT, result.status());
        assertEquals("Instructor 11", result.instructorName());
        assertEquals(Set.of("Java"), result.tags());
    }

    @Test
    void duplicateLessonOrderReturnsConflict() {
        LmsUser instructor = user(11L, UserRole.INSTRUCTOR);
        Course course = course(7L, instructor, CourseStatus.DRAFT);
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course));
        when(lessonRepository.existsByCourseIdAndOrderIndex(7L, 1)).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class,
                () -> courseService.addLesson(7L, new LessonRequest("Lesson", "Content", 1, 25), instructor));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("DUPLICATE_LESSON_ORDER", exception.getCode());
    }

    @Test
    void publishingWithoutLessonsReturnsConflict() {
        LmsUser instructor = user(11L, UserRole.INSTRUCTOR);
        Course course = course(7L, instructor, CourseStatus.DRAFT);
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course));
        when(lessonRepository.existsByCourseIdAndOrderIndexGreaterThanEqual(7L, 1)).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class, () -> courseService.publish(7L, instructor));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("COURSE_HAS_NO_LESSONS", exception.getCode());
    }

    @Test
    void anotherInstructorCannotUpdateCourse() {
        LmsUser owner = user(11L, UserRole.INSTRUCTOR);
        LmsUser other = user(12L, UserRole.INSTRUCTOR);
        Course course = course(7L, owner, CourseStatus.DRAFT);
        when(courseRepository.findById(7L)).thenReturn(Optional.of(course));

        ApiException exception = assertThrows(ApiException.class, () -> courseService.update(7L,
                new CourseUpdateRequest("Updated Course", "Description", CourseLevel.ADVANCED, null, Set.of()), other));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    private LmsUser user(Long id, UserRole role) {
        LmsUser user = new LmsUser();
        user.setId(id);
        user.setFullName("Instructor " + id);
        user.setEmail("instructor" + id + "@example.com");
        user.setRole(role);
        return user;
    }

    private Course course(Long id, LmsUser instructor, CourseStatus status) {
        Course course = new Course();
        course.setId(id);
        course.setTitle("Course " + id);
        course.setDescription("Course content");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(status);
        course.setInstructor(instructor);
        return course;
    }
}