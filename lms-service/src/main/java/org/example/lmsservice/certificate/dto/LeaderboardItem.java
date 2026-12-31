package org.example.lmsservice.certificate.dto;

import java.math.BigDecimal;

public record LeaderboardItem(String studentName, BigDecimal grade, int rank) {
    public LeaderboardItem(String studentName, BigDecimal grade) {
        this(studentName, grade, 0);
    }

    public LeaderboardItem withRank(int rank) {
        return new LeaderboardItem(studentName, grade, rank);
    }
}