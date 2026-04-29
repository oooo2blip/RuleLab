package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class ExecutionResultDTO {
    private Integer roundNumber;
    private Long triggeredRuleId;
    private String triggeredRuleName;
    private String conditionVariable;
    private String actionTargetVariable;
    private Map<String, Integer> variablesBefore;
    private Map<String, Integer> variablesAfter;
    private List<VariableChangeDTO> variableChanges;
    private Boolean ruleTriggered;
    private Boolean completed;
}
