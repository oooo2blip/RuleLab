package com.rulelab.engine;

import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.VariableChangeDTO;
import com.rulelab.entity.Rule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class RuleEngine {

    private static final int MAX_ROUNDS = 50;

    public List<ExecutionResultDTO> executeRules(List<Rule> rules, Map<String, Integer> initialVariables) {
        List<ExecutionResultDTO> results = new ArrayList<>();
        Map<String, Integer> currentVariables = new LinkedHashMap<>(initialVariables);
        int stepNumber = 0;

        log.info("Starting rule engine with initial variables: {}", initialVariables);

        for (Rule rule : rules) {
            if (rule.getEnabled() != null && !rule.getEnabled()) {
                log.debug("Rule {} is disabled, skipping", rule.getId());
                continue;
            }

            stepNumber++;
            Map<String, Integer> variablesBefore = new LinkedHashMap<>(currentVariables);
            String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
            String actionTargetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
            
            Integer conditionValue = currentVariables.getOrDefault(conditionVar, 0);
            boolean triggered = evaluateCondition(rule, conditionValue);

            List<VariableChangeDTO> changes = new ArrayList<>();

            if (triggered) {
                Integer originalValue = currentVariables.getOrDefault(actionTargetVar, 0);
                Integer newValue = executeAction(rule, currentVariables);
                
                if (!originalValue.equals(newValue)) {
                    currentVariables.put(actionTargetVar, newValue);
                    
                    VariableChangeDTO change = new VariableChangeDTO();
                    change.setVariableName(actionTargetVar);
                    change.setValueBefore(originalValue);
                    change.setValueAfter(newValue);
                    changes.add(change);
                    
                    log.debug("Rule {} triggered: {} changed from {} to {}", 
                            rule.getId(), actionTargetVar, originalValue, newValue);
                }
            }

            Map<String, Integer> variablesAfter = new LinkedHashMap<>(currentVariables);

            ExecutionResultDTO result = ExecutionResultDTO.builder()
                    .roundNumber(stepNumber)
                    .triggeredRuleId(rule.getId())
                    .triggeredRuleName("规则 #" + rule.getOrderIndex())
                    .conditionVariable(conditionVar)
                    .actionTargetVariable(actionTargetVar)
                    .variablesBefore(variablesBefore)
                    .variablesAfter(variablesAfter)
                    .variableChanges(changes)
                    .ruleTriggered(triggered)
                    .completed(false)
                    .build();

            results.add(result);
            log.info("Step {}: Rule {} - triggered={}, changes={}", 
                    stepNumber, rule.getId(), triggered, changes);
        }

        if (!results.isEmpty()) {
            results.get(results.size() - 1).setCompleted(true);
        }

        log.info("Rule engine completed after {} steps", results.size());
        return results;
    }

    public List<ExecutionResultDTO> executeRulesMultiRound(List<Rule> rules, Map<String, Integer> initialVariables) {
        List<ExecutionResultDTO> results = new ArrayList<>();
        Map<String, Integer> currentVariables = new LinkedHashMap<>(initialVariables);
        int round = 0;

        log.info("Starting multi-round rule engine with initial variables: {}", initialVariables);

        while (round < MAX_ROUNDS) {
            round++;
            Map<String, Integer> stateBeforeRound = new LinkedHashMap<>(currentVariables);
            boolean hasChanges = false;

            for (Rule rule : rules) {
                if (rule.getEnabled() != null && !rule.getEnabled()) {
                    continue;
                }

                String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
                String actionTargetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";

                Integer conditionValue = currentVariables.getOrDefault(conditionVar, 0);
                boolean triggered = evaluateCondition(rule, conditionValue);

                if (triggered) {
                    Integer originalValue = currentVariables.getOrDefault(actionTargetVar, 0);
                    Integer newValue = executeAction(rule, currentVariables);
                    
                    if (!originalValue.equals(newValue)) {
                        currentVariables.put(actionTargetVar, newValue);
                        hasChanges = true;
                        log.debug("Round {}: Rule {} triggered: {} changed from {} to {}", 
                                round, rule.getId(), actionTargetVar, originalValue, newValue);
                    }
                }
            }

            List<VariableChangeDTO> changes = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : stateBeforeRound.entrySet()) {
                String varName = entry.getKey();
                Integer before = entry.getValue();
                Integer after = currentVariables.get(varName);
                if (!before.equals(after)) {
                    VariableChangeDTO change = new VariableChangeDTO();
                    change.setVariableName(varName);
                    change.setValueBefore(before);
                    change.setValueAfter(after);
                    changes.add(change);
                }
            }

            ExecutionResultDTO result = ExecutionResultDTO.builder()
                    .roundNumber(round)
                    .variablesBefore(stateBeforeRound)
                    .variablesAfter(new LinkedHashMap<>(currentVariables))
                    .variableChanges(changes)
                    .ruleTriggered(hasChanges)
                    .completed(false)
                    .build();

            results.add(result);
            log.info("Round {}: hasChanges={}", round, hasChanges);

            if (!hasChanges) {
                log.info("No changes in round {}, stopping execution");
                break;
            }
        }

        if (!results.isEmpty()) {
            results.get(results.size() - 1).setCompleted(true);
        }

        log.info("Multi-round execution completed after {} rounds", results.size());
        return results;
    }

    public boolean evaluateCondition(Rule rule, int currentValue) {
        String conditionType = rule.getConditionType();
        Integer conditionValue = rule.getConditionValue();

        return switch (conditionType) {
            case "always" -> true;
            case "greater_than" -> conditionValue != null && currentValue > conditionValue;
            case "less_than" -> conditionValue != null && currentValue < conditionValue;
            case "equals" -> conditionValue != null && currentValue == conditionValue;
            case "greater_than_or_equal" -> conditionValue != null && currentValue >= conditionValue;
            case "less_than_or_equal" -> conditionValue != null && currentValue <= conditionValue;
            case "even" -> currentValue % 2 == 0;
            case "odd" -> currentValue % 2 != 0;
            default -> {
                log.warn("Unknown condition type: {}", conditionType);
                yield false;
            }
        };
    }

    public int executeAction(Rule rule, Map<String, Integer> variables) {
        String actionType = rule.getActionType();
        Integer actionValue = rule.getActionValue();
        String targetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
        String sourceVar = rule.getActionSourceVariable();

        int currentValue = variables.getOrDefault(targetVar, 0);

        return switch (actionType) {
            case "add" -> currentValue + (actionValue != null ? actionValue : 0);
            case "subtract" -> currentValue - (actionValue != null ? actionValue : 0);
            case "multiply" -> currentValue * (actionValue != null ? actionValue : 0);
            case "divide" -> {
                if (actionValue == null || actionValue == 0) {
                    log.warn("Division by zero or null value, returning current value");
                    yield currentValue;
                }
                yield currentValue / actionValue;
            }
            case "set" -> actionValue != null ? actionValue : 0;
            case "copy" -> {
                if (sourceVar == null) {
                    log.warn("Source variable not specified for copy action");
                    yield currentValue;
                }
                yield variables.getOrDefault(sourceVar, 0);
            }
            default -> {
                log.warn("Unknown action type: {}", actionType);
                yield currentValue;
            }
        };
    }
}
