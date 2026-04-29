package com.rulelab.dto;

import lombok.Data;
import java.util.Map;

@Data
public class BatchSimulationRequest {
    private Integer runs;
    private Integer maxSteps;
    private Map<String, Integer> variables;
    private String mainVariable;
    private Boolean multiRound;
}
