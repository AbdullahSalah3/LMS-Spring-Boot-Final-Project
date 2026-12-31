package org.example.lmsservice.report.dto;

import java.math.BigDecimal;

public record CohortReportItem(Long cohortId, String courseTitle, String cohortName, Long enrolledCount,
                               Long passedCount, BigDecimal averageFinalGrade) {
}