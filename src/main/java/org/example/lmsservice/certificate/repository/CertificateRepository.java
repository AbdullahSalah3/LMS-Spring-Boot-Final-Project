package org.example.lmsservice.certificate.repository;

import org.example.lmsservice.certificate.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByVerificationCode(String verificationCode);

    boolean existsByVerificationCode(String verificationCode);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.student", "enrollment.cohort", "enrollment.cohort.course"})
    @Query("select c from Certificate c where c.verificationCode = :code")
    Optional<Certificate> findDetailsByVerificationCode(@Param("code") String code);
}