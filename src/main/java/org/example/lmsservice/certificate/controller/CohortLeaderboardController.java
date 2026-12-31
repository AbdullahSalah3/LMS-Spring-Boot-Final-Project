package org.example.lmsservice.certificate.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.certificate.dto.LeaderboardItem;
import org.example.lmsservice.certificate.service.CohortLeaderboardService;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cohorts")
@RequiredArgsConstructor
public class CohortLeaderboardController {
    private final CohortLeaderboardService leaderboardService;

    @GetMapping("/{cohortId}/leaderboard")
    List<LeaderboardItem> leaderboard(@PathVariable Long cohortId, @AuthenticationPrincipal LmsUser user) {
        return leaderboardService.leaderboard(cohortId, user);
    }
}