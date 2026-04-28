package com.rulelab.service;

import com.rulelab.dto.RuleDTO;
import com.rulelab.entity.Rule;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RuleService {

    private final RuleRepository ruleRepository;

    public List<RuleDTO> getAllRules() {
        return ruleRepository.findAllByOrderByOrderIndexAsc().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<RuleDTO> getEnabledRules() {
        return ruleRepository.findByEnabledTrueOrderByOrderIndexAsc().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public RuleDTO createRule(RuleDTO ruleDTO) {
        Rule rule = convertToEntity(ruleDTO);
        if (rule.getOrderIndex() == null) {
            long count = ruleRepository.count();
            rule.setOrderIndex((int) count);
        }
        Rule saved = ruleRepository.save(rule);
        log.info("Created rule with id: {}", saved.getId());
        return convertToDTO(saved);
    }

    @Transactional
    public RuleDTO updateRule(Long id, RuleDTO ruleDTO) {
        return ruleRepository.findById(id)
                .map(rule -> {
                    if (ruleDTO.getConditionType() != null) {
                        rule.setConditionType(ruleDTO.getConditionType());
                    }
                    if (ruleDTO.getConditionValue() != null) {
                        rule.setConditionValue(ruleDTO.getConditionValue());
                    }
                    if (ruleDTO.getActionType() != null) {
                        rule.setActionType(ruleDTO.getActionType());
                    }
                    if (ruleDTO.getActionValue() != null) {
                        rule.setActionValue(ruleDTO.getActionValue());
                    }
                    if (ruleDTO.getOrderIndex() != null) {
                        rule.setOrderIndex(ruleDTO.getOrderIndex());
                    }
                    if (ruleDTO.getEnabled() != null) {
                        rule.setEnabled(ruleDTO.getEnabled());
                    }
                    Rule updated = ruleRepository.save(rule);
                    log.info("Updated rule with id: {}", updated.getId());
                    return convertToDTO(updated);
                })
                .orElseThrow(() -> new RuntimeException("Rule not found with id: " + id));
    }

    @Transactional
    public void deleteRule(Long id) {
        ruleRepository.deleteById(id);
        log.info("Deleted rule with id: {}", id);
    }

    private RuleDTO convertToDTO(Rule rule) {
        RuleDTO dto = new RuleDTO();
        dto.setId(rule.getId());
        dto.setConditionType(rule.getConditionType());
        dto.setConditionValue(rule.getConditionValue());
        dto.setActionType(rule.getActionType());
        dto.setActionValue(rule.getActionValue());
        dto.setOrderIndex(rule.getOrderIndex());
        dto.setEnabled(rule.getEnabled());
        return dto;
    }

    private Rule convertToEntity(RuleDTO dto) {
        Rule rule = new Rule();
        rule.setId(dto.getId());
        rule.setConditionType(dto.getConditionType());
        rule.setConditionValue(dto.getConditionValue());
        rule.setActionType(dto.getActionType());
        rule.setActionValue(dto.getActionValue());
        rule.setOrderIndex(dto.getOrderIndex());
        rule.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : true);
        return rule;
    }
}
