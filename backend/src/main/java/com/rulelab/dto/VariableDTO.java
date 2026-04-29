package com.rulelab.dto;

import lombok.Data;

@Data
public class VariableDTO {
    private Long id;
    private String name;
    private Integer initialValue;
    private Boolean isPrimary;
    private Integer orderIndex;
}
