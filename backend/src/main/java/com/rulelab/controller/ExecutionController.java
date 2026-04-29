package com.rulelab.controller;

import com.rulelab.dto.ExecutionStartRequest;
import com.rulelab.dto.RuleEngineState;
import com.rulelab.service.ExecutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/execution")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ExecutionController {

    private final ExecutionService executionService;

    @PostMapping("/start")
    public ResponseEntity<RuleEngineState> startExecution(@RequestBody ExecutionStartRequest request) {
        RuleEngineState state;
        
        if (request.getInitialVariables() != null && !request.getInitialVariables().isEmpty()) {
            boolean multiRound = request.getMultiRound() != null ? request.getMultiRound() : false;
            state = executionService.startExecution(request.getInitialVariables(), multiRound);
        } else {
            int initialValue = request.getInitialValue() != null ? request.getInitialValue() : 1;
            state = executionService.startExecution(initialValue);
        }
        
        return ResponseEntity.ok(state);
    }

    @PostMapping("/reset")
    public ResponseEntity<RuleEngineState> resetExecution() {
        RuleEngineState state = executionService.resetExecution();
        return ResponseEntity.ok(state);
    }

    @GetMapping("/state")
    public ResponseEntity<RuleEngineState> getCurrentState() {
        RuleEngineState state = executionService.getCurrentState();
        return ResponseEntity.ok(state);
    }
}
