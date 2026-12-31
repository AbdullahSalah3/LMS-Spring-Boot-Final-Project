package org.example.lmsservice.certificate.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.certificate.dto.CertificateVerificationResponse;
import org.example.lmsservice.certificate.dto.CohortCloseResponse;
import org.example.lmsservice.certificate.entity.Certificate;
import org.example.lmsservice.certificate.event.CertificateIssued;
import org.example.lmsservice.certificate.repository.CertificateRepository;
import org.example.lmsservice.common.entity.DomainEnums.CohortStatus;
import org.example.lmsservice.common.entity.DomainEnums.EnrollmentStatus;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.enrollment.entity.Cohort;
import org.example.lmsservice.enrollment.entity.Enrollment;
import org.example.lmsservice.enrollment.repository.CohortRepository;
import org.example.lmsservice.enrollment.repository.EnrollmentRepository;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.example.lmsservice.grading.repository.AssignmentRepository;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.example.lmsservice.grading.service.GradeCalculator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CertificateService {
    private static final String CODE_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CertificateRepository certificateRepository;
    private final GradeCalculator gradeCalculator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CohortCloseResponse closeCohort(Long cohortId) {
        Cohort cohort = cohortRepository.findByIdForUpdate(cohortId)
                .orElseThrow(() -> notFound("Cohort not found"));
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw conflict("COHORT_NOT_IN_PROGRESS", "Only in-progress cohorts can be closed");
        }
        List<Assignment> assignments = assignmentRepository.findByCohortId(cohortId);
        if (assignments.isEmpty()) {
            throw conflict("NO_ASSIGNMENTS", "A cohort cannot be closed without assignments");
        }

        List<Enrollment> activeEnrollments = enrollmentRepository.findByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        int passed = 0;
        int failed = 0;
        int issued = 0;
        List<String> verificationCodes = new ArrayList<>();
        for (Enrollment enrollment : activeEnrollments) {
            List<Submission> submissions = submissionRepository.findByStudentIdAndAssignmentCohortId(
                    enrollment.getStudent().getId(), cohortId);
            BigDecimal finalGrade = gradeCalculator.calculate(assignments, submissions);
            enrollment.setFinalGrade(finalGrade);
            if (finalGrade.compareTo(BigDecimal.valueOf(60)) >= 0) {
                enrollment.setStatus(EnrollmentStatus.PASSED);
                Certificate certificate = Certificate.builder()
                        .enrollment(enrollment)
                        .verificationCode(nextVerificationCode())
                        .finalGrade(finalGrade)
                        .issuedAt(Instant.now())
                        .build();
                certificate = certificateRepository.save(certificate);
                eventPublisher.publishEvent(new CertificateIssued(certificate.getId(), enrollment.getId(),
                        certificate.getVerificationCode()));
                verificationCodes.add(certificate.getVerificationCode());
                passed++;
                issued++;
            } else {
                enrollment.setStatus(EnrollmentStatus.FAILED);
                failed++;
            }
            enrollmentRepository.save(enrollment);
        }
        cohort.setStatus(CohortStatus.COMPLETED);
        cohortRepository.save(cohort);
        return new CohortCloseResponse(cohortId, cohort.getStatus(), passed, failed, issued, verificationCodes);
    }

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String code) {
        Certificate certificate = certificateRepository.findDetailsByVerificationCode(code)
                .orElseThrow(() -> notFound("Certificate not found"));
        return CertificateVerificationResponse.from(certificate);
    }

    private String nextVerificationCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                builder.append(CODE_CHARACTERS.charAt(RANDOM.nextInt(CODE_CHARACTERS.length())));
            }
            code = builder.toString();
        } while (certificateRepository.existsByVerificationCode(code));
        return code;
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    private ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}