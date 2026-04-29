package com.rulelab.dto;

import lombok.Data;

@Data
public class VariableChangeDTO {
    private String variableName;
    private Integer valueBefore;
    private Integer valueAfter;
}
