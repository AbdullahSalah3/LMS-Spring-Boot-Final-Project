package org.example.lmsservice.certificate.event;

public record CertificateIssued(Long certificateId, Long enrollmentId, String verificationCode) {
}