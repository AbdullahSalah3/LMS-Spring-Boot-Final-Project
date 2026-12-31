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
@Qualifier("fixedPenaltyStrategy")
public class FixedPenaltyStrategy implements LatePolicyStrategy {
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    @Override
    public void validatePenaltyPercent(Integer penaltyPercent) {
        if (penaltyPercent == null || penaltyPercent < 0 || penaltyPercent > 50) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_PENALTY_PERCENT",
                    "Penalty percent must be between zero and fifty");
        }
    }

    @Override
    public boolean rejects(Instant submittedAt, Instant dueAt) {
        return false;
    }

    @Override
    public BigDecimal calculateFinalScore(Assignment assignment, BigDecimal score, boolean late) {
        if (!late) {
            return score.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal remainingPercent = ONE_HUNDRED.subtract(BigDecimal.valueOf(assignment.getPenaltyPercent()));
        return score.multiply(remainingPercent).divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
    }
}