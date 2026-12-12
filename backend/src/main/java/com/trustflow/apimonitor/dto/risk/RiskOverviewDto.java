package com.trustflow.apimonitor.dto.risk;

import com.trustflow.apimonitor.dto.dashboard.RiskBucketDto;

import java.util.List;

public record RiskOverviewDto(
    Double averageRiskScore,
    long highRiskOrCriticalCount,
    List<RiskBucketDto> distribution,
    List<RiskAssessmentDto> serviceScores,
    List<RiskAssessmentDto> mostProblematicServices,
    List<RiskTrendPointDto> historicalRiskTrend,
    List<RuleFrequencyDto> frequentRules
) {
}
