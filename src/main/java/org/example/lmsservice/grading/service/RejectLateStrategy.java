package org.example.lmsservice.grading.service;

import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.common.error.ApiException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Component
@Qualifier("rejectLateStrategy")
public class RejectLateStrategy implements LatePolicyStrategy {
    @Override
    public void validatePenaltyPercent(Integer penaltyPercent) {
        if (penaltyPercent != null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PENALTY_NOT_ALLOWED",
                    "A penalty percent is only allowed for FIXED_PENALTY");
        }
    }

    @Override
    public boolean rejects(Instant submittedAt, Instant dueAt) {
        return submittedAt.isAfter(dueAt);
    }

    @Override
    public BigDecimal calculateFinalScore(Assignment assignment, BigDecimal score, boolean late) {
        return score.setScale(2, RoundingMode.HALF_UP);
    }
}