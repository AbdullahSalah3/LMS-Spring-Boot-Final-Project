package org.example.lmsservice.certificate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.lmsservice.enrollment.entity.Enrollment;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "certificates")
@Getter
@Setter
@NoArgsConstructor
public class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true)
    private Enrollment enrollment;

    @Column(name = "verification_code", nullable = false, unique = true, length = 8)
    private String verificationCode;

    @Column(name = "final_grade", nullable = false, precision = 5, scale = 2)
    private BigDecimal finalGrade;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Enrollment enrollment;
        private String verificationCode;
        private BigDecimal finalGrade;
        private Instant issuedAt = Instant.now();

        public Builder enrollment(Enrollment enrollment) {
            this.enrollment = enrollment;
            return this;
        }

        public Builder verificationCode(String verificationCode) {
            this.verificationCode = verificationCode;
            return this;
        }

        public Builder finalGrade(BigDecimal finalGrade) {
            this.finalGrade = finalGrade;
            return this;
        }

        public Builder issuedAt(Instant issuedAt) {
            this.issuedAt = issuedAt;
            return this;
        }

        public Certificate build() {
            Certificate certificate = new Certificate();
            certificate.setEnrollment(enrollment);
            certificate.setVerificationCode(verificationCode);
            certificate.setFinalGrade(finalGrade);
            certificate.setIssuedAt(issuedAt);
            return certificate;
        }
    }
}