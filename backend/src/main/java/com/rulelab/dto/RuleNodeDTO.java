package com.rulelab.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleNodeDTO {
    
    private Long id;
    
    private String nodeType;
    
    private Boolean enabled;
    
    private Integer orderIndex;
    
    private String ruleName;
    
    private ConditionGroupDTO condition;
    
    private List<RuleActionDTO> actions;
    
    private List<RuleNodeDTO> thenChildren;
    
    private List<RuleNodeDTO> elseChildren;
    
    private Long parentId;
    
    private String parentType;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConditionGroupDTO {
        private String logic;
        private List<ConditionDTO> conditions;
        private List<ConditionGroupDTO> groups;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConditionDTO {
        private String conditionType;
        private String conditionVariable;
        private Integer conditionValue;
        private Double conditionProbability;
        private Integer conditionMin;
        private Integer conditionMax;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleActionDTO {
        private String actionType;
        private String actionTargetVariable;
        private String actionSourceVariable;
        private Integer actionValue;
        private Integer actionMin;
        private Integer actionMax;
    }
}
