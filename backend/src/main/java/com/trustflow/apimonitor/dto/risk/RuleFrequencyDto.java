package com.trustflow.apimonitor.dto.risk;

public record RuleFrequencyDto(
    String ruleName,
    long triggerCount
) {
}
