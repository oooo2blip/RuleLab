package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class RuleEngineState {
    private Boolean isRunning;
    private Integer currentRound;
    private Map<String, Integer> currentVariables;
    private List<ExecutionResultDTO> executionHistory;
}
