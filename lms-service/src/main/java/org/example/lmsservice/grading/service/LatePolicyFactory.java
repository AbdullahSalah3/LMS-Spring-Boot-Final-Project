package org.example.lmsservice.grading.service;

import org.example.lmsservice.common.entity.DomainEnums.LatePolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class LatePolicyFactory {
    private final Map<LatePolicy, LatePolicyStrategy> strategies;

    public LatePolicyFactory(@Qualifier("rejectLateStrategy") LatePolicyStrategy rejectLateStrategy,
                             @Qualifier("fixedPenaltyStrategy") LatePolicyStrategy fixedPenaltyStrategy) {
        strategies = Map.of(LatePolicy.REJECT_LATE, rejectLateStrategy, LatePolicy.FIXED_PENALTY, fixedPenaltyStrategy);
    }

    public LatePolicyStrategy forPolicy(LatePolicy policy) {
        LatePolicyStrategy strategy = strategies.get(policy);
        if (strategy == null) {
            throw new IllegalArgumentException("No late policy strategy registered for " + policy);
        }
        return strategy;
    }
}