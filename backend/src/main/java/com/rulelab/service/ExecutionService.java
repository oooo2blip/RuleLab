package com.rulelab.service;

import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.RuleEngineState;
import com.rulelab.engine.RuleEngine;
import com.rulelab.entity.Rule;
import com.rulelab.repository.ExecutionRecordRepository;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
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

    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicInteger currentState = new AtomicInteger(1);
    private final AtomicInteger currentRound = new AtomicInteger(0);
    private final AtomicReference<List<ExecutionResultDTO>> executionHistory = new AtomicReference<>(new ArrayList<>());

    public RuleEngineState startExecution(int initialValue) {
        if (isRunning.get()) {
            return getCurrentState();
        }

        isRunning.set(true);
        currentState.set(initialValue);
        currentRound.set(0);
        executionHistory.set(new ArrayList<>());

        log.info("Starting execution with initial value: {}", initialValue);

        List<Rule> enabledRules = ruleRepository.findByEnabledTrueOrderByOrderIndexAsc();
        
        new Thread(() -> {
            try {
                List<ExecutionResultDTO> results = ruleEngine.executeRules(enabledRules, initialValue);
                
                for (ExecutionResultDTO result : results) {
                    currentRound.set(result.getRoundNumber());
                    currentState.set(result.getStateAfter());
                    
                    List<ExecutionResultDTO> currentHistory = new ArrayList<>(executionHistory.get());
                    currentHistory.add(result);
                    executionHistory.set(currentHistory);
                    
                    Thread.sleep(500);
                }
                
                log.info("Execution completed after {} rounds", results.size());
            } catch (InterruptedException e) {
                log.warn("Execution interrupted", e);
                Thread.currentThread().interrupt();
            } finally {
                isRunning.set(false);
            }
        }).start();

        return getCurrentState();
    }

    public RuleEngineState resetExecution() {
        isRunning.set(false);
        currentState.set(1);
        currentRound.set(0);
        executionHistory.set(new ArrayList<>());
        executionRecordRepository.deleteAll();
        log.info("Execution reset");
        return getCurrentState();
    }

    public RuleEngineState getCurrentState() {
        return RuleEngineState.builder()
                .isRunning(isRunning.get())
                .currentState(currentState.get())
                .currentRound(currentRound.get())
                .executionHistory(new ArrayList<>(executionHistory.get()))
                .build();
    }
}
