package org.example.lmsservice.grading.service;

import org.example.lmsservice.common.entity.DomainEnums.LatePolicy;
import org.example.lmsservice.common.entity.DomainEnums.SubmissionStatus;
import org.example.lmsservice.grading.entity.Assignment;
import org.example.lmsservice.grading.entity.Submission;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeCalculatorTest {
    private final GradeCalculator calculator = new GradeCalculator();

    @Test
    void noSubmissionsProducesZeroPercent() {
        List<Assignment> assignments = List.of(assignment(1L, 50), assignment(2L, 50));

        assertEquals(new BigDecimal("0.00"), calculator.calculate(assignments, List.of()));
    }

    @Test
    void missingAndUngradedSubmissionsCountAsZero() {
        Assignment first = assignment(1L, 40);
        Assignment second = assignment(2L, 60);
        Submission ungraded = submission(first, SubmissionStatus.SUBMITTED, null);

        assertEquals(new BigDecimal("0.00"), calculator.calculate(List.of(first, second), List.of(ungraded)));
    }

    @Test
    void roundsPercentageHalfUpToTwoPlaces() {
        Assignment assignment = assignment(1L, 6);
        Submission submission = submission(assignment, SubmissionStatus.GRADED, new BigDecimal("1.00"));

        assertEquals(new BigDecimal("16.67"), calculator.calculate(List.of(assignment), List.of(submission)));
    }

    @Test
    void fixedPenaltyReducesLateFinalScore() {
        Assignment assignment = assignment(1L, 100);
        assignment.setLatePolicy(LatePolicy.FIXED_PENALTY);
        assignment.setPenaltyPercent(25);

        assertEquals(new BigDecimal("60.00"), new FixedPenaltyStrategy()
                .calculateFinalScore(assignment, new BigDecimal("80.00"), true));
    }

    private Assignment assignment(Long id, int maxScore) {
        Assignment assignment = new Assignment();
        assignment.setId(id);
        assignment.setMaxScore(maxScore);
        return assignment;
    }

    private Submission submission(Assignment assignment, SubmissionStatus status, BigDecimal finalScore) {
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStatus(status);
        submission.setFinalScore(finalScore);
        return submission;
    }
}