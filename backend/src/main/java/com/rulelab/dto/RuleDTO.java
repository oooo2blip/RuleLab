package com.rulelab.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class RuleDTO {
    private Long id;
    private String conditionType;
    private Integer conditionValue;
    private String conditionVariable;
    private String actionType;
    private Integer actionValue;
    private String actionTargetVariable;
    private String actionSourceVariable;
    private Integer orderIndex;
    private Boolean enabled;
    
    private String nodeType;
    private Long parentId;
    private String branchType;
    private String conditionLogic;
    private RuleNodeDTO.ConditionGroupDTO conditionGroup;
    private List<Map<String, Object>> conditions;
    private Boolean hasElse;
    private Integer depth;
    private Double conditionProbability;
    private Integer actionMin;
    private Integer actionMax;
    
    private List<RuleDTO> thenChildren = new ArrayList<>();
    private List<RuleDTO> elseChildren = new ArrayList<>();
}
