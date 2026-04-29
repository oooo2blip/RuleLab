package com.rulelab.service;

import com.rulelab.dto.BatchSimulationDTO;
import com.rulelab.dto.BatchSimulationRequest;
import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.engine.RuleEngine;
import com.rulelab.entity.Rule;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchSimulationService {

    private final RuleEngine ruleEngine;
    private final RuleRepository ruleRepository;

    public BatchSimulationDTO runBatchSimulation(BatchSimulationRequest request) {
        int runs = request.getRuns() != null ? request.getRuns() : 100;
        int maxSteps = request.getMaxSteps() != null ? request.getMaxSteps() : 50;
        Map<String, Integer> initialVariables = request.getVariables() != null ? 
                new LinkedHashMap<>(request.getVariables()) : new LinkedHashMap<>();
        String mainVariable = request.getMainVariable() != null ? request.getMainVariable() : "value";
        boolean multiRound = request.getMultiRound() != null ? request.getMultiRound() : false;

        if (initialVariables.isEmpty()) {
            initialVariables.put(mainVariable, 1);
        }

        log.info("Starting batch simulation: runs={}, maxSteps={}, initialVariables={}, mainVariable={}",
                runs, maxSteps, initialVariables, mainVariable);

        List<Rule> rules = ruleRepository.findAllByOrderByOrderIndexAsc();
        List<Rule> enabledRules = rules.stream()
                .filter(r -> r.getEnabled() == null || r.getEnabled())
                .collect(Collectors.toList());

        List<BatchSimulationDTO.SingleRunResult> results = new ArrayList<>();
        List<Integer> allMainValues = new ArrayList<>();

        for (int i = 0; i < runs; i++) {
            int runNumber = i + 1;
            Map<String, Integer> runVariables = new LinkedHashMap<>(initialVariables);
            
            List<ExecutionResultDTO> executionSteps;
            
            if (multiRound) {
                executionSteps = ruleEngine.executeRulesMultiRound(enabledRules, runVariables);
            } else {
                executionSteps = ruleEngine.executeRules(enabledRules, runVariables);
            }
            
            Map<String, Integer> finalVariables = new LinkedHashMap<>();
            if (!executionSteps.isEmpty()) {
                finalVariables = executionSteps.get(executionSteps.size() - 1).getVariablesAfter();
            }
            
            int mainValue = finalVariables.getOrDefault(mainVariable, 0);
            allMainValues.add(mainValue);
            
            results.add(BatchSimulationDTO.SingleRunResult.builder()
                    .runNumber(runNumber)
                    .finalVariables(finalVariables)
                    .mainVariableValue(mainValue)
                    .executionSteps(executionSteps)
                    .build());
            
            log.debug("Run {} completed: mainVariable={}", runNumber, mainValue);
        }

        BatchSimulationDTO.Statistics statistics = calculateStatistics(allMainValues);
        
        log.info("Batch simulation completed: runs={}, avg={}, max={}, min={}",
                runs, statistics.getAvg(), statistics.getMax(), statistics.getMin());

        return BatchSimulationDTO.builder()
                .results(results)
                .statistics(statistics)
                .mainVariable(mainVariable)
                .build();
    }

    private BatchSimulationDTO.Statistics calculateStatistics(List<Integer> values) {
        if (values.isEmpty()) {
            return BatchSimulationDTO.Statistics.builder()
                    .avg(0.0)
                    .max(0)
                    .min(0)
                    .median(0.0)
                    .allValues(new ArrayList<>())
                    .build();
        }

        double sum = values.stream().mapToInt(Integer::intValue).sum();
        double avg = sum / values.size();
        int max = Collections.max(values);
        int min = Collections.min(values);
        
        List<Integer> sortedValues = new ArrayList<>(values);
        Collections.sort(sortedValues);
        double median;
        int size = sortedValues.size();
        if (size % 2 == 0) {
            median = (sortedValues.get(size / 2 - 1) + sortedValues.get(size / 2)) / 2.0;
        } else {
            median = sortedValues.get(size / 2);
        }

        return BatchSimulationDTO.Statistics.builder()
                .avg(avg)
                .max(max)
                .min(min)
                .median(median)
                .allValues(new ArrayList<>(values))
                .build();
    }
}
