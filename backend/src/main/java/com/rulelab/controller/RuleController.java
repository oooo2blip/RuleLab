package com.rulelab.controller;

import com.rulelab.dto.RuleDTO;
import com.rulelab.service.RuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RuleController {

    private final RuleService ruleService;

    @GetMapping
    public List<RuleDTO> getAllRules() {
        return ruleService.getAllRules();
    }

    @GetMapping("/enabled")
    public List<RuleDTO> getEnabledRules() {
        return ruleService.getEnabledRules();
    }

    @PostMapping
    public ResponseEntity<RuleDTO> createRule(@RequestBody RuleDTO ruleDTO) {
        RuleDTO created = ruleService.createRule(ruleDTO);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RuleDTO> updateRule(
            @PathVariable Long id,
            @RequestBody RuleDTO ruleDTO
    ) {
        RuleDTO updated = ruleService.updateRule(id, ruleDTO);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        ruleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reorder")
    public ResponseEntity<Void> reorderRules(@RequestBody List<Long> orderedIds) {
        ruleService.reorderRules(orderedIds);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/move-up")
    public ResponseEntity<RuleDTO> moveRuleUp(@PathVariable Long id) {
        RuleDTO updated = ruleService.moveRuleUp(id);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/move-down")
    public ResponseEntity<RuleDTO> moveRuleDown(@PathVariable Long id) {
        RuleDTO updated = ruleService.moveRuleDown(id);
        return ResponseEntity.ok(updated);
    }
}
