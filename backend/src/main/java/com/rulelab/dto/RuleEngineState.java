package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RuleEngineState {
    private Boolean isRunning;
    private Integer currentState;
    private Integer currentRound;
    private List<ExecutionResultDTO> executionHistory;
}
