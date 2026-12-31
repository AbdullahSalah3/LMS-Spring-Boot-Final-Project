package org.example.lmsservice.certificate.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class CertificateIssuedListener {
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void logIssuedCertificate(CertificateIssued event) {
        log.info("Certificate {} issued for enrollment {}", event.certificateId(), event.enrollmentId());
    }
}