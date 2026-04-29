package com.rulelab.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rulelab.dto.RuleDTO;
import com.rulelab.dto.RuleNodeDTO;
import com.rulelab.entity.Rule;
import com.rulelab.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RuleService {

    private final RuleRepository ruleRepository;
    private final ObjectMapper objectMapper;

    public List<RuleDTO> getAllRules() {
        List<Rule> allRules = ruleRepository.findAllByOrderByOrderIndexAsc();
        return buildTreeStructure(allRules);
    }

    private List<RuleDTO> buildTreeStructure(List<Rule> allRules) {
        Map<Long, RuleDTO> dtoMap = new LinkedHashMap<>();
        Map<Long, List<RuleDTO>> thenChildrenMap = new HashMap<>();
        Map<Long, List<RuleDTO>> elseChildrenMap = new HashMap<>();

        for (Rule rule : allRules) {
            RuleDTO dto = convertToDTO(rule);
            dtoMap.put(rule.getId(), dto);

            if (rule.getParentId() != null) {
                String branchType = rule.getBranchType() != null ? rule.getBranchType() : "then";
                if ("else".equals(branchType)) {
                    elseChildrenMap.computeIfAbsent(rule.getParentId(), k -> new ArrayList<>()).add(dto);
                } else {
                    thenChildrenMap.computeIfAbsent(rule.getParentId(), k -> new ArrayList<>()).add(dto);
                }
            }
        }

        for (RuleDTO dto : dtoMap.values()) {
            dto.setThenChildren(thenChildrenMap.getOrDefault(dto.getId(), new ArrayList<>()));
            dto.setElseChildren(elseChildrenMap.getOrDefault(dto.getId(), new ArrayList<>()));
        }

        return dtoMap.values().stream()
                .filter(dto -> dto.getParentId() == null)
                .collect(Collectors.toList());
    }

    public List<RuleDTO> getEnabledRules() {
        List<Rule> enabledRules = ruleRepository.findByEnabledTrueOrderByOrderIndexAsc();
        return buildTreeStructure(enabledRules);
    }

    @Transactional
    public RuleDTO createRule(RuleDTO ruleDTO) {
        Rule rule = convertToEntity(ruleDTO);
        
        if (rule.getParentId() == null) {
            long rootCount = ruleRepository.findAll().stream()
                    .filter(r -> r.getParentId() == null)
                    .count();
            rule.setOrderIndex((int) rootCount);
        } else {
            String branchType = rule.getBranchType() != null ? rule.getBranchType() : "then";
            long siblingCount = ruleRepository.findAll().stream()
                    .filter(r -> rule.getParentId().equals(r.getParentId()))
                    .filter(r -> branchType.equals(r.getBranchType() != null ? r.getBranchType() : "then"))
                    .count();
            rule.setOrderIndex((int) siblingCount);
        }
        
        if (rule.getConditionVariable() == null && !rule.isConditionBlock()) {
            rule.setConditionVariable("value");
        }
        if (rule.getActionTargetVariable() == null && !rule.isConditionBlock()) {
            rule.setActionTargetVariable("value");
        }
        if (rule.getNodeType() == null) {
            rule.setNodeType("rule");
        }
        
        Rule saved = ruleRepository.save(rule);
        log.info("Created rule with id: {}, nodeType: {}", saved.getId(), saved.getNodeType());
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
                    if (ruleDTO.getNodeType() != null) {
                        rule.setNodeType(ruleDTO.getNodeType());
                    }
                    if (ruleDTO.getParentId() != null) {
                        rule.setParentId(ruleDTO.getParentId());
                    }
                    if (ruleDTO.getBranchType() != null) {
                        rule.setBranchType(ruleDTO.getBranchType());
                    }
                    if (ruleDTO.getConditionLogic() != null) {
                        rule.setConditionLogic(ruleDTO.getConditionLogic());
                    }
                    if (ruleDTO.getHasElse() != null) {
                        rule.setHasElse(ruleDTO.getHasElse());
                    }
                    if (ruleDTO.getDepth() != null) {
                        rule.setDepth(ruleDTO.getDepth());
                    }
                    if (ruleDTO.getConditionProbability() != null) {
                        rule.setConditionProbability(ruleDTO.getConditionProbability());
                    }
                    if (ruleDTO.getActionMin() != null) {
                        rule.setActionMin(ruleDTO.getActionMin());
                    }
                    if (ruleDTO.getActionMax() != null) {
                        rule.setActionMax(ruleDTO.getActionMax());
                    }
                    
                    Rule updated = ruleRepository.save(rule);
                    log.info("Updated rule with id: {}", updated.getId());
                    return convertToDTO(updated);
                })
                .orElseThrow(() -> new RuntimeException("Rule not found with id: " + id));
    }

    @Transactional
    public void deleteRule(Long id) {
        deleteRuleAndChildren(id);
        log.info("Deleted rule with id: {}", id);
    }

    private void deleteRuleAndChildren(Long id) {
        Optional<Rule> ruleOpt = ruleRepository.findById(id);
        if (ruleOpt.isPresent()) {
            List<Rule> children = ruleRepository.findAll().stream()
                    .filter(r -> id.equals(r.getParentId()))
                    .collect(Collectors.toList());
            for (Rule child : children) {
                deleteRuleAndChildren(child.getId());
            }
            ruleRepository.deleteById(id);
        }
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
        return moveRule(id, rules, true);
    }

    @Transactional
    public RuleDTO moveRuleDown(Long id) {
        List<Rule> rules = ruleRepository.findAllByOrderByOrderIndexAsc();
        return moveRule(id, rules, false);
    }

    private RuleDTO moveRule(Long id, List<Rule> allRules, boolean moveUp) {
        Optional<Rule> currentOpt = allRules.stream()
                .filter(r -> r.getId().equals(id))
                .findFirst();
        
        if (!currentOpt.isPresent()) {
            return null;
        }
        
        Rule currentRule = currentOpt.get();
        Long parentId = currentRule.getParentId();
        String branchType = currentRule.getBranchType() != null ? currentRule.getBranchType() : "then";
        
        List<Rule> siblings = allRules.stream()
                .filter(r -> Objects.equals(parentId, r.getParentId()))
                .filter(r -> branchType.equals(r.getBranchType() != null ? r.getBranchType() : "then"))
                .sorted(Comparator.comparing(Rule::getOrderIndex))
                .collect(Collectors.toList());
        
        int currentIndex = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(id)) {
                currentIndex = i;
                break;
            }
        }
        
        if (moveUp && currentIndex <= 0) {
            return convertToDTO(currentRule);
        }
        if (!moveUp && currentIndex >= siblings.size() - 1) {
            return convertToDTO(currentRule);
        }
        
        int targetIndex = moveUp ? currentIndex - 1 : currentIndex + 1;
        Rule targetRule = siblings.get(targetIndex);
        
        int tempOrder = targetRule.getOrderIndex();
        targetRule.setOrderIndex(currentRule.getOrderIndex());
        currentRule.setOrderIndex(tempOrder);
        
        ruleRepository.save(currentRule);
        ruleRepository.save(targetRule);
        
        log.info("Moved rule {} {} from position {} to {}", 
                id, moveUp ? "up" : "down", currentIndex, targetIndex);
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
        
        dto.setNodeType(rule.getNodeType());
        dto.setParentId(rule.getParentId());
        dto.setBranchType(rule.getBranchType());
        dto.setConditionLogic(rule.getConditionLogic());
        dto.setHasElse(rule.getHasElse());
        dto.setDepth(rule.getDepth());
        dto.setConditionProbability(rule.getConditionProbability());
        dto.setActionMin(rule.getActionMin());
        dto.setActionMax(rule.getActionMax());
        
        if (rule.getConditionGroupJson() != null && !rule.getConditionGroupJson().isEmpty()) {
            try {
                List<Map<String, Object>> conditions = objectMapper.readValue(
                        rule.getConditionGroupJson(),
                        new TypeReference<List<Map<String, Object>>>() {}
                );
                RuleNodeDTO.ConditionGroupDTO conditionGroup = RuleNodeDTO.ConditionGroupDTO.builder()
                        .logic(rule.getConditionLogic() != null ? rule.getConditionLogic() : "AND")
                        .build();
                
                List<RuleNodeDTO.ConditionDTO> conditionDTOs = new ArrayList<>();
                for (Map<String, Object> cond : conditions) {
                    RuleNodeDTO.ConditionDTO condDTO = RuleNodeDTO.ConditionDTO.builder()
                            .conditionType((String) cond.get("conditionType"))
                            .conditionVariable((String) cond.get("conditionVariable"))
                            .build();
                    if (cond.containsKey("conditionValue") && cond.get("conditionValue") != null) {
                        condDTO.setConditionValue(((Number) cond.get("conditionValue")).intValue());
                    }
                    if (cond.containsKey("conditionProbability") && cond.get("conditionProbability") != null) {
                        condDTO.setConditionProbability(((Number) cond.get("conditionProbability")).doubleValue());
                    }
                    conditionDTOs.add(condDTO);
                }
                conditionGroup.setConditions(conditionDTOs);
                dto.setConditionGroup(conditionGroup);
            } catch (Exception e) {
                log.warn("Failed to parse conditionGroupJson for rule {}", rule.getId(), e);
            }
        }
        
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
        
        rule.setNodeType(dto.getNodeType());
        rule.setParentId(dto.getParentId());
        rule.setBranchType(dto.getBranchType());
        rule.setConditionLogic(dto.getConditionLogic());
        rule.setHasElse(dto.getHasElse());
        rule.setDepth(dto.getDepth());
        rule.setConditionProbability(dto.getConditionProbability());
        rule.setActionMin(dto.getActionMin());
        rule.setActionMax(dto.getActionMax());
        
        if (dto.getConditionGroup() != null && dto.getConditionGroup().getConditions() != null) {
            try {
                List<Map<String, Object>> conditions = new ArrayList<>();
                for (RuleNodeDTO.ConditionDTO cond : dto.getConditionGroup().getConditions()) {
                    Map<String, Object> condMap = new HashMap<>();
                    condMap.put("conditionType", cond.getConditionType());
                    condMap.put("conditionVariable", cond.getConditionVariable());
                    if (cond.getConditionValue() != null) {
                        condMap.put("conditionValue", cond.getConditionValue());
                    }
                    if (cond.getConditionProbability() != null) {
                        condMap.put("conditionProbability", cond.getConditionProbability());
                    }
                    conditions.add(condMap);
                }
                rule.setConditionGroupJson(objectMapper.writeValueAsString(conditions));
            } catch (Exception e) {
                log.warn("Failed to serialize conditions for rule", e);
            }
        } else if (dto.getConditions() != null) {
            try {
                rule.setConditionGroupJson(objectMapper.writeValueAsString(dto.getConditions()));
            } catch (Exception e) {
                log.warn("Failed to serialize conditions for rule", e);
            }
        }
        
        return rule;
    }
}
