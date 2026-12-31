package org.example.lmsservice.catalog.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.catalog.dto.CourseCreateRequest;
import org.example.lmsservice.catalog.dto.CourseDetail;
import org.example.lmsservice.catalog.dto.CoursePageResponse;
import org.example.lmsservice.catalog.dto.CourseUpdateRequest;
import org.example.lmsservice.catalog.dto.LessonRequest;
import org.example.lmsservice.catalog.dto.LessonResponse;
import org.example.lmsservice.catalog.service.CourseService;
import org.example.lmsservice.common.entity.DomainEnums.CourseLevel;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    CourseDetail create(@Valid @RequestBody CourseCreateRequest request, @AuthenticationPrincipal LmsUser user) {
        return courseService.create(request, user);
    }

    @PutMapping("/{id}")
    CourseDetail update(@PathVariable Long id, @Valid @RequestBody CourseUpdateRequest request,
                        @AuthenticationPrincipal LmsUser user) {
        return courseService.update(id, request, user);
    }

    @PostMapping("/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    LessonResponse addLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest request,
                             @AuthenticationPrincipal LmsUser user) {
        return courseService.addLesson(id, request, user);
    }

    @PatchMapping("/{id}/publish")
    CourseDetail publish(@PathVariable Long id, @AuthenticationPrincipal LmsUser user) {
        return courseService.publish(id, user);
    }

    @PatchMapping("/{id}/archive")
    CourseDetail archive(@PathVariable Long id, @AuthenticationPrincipal LmsUser user) {
        return courseService.archive(id, user);
    }

    @GetMapping
    CoursePageResponse list(@RequestParam(required = false) String q,
                            @RequestParam(required = false) CourseLevel level,
                            @RequestParam(required = false) String tag,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(defaultValue = "newest") String sort) {
        return courseService.list(q, level, tag, page, size, sort);
    }

    @GetMapping("/{id}")
    CourseDetail detail(@PathVariable Long id, @AuthenticationPrincipal LmsUser user) {
        return courseService.detail(id, user);
    }
}