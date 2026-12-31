package org.example.lmsservice;

import org.example.lmsservice.auth.dto.AuthResponse;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.certificate.entity.Certificate;
import org.example.lmsservice.certificate.repository.CertificateRepository;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.example.lmsservice.assistant.client.AssistantClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class LmsJourneyIntegrationTest {
    @Container
    private static final GenericContainer<?> ORACLE = new GenericContainer<>(
            DockerImageName.parse("gvenzl/oracle-free:23-slim"))
            .withEnv("ORACLE_PASSWORD", "test-oracle-password")
            .withEnv("APP_USER", "lms")
            .withEnv("APP_USER_PASSWORD", "test-oracle-password")
            .withExposedPorts(1521)
            .waitingFor(Wait.forLogMessage(".*DATABASE IS READY TO USE!.*\\n", 1))
            .withStartupTimeout(Duration.ofMinutes(5));

    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>(
            DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

    @DynamicPropertySource
    static void containers(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:oracle:thin:@" + ORACLE.getHost() + ":"
                + ORACLE.getMappedPort(1521) + "/FREEPDB1");
        registry.add("spring.datasource.driver-class-name", () -> "oracle.jdbc.OracleDriver");
        registry.add("spring.datasource.username", () -> "lms");
        registry.add("spring.datasource.password", () -> "test-oracle-password");
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.cache.type", () -> "redis");
    }

    @LocalServerPort
    private int port;
    @Autowired
    private TestRestTemplate restTemplate;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private LessonRepository lessonRepository;
    @Autowired
    private CohortRepository cohortRepository;
    @Autowired
    private CertificateRepository certificateRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private AssistantClient assistantClient;

    private Long cohortId;
    private List<Long> lessonIds;

    @BeforeEach
    void setUpFixture() {
        LmsUser instructor = createUser("Journey Instructor", "journey-instructor@example.com",
                "InstructorPass123", UserRole.INSTRUCTOR);
        LmsUser admin = createUser("Journey Admin", "journey-admin@example.com", "AdminPass123", UserRole.ADMIN);
        Course course = new Course();
        course.setTitle("Journey Course");
        course.setDescription("Course for the end-to-end journey");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(instructor);
        course = courseRepository.saveAndFlush(course);
        for (int order = 1; order <= 2; order++) {
            Lesson lesson = new Lesson();
            lesson.setCourse(course);
            lesson.setTitle("Journey Lesson " + order);
            lesson.setContent("Lesson content " + order);
            lesson.setOrderIndex(order);
            lesson.setDurationMinutes(20);
            lessonRepository.save(lesson);
        }
        lessonRepository.flush();
        lessonIds = lessonRepository.findAll().stream().map(Lesson::getId).toList();
        Cohort cohort = new Cohort();
        cohort.setCourse(course);
        cohort.setName("Journey Cohort");
        cohort.setStartDate(LocalDate.now());
        cohort.setEndDate(LocalDate.now().plusDays(30));
        cohort.setCapacity(10);
        cohortId = cohortRepository.saveAndFlush(cohort).getId();
    }

    @Test
    void registerEnrollCompleteSubmitGradeCloseAndVerify() {
        ResponseEntity<?> registration = restTemplate.postForEntity(url("/api/v1/auth/register"), Map.of(
                "fullName", "Journey Student", "email", "journey-student@example.com",
                "password", "StudentPass123"), Object.class);
        assertEquals(HttpStatus.CREATED, registration.getStatusCode());

        String studentToken = login("journey-student@example.com", "StudentPass123");
        String instructorToken = login("journey-instructor@example.com", "InstructorPass123");
        String adminToken = login("journey-admin@example.com", "AdminPass123");

        ResponseEntity<?> enrollment = restTemplate.exchange(url("/api/v1/cohorts/" + cohortId + "/enrollments"),
                HttpMethod.POST, jsonEntity(Map.of(), studentToken), Object.class);
        assertEquals(HttpStatus.CREATED, enrollment.getStatusCode());

        ResponseEntity<?> inProgress = restTemplate.exchange(url("/api/v1/admin/cohorts/" + cohortId + "/status"),
                HttpMethod.PATCH, jsonEntity(Map.of("status", "IN_PROGRESS"), adminToken), Object.class);
        assertEquals(HttpStatus.OK, inProgress.getStatusCode());

        for (Long lessonId : lessonIds) {
            ResponseEntity<?> completion = restTemplate.exchange(url("/api/v1/enrollments/"
                            + enrollmentId(enrollment) + "/lessons/" + lessonId + "/complete"), HttpMethod.POST,
                    jsonEntity(Map.of(), studentToken), Object.class);
            assertEquals(HttpStatus.OK, completion.getStatusCode());
        }

        ResponseEntity<Map> assignment = restTemplate.exchange(url("/api/v1/cohorts/" + cohortId + "/assignments"),
                HttpMethod.POST, jsonEntity(Map.of("title", "Journey Assignment", "description", "Complete the work",
                        "maxScore", 100, "dueAt", Instant.now().plusSeconds(3600).toString(),
                        "latePolicy", "FIXED_PENALTY", "penaltyPercent", 10), instructorToken), Map.class);
        assertEquals(HttpStatus.CREATED, assignment.getStatusCode());
        Long assignmentId = ((Number) assignment.getBody().get("id")).longValue();

        ResponseEntity<Map> submission = restTemplate.exchange(url("/api/v1/assignments/" + assignmentId + "/submissions"),
                HttpMethod.POST, jsonEntity(Map.of("content", "Completed project"), studentToken), Map.class);
        assertEquals(HttpStatus.CREATED, submission.getStatusCode());
        Long submissionId = ((Number) submission.getBody().get("id")).longValue();

        ResponseEntity<?> grade = restTemplate.exchange(url("/api/v1/submissions/" + submissionId + "/grade"),
                HttpMethod.PUT, jsonEntity(Map.of("score", 90, "feedback", "Strong work"), instructorToken), Object.class);
        assertEquals(HttpStatus.OK, grade.getStatusCode());

        ResponseEntity<?> close = restTemplate.exchange(url("/api/v1/admin/cohorts/" + cohortId + "/close"),
                HttpMethod.POST, jsonEntity(Map.of(), adminToken), Object.class);
        assertEquals(HttpStatus.OK, close.getStatusCode());
        assertEquals(1, certificateRepository.count());
        Certificate certificate = certificateRepository.findAll().getFirst();

        ResponseEntity<Map> verification = restTemplate.getForEntity(
                url("/api/v1/certificates/verify/" + certificate.getVerificationCode()), Map.class);
        assertEquals(HttpStatus.OK, verification.getStatusCode());
        assertEquals("Journey Student", verification.getBody().get("studentName"));
        assertTrue(certificate.getVerificationCode().matches("[A-Z0-9]{8}"));
    }

    private LmsUser createUser(String name, String email, String password, UserRole role) {
        LmsUser user = new LmsUser();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }

    private String login(String email, String password) {
        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(url("/api/v1/auth/login"),
                Map.of("email", email, "password", password), AuthResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody().accessToken();
    }

    private long enrollmentId(ResponseEntity<?> response) {
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        return ((Number) body.get("id")).longValue();
    }

    private HttpEntity<Object> jsonEntity(Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return new HttpEntity<>(body, headers);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}