package com.rulelab.dto;

import lombok.Data;
import java.util.Map;

@Data
public class ExecutionStartRequest {
    private Integer initialValue;
    private Map<String, Integer> initialVariables;
    private Boolean multiRound;
}
