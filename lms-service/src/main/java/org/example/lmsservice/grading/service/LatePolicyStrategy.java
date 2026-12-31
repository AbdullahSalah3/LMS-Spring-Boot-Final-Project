package org.example.lmsservice.grading.service;

import org.example.lmsservice.grading.entity.Assignment;

import java.math.BigDecimal;
import java.time.Instant;

public interface LatePolicyStrategy {
    void validatePenaltyPercent(Integer penaltyPercent);

    boolean rejects(Instant submittedAt, Instant dueAt);

    BigDecimal calculateFinalScore(Assignment assignment, BigDecimal score, boolean late);
}