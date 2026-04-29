package com.rulelab.controller;

import com.rulelab.dto.BatchSimulationDTO;
import com.rulelab.dto.BatchSimulationRequest;
import com.rulelab.service.BatchSimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/simulate")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SimulateController {

    private final BatchSimulationService batchSimulationService;

    @PostMapping("/batch")
    public ResponseEntity<BatchSimulationDTO> runBatchSimulation(
            @RequestBody BatchSimulationRequest request) {
        
        BatchSimulationDTO result = batchSimulationService.runBatchSimulation(request);
        return ResponseEntity.ok(result);
    }
}
