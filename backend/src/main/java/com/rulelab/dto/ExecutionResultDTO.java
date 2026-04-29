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
    private Integer ruleOrderIndex;
    private Boolean ruleEnabled;

    private String conditionType;
    private String conditionVariable;
    private Integer conditionValue;
    private Integer conditionVariableValue;
    private String conditionExpression;
    private Boolean conditionResult;

    private String actionType;
    private String actionTargetVariable;
    private String actionSourceVariable;
    private Integer actionValue;
    private String actionExpression;
    private Integer actionTargetValueBefore;
    private Integer actionTargetValueAfter;

    private Map<String, Integer> variablesBefore;
    private Map<String, Integer> variablesAfter;
    private List<VariableChangeDTO> variableChanges;

    private Boolean ruleTriggered;
    private Boolean completed;
}
