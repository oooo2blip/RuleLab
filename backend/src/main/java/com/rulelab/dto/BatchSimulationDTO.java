package com.rulelab.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class BatchSimulationDTO {
    
    private List<SingleRunResult> results;
    private Statistics statistics;
    private String mainVariable;
    
    @Data
    @Builder
    public static class SingleRunResult {
        private int runNumber;
        private Map<String, Integer> finalVariables;
        private int mainVariableValue;
        private List<ExecutionResultDTO> executionSteps;
    }
    
    @Data
    @Builder
    public static class Statistics {
        private double avg;
        private int max;
        private int min;
        private double median;
        private List<Integer> allValues;
    }
}
