package com.rulelab.dto;

import lombok.Data;

@Data
public class RuleDTO {
    private Long id;
    private String conditionType;
    private Integer conditionValue;
    private String actionType;
    private Integer actionValue;
    private Integer orderIndex;
    private Boolean enabled;
}
