package org.example.lmsservice.certificate.dto;

import org.example.lmsservice.certificate.entity.Certificate;

import java.math.BigDecimal;
import java.time.Instant;

public record CertificateVerificationResponse(String studentName, String courseTitle, BigDecimal finalGrade,
                                              Instant issuedAt) {
    public static CertificateVerificationResponse from(Certificate certificate) {
        return new CertificateVerificationResponse(certificate.getEnrollment().getStudent().getFullName(),
                certificate.getEnrollment().getCohort().getCourse().getTitle(), certificate.getFinalGrade(),
                certificate.getIssuedAt());
    }
}