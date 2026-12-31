package org.example.lmsservice.enrollment.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.catalog.entity.Course;
import org.example.lmsservice.catalog.repository.CourseRepository;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.CourseStatus;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.dto.CohortCreateRequest;
import org.example.lmsservice.enrollment.dto.CohortResponse;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class CohortService {
    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;

    @Transactional
    public CohortResponse create(CohortCreateRequest request) {
        if (request.startDate().isBefore(LocalDate.now()) || !request.endDate().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_COHORT_DATES",
                    "Start date must be today or later and end date must be after start date");
        }
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Course not found"));
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED", "Cohorts require a published course");
        }
        Cohort cohort = new Cohort();
        cohort.setCourse(course);
        cohort.setName(request.name().trim());
        cohort.setStartDate(request.startDate());
        cohort.setEndDate(request.endDate());
        cohort.setCapacity(request.capacity());
        cohort.setStatus(CohortStatus.OPEN);
        return CohortResponse.from(cohortRepository.save(cohort));
    }

    @Transactional
    public CohortResponse changeStatus(Long id, CohortStatus nextStatus) {
        Cohort cohort = cohortRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Cohort not found"));
        boolean validTransition = (cohort.getStatus() == CohortStatus.OPEN && nextStatus == CohortStatus.IN_PROGRESS)
                || ((cohort.getStatus() == CohortStatus.OPEN || cohort.getStatus() == CohortStatus.IN_PROGRESS)
                && nextStatus == CohortStatus.CANCELLED);
        if (!validTransition) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_COHORT_STATUS_TRANSITION",
                    "The requested cohort status transition is not allowed");
        }
        cohort.setStatus(nextStatus);
        return CohortResponse.from(cohortRepository.save(cohort));
    }
}