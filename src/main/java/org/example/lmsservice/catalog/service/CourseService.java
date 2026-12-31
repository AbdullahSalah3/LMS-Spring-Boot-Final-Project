package org.example.lmsservice.catalog.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.catalog.dto.CourseCreateRequest;
import org.example.lmsservice.catalog.dto.CourseDetail;
import org.example.lmsservice.catalog.dto.CourseListItem;
import org.example.lmsservice.catalog.dto.CoursePageResponse;
import org.example.lmsservice.catalog.dto.CourseUpdateRequest;
import org.example.lmsservice.catalog.dto.LessonRequest;
import org.example.lmsservice.catalog.dto.LessonResponse;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.entity.Lesson;
import org.example.lmsservice.catalog.entity.Tag;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.catalog.repository.LessonRepository;
import org.example.lmsservice.catalog.repository.TagRepository;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.JoinType;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final TagRepository tagRepository;

    @Transactional
    public CourseDetail create(CourseCreateRequest request, LmsUser currentUser) {
        ensureUniqueTitle(request.title(), null);
        Course course = new Course();
        course.setTitle(request.title().trim());
        course.setDescription(request.description().trim());
        course.setLevel(request.level());
        course.setStatus(CourseStatus.DRAFT);
        course.setInstructor(currentUser);
        course.setPrerequisite(resolvePrerequisite(request.prerequisiteId()));
        course.setTags(resolveTags(request.tags()));
        return CourseDetail.from(courseRepository.save(course));
    }

    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public CourseDetail update(Long id, CourseUpdateRequest request, LmsUser currentUser) {
        Course course = requireCourse(id);
        requireOwnerOrAdmin(course, currentUser);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw conflict("COURSE_ARCHIVED", "Archived courses cannot be updated");
        }
        ensureUniqueTitle(request.title(), id);
        course.setTitle(request.title().trim());
        course.setDescription(request.description().trim());
        course.setLevel(request.level());
        course.setPrerequisite(resolvePrerequisite(request.prerequisiteId()));
        course.getTags().clear();
        course.getTags().addAll(resolveTags(request.tags()));
        return CourseDetail.from(courseRepository.save(course));
    }

    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public LessonResponse addLesson(Long id, LessonRequest request, LmsUser currentUser) {
        Course course = requireCourse(id);
        requireOwnerOrAdmin(course, currentUser);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw conflict("COURSE_ARCHIVED", "Lessons cannot be added to archived courses");
        }
        if (lessonRepository.existsByCourseIdAndOrderIndex(id, request.orderIndex())) {
            throw conflict("DUPLICATE_LESSON_ORDER", "A lesson already uses this order index");
        }
        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setTitle(request.title().trim());
        lesson.setContent(request.content().trim());
        lesson.setOrderIndex(request.orderIndex());
        lesson.setDurationMinutes(request.durationMinutes());
        lesson = lessonRepository.save(lesson);
        course.setUpdatedAt(Instant.now());
        courseRepository.save(course);
        return LessonResponse.from(lesson);
    }

    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public CourseDetail publish(Long id, LmsUser currentUser) {
        Course course = requireCourse(id);
        requireOwnerOrAdmin(course, currentUser);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw conflict("INVALID_COURSE_STATUS", "Only draft courses can be published");
        }
        if (!lessonRepository.existsByCourseIdAndOrderIndexGreaterThanEqual(id, 1)) {
            throw conflict("COURSE_HAS_NO_LESSONS", "A course needs at least one lesson before publishing");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        return CourseDetail.from(courseRepository.save(course));
    }

    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public CourseDetail archive(Long id, LmsUser currentUser) {
        Course course = requireCourse(id);
        requireOwnerOrAdmin(course, currentUser);
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw conflict("INVALID_COURSE_STATUS", "Only published courses can be archived");
        }
        course.setStatus(CourseStatus.ARCHIVED);
        return CourseDetail.from(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public CoursePageResponse list(String q, org.example.lmsservice.common.entity.DomainEnums.CourseLevel level,
                                   String tag, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be non-negative and size must be between 1 and 50");
        }
        Sort sortBy = switch (sort) {
            case "title" -> Sort.by(Sort.Direction.ASC, "title");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT", "Sort must be title or newest");
        };

        Specification<Course> specification = (root, query, criteriaBuilder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(criteriaBuilder.equal(root.get("status"), CourseStatus.PUBLISHED));
            if (q != null && !q.isBlank()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("title")),
                        "%" + q.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (level != null) {
                predicates.add(criteriaBuilder.equal(root.get("level"), level));
            }
            if (tag != null && !tag.isBlank()) {
                var tags = root.join("tags", JoinType.INNER);
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(tags.get("name")),
                        tag.trim().toLowerCase(Locale.ROOT)));
                query.distinct(true);
            }
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Page<Course> result = courseRepository.findAll(specification, PageRequest.of(page, size, sortBy));
        return new CoursePageResponse(result.getContent().stream().map(CourseListItem::from).toList(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "courses", key = "#id.toString() + ':' + #currentUser.id")
    public CourseDetail detail(Long id, LmsUser currentUser) {
        Course course = courseRepository.findDetailedById(id).orElseThrow(() -> notFound("Course not found"));
        if (course.getStatus() != CourseStatus.PUBLISHED && !isOwnerOrAdmin(course, currentUser)) {
            throw notFound("Course not found");
        }
        return CourseDetail.from(course);
    }

    private Course requireCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> notFound("Course not found"));
    }

    private void requireOwnerOrAdmin(Course course, LmsUser currentUser) {
        if (!isOwnerOrAdmin(course, currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COURSE_FORBIDDEN", "You do not own this course");
        }
    }

    private boolean isOwnerOrAdmin(Course course, LmsUser currentUser) {
        return currentUser.getRole() == UserRole.ADMIN || course.getInstructor().getId().equals(currentUser.getId());
    }

    private void ensureUniqueTitle(String title, Long currentId) {
        courseRepository.findByTitleIgnoreCase(title.trim()).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw conflict("COURSE_TITLE_EXISTS", "A course already uses this title");
            }
        });
    }

    private Course resolvePrerequisite(Long prerequisiteId) {
        if (prerequisiteId == null) {
            return null;
        }
        return courseRepository.findById(prerequisiteId).orElseThrow(() -> notFound("Prerequisite course not found"));
    }

    private Set<Tag> resolveTags(Set<String> names) {
        Set<Tag> tags = new LinkedHashSet<>();
        if (names == null) {
            return tags;
        }
        for (String name : names) {
            String normalized = name.trim();
            Tag tag = tagRepository.findByNameIgnoreCase(normalized)
                    .orElseGet(() -> tagRepository.save(new Tag(normalized)));
            tags.add(tag);
        }
        return tags;
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    private ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}