package com.rulelab.service;

import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.RuleEngineState;
import com.rulelab.dto.VariableDTO;
import com.rulelab.dto.VariableChangeDTO;
import com.rulelab.engine.RuleEngine;
import com.rulelab.engine.TreeRuleEngine;
import com.rulelab.entity.Rule;
import com.rulelab.repository.ExecutionRecordRepository;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionService {

    private final RuleEngine ruleEngine;
    private final TreeRuleEngine treeRuleEngine;
    private final RuleRepository ruleRepository;
    private final ExecutionRecordRepository executionRecordRepository;
    private final VariableService variableService;

    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicInteger currentRound = new AtomicInteger(0);
    private final AtomicReference<Map<String, Integer>> currentVariables = new AtomicReference<>(new LinkedHashMap<>());
    private final AtomicReference<List<ExecutionResultDTO>> executionHistory = new AtomicReference<>(new ArrayList<>());

    public RuleEngineState startExecution(Map<String, Integer> initialVariables, boolean multiRound) {
        if (isRunning.get()) {
            return getCurrentState();
        }

        isRunning.set(true);
        currentVariables.set(new LinkedHashMap<>(initialVariables));
        currentRound.set(0);
        executionHistory.set(new ArrayList<>());

        log.info("Starting execution with initial variables: {}, multiRound={}", initialVariables, multiRound);

        List<Rule> allRules = ruleRepository.findAllByOrderByOrderIndexAsc();
        
        new Thread(() -> {
            try {
                List<ExecutionResultDTO> results;
                
                boolean hasTreeStructure = allRules.stream()
                        .anyMatch(r -> r.isConditionBlock() || r.getParentId() != null);
                
                if (hasTreeStructure) {
                    log.info("Using TreeRuleEngine for tree structure rules");
                    if (multiRound) {
                        results = convertTreeResultsToExecutionResults(
                                treeRuleEngine.executeTreeRulesMultiRound(allRules, initialVariables),
                                true
                        );
                    } else {
                        results = convertTreeResultsToExecutionResults(
                                treeRuleEngine.executeTreeRules(allRules, initialVariables),
                                false
                        );
                    }
                } else {
                    log.info("Using RuleEngine for flat rules");
                    if (multiRound) {
                        results = ruleEngine.executeRulesMultiRound(allRules, initialVariables);
                    } else {
                        results = ruleEngine.executeRules(allRules, initialVariables);
                    }
                }
                
                for (ExecutionResultDTO result : results) {
                    currentRound.set(result.getRoundNumber());
                    currentVariables.set(new LinkedHashMap<>(result.getVariablesAfter()));
                    
                    List<ExecutionResultDTO> currentHistory = new ArrayList<>(executionHistory.get());
                    currentHistory.add(result);
                    executionHistory.set(currentHistory);
                    
                    Thread.sleep(200);
                }
                
                log.info("Execution completed after {} steps/rounds", results.size());
            } catch (InterruptedException e) {
                log.warn("Execution interrupted", e);
                Thread.currentThread().interrupt();
            } finally {
                isRunning.set(false);
            }
        }).start();

        return getCurrentState();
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

    public RuleEngineState startExecution(int initialValue) {
        Map<String, Integer> variables = new LinkedHashMap<>();
        variables.put("value", initialValue);
        
        List<VariableDTO> dbVariables = variableService.getAllVariables();
        for (VariableDTO var : dbVariables) {
            if (!"value".equals(var.getName())) {
                variables.put(var.getName(), var.getInitialValue() != null ? var.getInitialValue() : 0);
            }
        }
        
        return startExecution(variables, false);
    }

    public RuleEngineState resetExecution() {
        isRunning.set(false);
        currentRound.set(0);
        currentVariables.set(new LinkedHashMap<>());
        executionHistory.set(new ArrayList<>());
        executionRecordRepository.deleteAll();
        log.info("Execution reset");
        return getCurrentState();
    }

    public RuleEngineState getCurrentState() {
        return RuleEngineState.builder()
                .isRunning(isRunning.get())
                .currentRound(currentRound.get())
                .currentVariables(new LinkedHashMap<>(currentVariables.get()))
                .executionHistory(new ArrayList<>(executionHistory.get()))
                .build();
    }
}
