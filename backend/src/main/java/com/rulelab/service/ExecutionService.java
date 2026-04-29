package com.rulelab.service;

import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.RuleEngineState;
import com.rulelab.dto.VariableDTO;
import com.rulelab.engine.RuleEngine;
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

        List<Rule> enabledRules = ruleRepository.findByEnabledTrueOrderByOrderIndexAsc();
        
        new Thread(() -> {
            try {
                List<ExecutionResultDTO> results;
                if (multiRound) {
                    results = ruleEngine.executeRulesMultiRound(enabledRules, initialVariables);
                } else {
                    results = ruleEngine.executeRules(enabledRules, initialVariables);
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
