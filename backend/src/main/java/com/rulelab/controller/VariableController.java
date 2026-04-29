package com.rulelab.controller;

import com.rulelab.dto.VariableDTO;
import com.rulelab.service.VariableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/variables")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class VariableController {

    private final VariableService variableService;

    @GetMapping
    public List<VariableDTO> getAllVariables() {
        return variableService.getAllVariables();
    }

    @GetMapping("/primary")
    public VariableDTO getPrimaryVariable() {
        return variableService.getPrimaryVariable();
    }

    @PostMapping
    public ResponseEntity<VariableDTO> createVariable(@RequestBody VariableDTO variableDTO) {
        try {
            VariableDTO created = variableService.createVariable(variableDTO);
            return ResponseEntity.ok(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<VariableDTO> updateVariable(
            @PathVariable Long id,
            @RequestBody VariableDTO variableDTO
    ) {
        try {
            VariableDTO updated = variableService.updateVariable(id, variableDTO);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVariable(@PathVariable Long id) {
        try {
            variableService.deleteVariable(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/reorder")
    public ResponseEntity<Void> reorderVariables(@RequestBody List<Long> orderedIds) {
        variableService.reorderVariables(orderedIds);
        return ResponseEntity.ok().build();
    }
}
