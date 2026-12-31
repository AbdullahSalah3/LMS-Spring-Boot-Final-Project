package org.example.lmsservice.report.repository;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.report.dto.CohortReportItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class CohortReportDao {
    private static final String COHORT_REPORT_SQL = """
            SELECT cohort_id, course_title, cohort_name, enrolled_count, passed_count, average_final_grade
            FROM cohort_report_view
            GROUP BY cohort_id, course_title, cohort_name, enrolled_count, passed_count, average_final_grade
            HAVING MAX(enrolled_count) >= ?
            ORDER BY enrolled_count DESC, cohort_name ASC
            """;

    private final JdbcTemplate jdbcTemplate;

    public List<CohortReportItem> findByMinimumEnrollments(int minEnrollments) {
        if (minEnrollments < 0) {
            throw new IllegalArgumentException("Minimum enrollments cannot be negative");
        }
        return jdbcTemplate.query(COHORT_REPORT_SQL, (resultSet, rowNumber) -> new CohortReportItem(
                resultSet.getLong("cohort_id"), resultSet.getString("course_title"),
                resultSet.getString("cohort_name"), resultSet.getLong("enrolled_count"),
                resultSet.getLong("passed_count"), resultSet.getBigDecimal("average_final_grade")), minEnrollments);
    }
}