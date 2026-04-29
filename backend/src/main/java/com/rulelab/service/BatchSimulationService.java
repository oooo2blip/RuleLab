package com.rulelab.service;

import com.rulelab.dto.BatchSimulationDTO;
import com.rulelab.dto.BatchSimulationRequest;
import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.VariableChangeDTO;
import com.rulelab.engine.RuleEngine;
import com.rulelab.engine.TreeRuleEngine;
import com.rulelab.entity.Rule;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchSimulationService {

    private final RuleEngine ruleEngine;
    private final TreeRuleEngine treeRuleEngine;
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

        boolean hasTreeStructure = rules.stream()
                .anyMatch(r -> r.isConditionBlock() || r.getParentId() != null);

        log.info("Batch simulation: hasTreeStructure={}", hasTreeStructure);

        List<BatchSimulationDTO.SingleRunResult> results = new ArrayList<>();
        List<Integer> allMainValues = new ArrayList<>();

        for (int i = 0; i < runs; i++) {
            int runNumber = i + 1;
            Map<String, Integer> runVariables = new LinkedHashMap<>(initialVariables);
            
            List<ExecutionResultDTO> executionSteps;
            
            if (hasTreeStructure) {
                if (multiRound) {
                    executionSteps = convertTreeResultsToExecutionResults(
                            treeRuleEngine.executeTreeRulesMultiRound(rules, runVariables),
                            true
                    );
                } else {
                    executionSteps = convertTreeResultsToExecutionResults(
                            treeRuleEngine.executeTreeRules(rules, runVariables),
                            false
                    );
                }
            } else {
                if (multiRound) {
                    executionSteps = ruleEngine.executeRulesMultiRound(rules, runVariables);
                } else {
                    executionSteps = ruleEngine.executeRules(rules, runVariables);
                }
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

    private List<ExecutionResultDTO> convertTreeResultsToExecutionResults(
            List<com.rulelab.dto.TreeExecutionResultDTO> treeResults,
            boolean isMultiRound) {
        
        List<ExecutionResultDTO> results = new ArrayList<>();
        
        if (isMultiRound) {
            Map<String, Integer> variablesBefore = new LinkedHashMap<>();
            Map<String, Integer> variablesAfter = new LinkedHashMap<>();
            List<VariableChangeDTO> allChanges = new ArrayList<>();
            int currentRound = 0;
            
            for (com.rulelab.dto.TreeExecutionResultDTO treeResult : treeResults) {
                if (treeResult.getRoundNumber() != currentRound) {
                    if (currentRound > 0) {
                        ExecutionResultDTO roundResult = ExecutionResultDTO.builder()
                                .roundNumber(currentRound)
                                .variablesBefore(new LinkedHashMap<>(variablesBefore))
                                .variablesAfter(new LinkedHashMap<>(variablesAfter))
                                .variableChanges(new ArrayList<>(allChanges))
                                .ruleTriggered(!allChanges.isEmpty())
                                .completed(false)
                                .build();
                        results.add(roundResult);
                    }
                    currentRound = treeResult.getRoundNumber();
                    variablesBefore = treeResult.getVariablesBefore() != null 
                            ? new LinkedHashMap<>(treeResult.getVariablesBefore()) 
                            : new LinkedHashMap<>();
                    variablesAfter = new LinkedHashMap<>();
                    allChanges = new ArrayList<>();
                }
                
                if (treeResult.getVariablesAfter() != null) {
                    variablesAfter = new LinkedHashMap<>(treeResult.getVariablesAfter());
                }
                if (treeResult.getVariableChanges() != null) {
                    allChanges.addAll(treeResult.getVariableChanges());
                }
            }
            
            if (currentRound > 0) {
                ExecutionResultDTO finalResult = ExecutionResultDTO.builder()
                        .roundNumber(currentRound)
                        .variablesBefore(variablesBefore)
                        .variablesAfter(variablesAfter)
                        .variableChanges(allChanges)
                        .ruleTriggered(!allChanges.isEmpty())
                        .completed(true)
                        .build();
                results.add(finalResult);
            }
        } else {
            int step = 0;
            for (com.rulelab.dto.TreeExecutionResultDTO treeResult : treeResults) {
                List<ExecutionResultDTO> flatResults = flattenTreeResult(treeResult, ++step);
                results.addAll(flatResults);
            }
            
            if (!results.isEmpty()) {
                results.get(results.size() - 1).setCompleted(true);
            }
        }
        
        return results;
    }

    private List<ExecutionResultDTO> flattenTreeResult(
            com.rulelab.dto.TreeExecutionResultDTO treeResult,
            int step) {
        
        List<ExecutionResultDTO> results = new ArrayList<>();
        
        ExecutionResultDTO.ExecutionResultDTOBuilder builder = ExecutionResultDTO.builder()
                .roundNumber(step)
                .triggeredRuleId(treeResult.getNodeId())
                .triggeredRuleName(
                        treeResult.getNodeType() != null 
                                ? (treeResult.getNodeType().equals("condition_block") ? "条件块" : "规则") 
                                : "规则"
                )
                .ruleEnabled(treeResult.getNodeEnabled())
                .variablesBefore(treeResult.getVariablesBefore())
                .variablesAfter(treeResult.getVariablesAfter())
                .variableChanges(treeResult.getVariableChanges())
                .ruleTriggered(treeResult.getConditionSatisfied() != null ? treeResult.getConditionSatisfied() : false)
                .completed(false);
        
        if (treeResult.getConditionResults() != null && !treeResult.getConditionResults().isEmpty()) {
            com.rulelab.dto.TreeExecutionResultDTO.ConditionResultDTO firstCond = treeResult.getConditionResults().get(0);
            builder.conditionType(firstCond.getConditionType())
                    .conditionVariable(firstCond.getConditionVariable())
                    .conditionValue(firstCond.getConditionValue())
                    .conditionVariableValue(firstCond.getCurrentValue())
                    .conditionExpression(firstCond.getExpression())
                    .conditionResult(firstCond.getResult());
        }
        
        if (treeResult.getActionResults() != null && !treeResult.getActionResults().isEmpty()) {
            com.rulelab.dto.TreeExecutionResultDTO.ActionResultDTO firstAction = treeResult.getActionResults().get(0);
            builder.actionType(firstAction.getActionType())
                    .actionTargetVariable(firstAction.getActionTargetVariable())
                    .actionSourceVariable(firstAction.getActionSourceVariable())
                    .actionValue(firstAction.getActionValue())
                    .actionExpression(firstAction.getExpression())
                    .actionTargetValueBefore(firstAction.getValueBefore())
                    .actionTargetValueAfter(firstAction.getValueAfter());
        }
        
        results.add(builder.build());
        
        if (treeResult.getThenBranchResults() != null) {
            for (com.rulelab.dto.TreeExecutionResultDTO child : treeResult.getThenBranchResults()) {
                results.addAll(flattenTreeResult(child, step));
            }
        }
        
        if (treeResult.getElseBranchResults() != null) {
            for (com.rulelab.dto.TreeExecutionResultDTO child : treeResult.getElseBranchResults()) {
                results.addAll(flattenTreeResult(child, step));
            }
        }
        
        return results;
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
