package org.example.lmsservice.enrollment.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class EnrollmentConfirmedListener {
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void welcomeStudent(EnrollmentConfirmed event) {
        log.info("Welcome message queued for student {} in cohort {}", event.studentId(), event.cohortId());
    }
}