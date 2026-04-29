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
        if (rule.getConditionVariable() == null) {
            rule.setConditionVariable("value");
        }
        if (rule.getActionTargetVariable() == null) {
            rule.setActionTargetVariable("value");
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
                    if (ruleDTO.getConditionVariable() != null) {
                        rule.setConditionVariable(ruleDTO.getConditionVariable());
                    }
                    if (ruleDTO.getActionType() != null) {
                        rule.setActionType(ruleDTO.getActionType());
                    }
                    if (ruleDTO.getActionValue() != null) {
                        rule.setActionValue(ruleDTO.getActionValue());
                    }
                    if (ruleDTO.getActionTargetVariable() != null) {
                        rule.setActionTargetVariable(ruleDTO.getActionTargetVariable());
                    }
                    if (ruleDTO.getActionSourceVariable() != null) {
                        rule.setActionSourceVariable(ruleDTO.getActionSourceVariable());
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

    @Transactional
    public void reorderRules(List<Long> orderedIds) {
        List<Rule> rules = ruleRepository.findAllByOrderByOrderIndexAsc();
        
        for (int i = 0; i < orderedIds.size(); i++) {
            Long id = orderedIds.get(i);
            for (Rule rule : rules) {
                if (rule.getId().equals(id)) {
                    rule.setOrderIndex(i);
                    ruleRepository.save(rule);
                    break;
                }
            }
        }
        log.info("Reordered rules");
    }

    @Transactional
    public RuleDTO moveRuleUp(Long id) {
        List<Rule> rules = ruleRepository.findAllByOrderByOrderIndexAsc();
        int currentIndex = -1;
        Rule currentRule = null;
        
        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).getId().equals(id)) {
                currentIndex = i;
                currentRule = rules.get(i);
                break;
            }
        }
        
        if (currentIndex <= 0 || currentRule == null) {
            return convertToDTO(currentRule);
        }
        
        Rule prevRule = rules.get(currentIndex - 1);
        int tempOrder = prevRule.getOrderIndex();
        prevRule.setOrderIndex(currentRule.getOrderIndex());
        currentRule.setOrderIndex(tempOrder);
        
        ruleRepository.save(prevRule);
        ruleRepository.save(currentRule);
        
        log.info("Moved rule {} up from position {} to {}", id, currentIndex, currentIndex - 1);
        return convertToDTO(currentRule);
    }

    @Transactional
    public RuleDTO moveRuleDown(Long id) {
        List<Rule> rules = ruleRepository.findAllByOrderByOrderIndexAsc();
        int currentIndex = -1;
        Rule currentRule = null;
        
        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).getId().equals(id)) {
                currentIndex = i;
                currentRule = rules.get(i);
                break;
            }
        }
        
        if (currentIndex < 0 || currentIndex >= rules.size() - 1 || currentRule == null) {
            return convertToDTO(currentRule);
        }
        
        Rule nextRule = rules.get(currentIndex + 1);
        int tempOrder = nextRule.getOrderIndex();
        nextRule.setOrderIndex(currentRule.getOrderIndex());
        currentRule.setOrderIndex(tempOrder);
        
        ruleRepository.save(nextRule);
        ruleRepository.save(currentRule);
        
        log.info("Moved rule {} down from position {} to {}", id, currentIndex, currentIndex + 1);
        return convertToDTO(currentRule);
    }

    private RuleDTO convertToDTO(Rule rule) {
        RuleDTO dto = new RuleDTO();
        dto.setId(rule.getId());
        dto.setConditionType(rule.getConditionType());
        dto.setConditionValue(rule.getConditionValue());
        dto.setConditionVariable(rule.getConditionVariable());
        dto.setActionType(rule.getActionType());
        dto.setActionValue(rule.getActionValue());
        dto.setActionTargetVariable(rule.getActionTargetVariable());
        dto.setActionSourceVariable(rule.getActionSourceVariable());
        dto.setOrderIndex(rule.getOrderIndex());
        dto.setEnabled(rule.getEnabled());
        return dto;
    }

    private Rule convertToEntity(RuleDTO dto) {
        Rule rule = new Rule();
        rule.setId(dto.getId());
        rule.setConditionType(dto.getConditionType());
        rule.setConditionValue(dto.getConditionValue());
        rule.setConditionVariable(dto.getConditionVariable());
        rule.setActionType(dto.getActionType());
        rule.setActionValue(dto.getActionValue());
        rule.setActionTargetVariable(dto.getActionTargetVariable());
        rule.setActionSourceVariable(dto.getActionSourceVariable());
        rule.setOrderIndex(dto.getOrderIndex());
        rule.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : true);
        return rule;
    }
}
