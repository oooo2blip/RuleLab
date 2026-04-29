package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class TreeExecutionResultDTO {
    
    private Long nodeId;
    private String nodeType;
    private String ruleName;
    private Integer roundNumber;
    private Integer depth;
    
    private List<ConditionResultDTO> conditionResults;
    private Boolean conditionSatisfied;
    
    private List<ActionResultDTO> actionResults;
    private Boolean actionsExecuted;
    
    private Map<String, Integer> variablesBefore;
    private Map<String, Integer> variablesAfter;
    private List<VariableChangeDTO> variableChanges;
    
    private List<TreeExecutionResultDTO> thenBranchResults;
    private List<TreeExecutionResultDTO> elseBranchResults;
    
    private String branchTaken;
    private Boolean nodeEnabled;
    
    @Data
    @Builder
    public static class ConditionResultDTO {
        private String conditionType;
        private String conditionVariable;
        private Integer conditionValue;
        private Double conditionProbability;
        private Integer currentValue;
        private Boolean result;
        private String expression;
    }
    
    @Data
    @Builder
    public static class ActionResultDTO {
        private String actionType;
        private String actionTargetVariable;
        private String actionSourceVariable;
        private Integer actionValue;
        private Integer valueBefore;
        private Integer valueAfter;
        private Integer randomMin;
        private Integer randomMax;
        private Integer randomResult;
        private String expression;
    }
}
