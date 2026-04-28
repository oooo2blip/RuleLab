package com.rulelab.controller;

import com.rulelab.dto.ExecutionStartRequest;
import com.rulelab.dto.RuleEngineState;
import com.rulelab.service.ExecutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/execution")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ExecutionController {

    private final ExecutionService executionService;

    @PostMapping("/start")
    public ResponseEntity<RuleEngineState> startExecution(@RequestBody ExecutionStartRequest request) {
        int initialValue = request.getInitialValue() != null ? request.getInitialValue() : 1;
        RuleEngineState state = executionService.startExecution(initialValue);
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
