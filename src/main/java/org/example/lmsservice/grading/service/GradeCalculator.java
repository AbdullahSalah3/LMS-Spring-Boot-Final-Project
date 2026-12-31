package org.example.lmsservice.grading.service;

import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class GradeCalculator {
    public BigDecimal calculate(Collection<Assignment> assignments, Collection<Submission> submissions) {
        Map<Long, BigDecimal> finalScores = submissions.stream()
                .filter(submission -> submission.getStatus() == SubmissionStatus.GRADED
                        && submission.getFinalScore() != null)
                .collect(Collectors.toMap(submission -> submission.getAssignment().getId(), Submission::getFinalScore,
                        (firstScore, ignored) -> firstScore));

        BigDecimal maxScoreTotal = assignments.stream()
                .map(assignment -> BigDecimal.valueOf(assignment.getMaxScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (maxScoreTotal.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal finalScoreTotal = assignments.stream()
                .map(assignment -> finalScores.getOrDefault(assignment.getId(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return finalScoreTotal.multiply(BigDecimal.valueOf(100))
                .divide(maxScoreTotal, 2, RoundingMode.HALF_UP);
    }
}