package org.example.lmsservice.catalog.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.example.lmsservice.catalog.dto.CourseDetail;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.entity.Tag;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {"spring.jpa.show-sql=true", "spring.jpa.properties.hibernate.format_sql=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"})
@ActiveProfiles("test")
@Import(CourseDetailQueryTest.CacheTestConfig.class)
class CourseDetailQueryTest {
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private LessonRepository lessonRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @TestConfiguration
    static class CacheTestConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("courses");
        }
    }

    @Test
    void loadsCourseDetailAndItsRelations() {
        LmsUser instructor = new LmsUser();
        instructor.setFullName("Course Instructor");
        instructor.setEmail("catalog-instructor@example.com");
        instructor.setPassword("hashed-password");
        instructor.setRole(UserRole.INSTRUCTOR);
        userRepository.saveAndFlush(instructor);

        Tag tag = tagRepository.saveAndFlush(new Tag("Java"));
        Course course = new Course();
        course.setTitle("Catalog Query Course");
        course.setDescription("Course detail query test");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(instructor);
        course.getTags().add(tag);
        course = courseRepository.saveAndFlush(course);
        for (int order = 1; order <= 3; order++) {
            Lesson lesson = new Lesson();
            lesson.setCourse(course);
            lesson.setTitle("Lesson " + order);
            lesson.setContent("Content " + order);
            lesson.setOrderIndex(order);
            lesson.setDurationMinutes(30);
            lessonRepository.save(lesson);
        }
        entityManager.flush();
        entityManager.clear();
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        System.out.println("COURSE_DETAIL_SQL_START");
        CourseDetail detail = CourseDetail.from(courseRepository.findDetailedById(course.getId()).orElseThrow());
        System.out.println("COURSE_DETAIL_SQL_END");

        assertEquals("Course Instructor", detail.instructorName());
        assertEquals(1, detail.tags().size());
        assertEquals(3, detail.lessons().size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }
}