package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ExecutionResultDTO {
    private Integer roundNumber;
    private Integer stateBefore;
    private Integer stateAfter;
    private List<Long> triggeredRuleIds;
    private Boolean completed;
}
