package com.rulelab.dto;

import lombok.Data;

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
}
