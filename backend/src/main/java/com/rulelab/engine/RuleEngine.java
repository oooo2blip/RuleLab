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
    private final Random random = new Random();

    public List<ExecutionResultDTO> executeRules(List<Rule> rules, Map<String, Integer> initialVariables) {
        List<ExecutionResultDTO> results = new ArrayList<>();
        Map<String, Integer> currentVariables = new LinkedHashMap<>(initialVariables);
        int stepNumber = 0;

        log.info("Starting rule engine with initial variables: {}", initialVariables);

        for (Rule rule : rules) {
            stepNumber++;
            Map<String, Integer> variablesBefore = new LinkedHashMap<>(currentVariables);
            
            String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
            String actionTargetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
            
            Integer conditionValue = currentVariables.getOrDefault(conditionVar, 0);
            Integer targetValueBefore = currentVariables.getOrDefault(actionTargetVar, 0);
            
            boolean isEnabled = rule.getEnabled() != null ? rule.getEnabled() : true;
            boolean triggered = false;
            Integer targetValueAfter = targetValueBefore;

            List<VariableChangeDTO> changes = new ArrayList<>();

            if (isEnabled) {
                if (rule.isRandomCondition()) {
                    triggered = evaluateRandomCondition(rule);
                } else {
                    triggered = evaluateCondition(rule, conditionValue);
                }

                if (triggered) {
                    targetValueAfter = executeAction(rule, currentVariables);
                    
                    if (!targetValueBefore.equals(targetValueAfter)) {
                        currentVariables.put(actionTargetVar, targetValueAfter);
                        
                        VariableChangeDTO change = new VariableChangeDTO();
                        change.setVariableName(actionTargetVar);
                        change.setValueBefore(targetValueBefore);
                        change.setValueAfter(targetValueAfter);
                        changes.add(change);
                        
                        log.debug("Rule {} triggered: {} changed from {} to {}", 
                                rule.getId(), actionTargetVar, targetValueBefore, targetValueAfter);
                    }
                }
            }

            String conditionExpr = buildConditionExpression(rule, conditionValue);
            String actionExpr = buildActionExpression(rule);

            Map<String, Integer> variablesAfter = new LinkedHashMap<>(currentVariables);

            ExecutionResultDTO result = ExecutionResultDTO.builder()
                    .roundNumber(stepNumber)
                    .triggeredRuleId(rule.getId())
                    .triggeredRuleName("规则 #" + rule.getOrderIndex())
                    .ruleOrderIndex(rule.getOrderIndex())
                    .ruleEnabled(isEnabled)
                    .conditionType(rule.getConditionType())
                    .conditionVariable(conditionVar)
                    .conditionValue(rule.getConditionValue())
                    .conditionVariableValue(conditionValue)
                    .conditionExpression(conditionExpr)
                    .conditionResult(isEnabled ? triggered : null)
                    .actionType(rule.getActionType())
                    .actionTargetVariable(actionTargetVar)
                    .actionSourceVariable(rule.getActionSourceVariable())
                    .actionValue(rule.getActionValue())
                    .actionExpression(actionExpr)
                    .actionTargetValueBefore(targetValueBefore)
                    .actionTargetValueAfter(targetValueAfter)
                    .variablesBefore(variablesBefore)
                    .variablesAfter(variablesAfter)
                    .variableChanges(changes)
                    .ruleTriggered(triggered && isEnabled)
                    .completed(false)
                    .build();

            results.add(result);
            log.info("Step {}: Rule {} - enabled={}, triggered={}, condition={}, changes={}", 
                    stepNumber, rule.getId(), isEnabled, triggered, conditionExpr, changes);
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
                String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
                String actionTargetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";

                boolean isEnabled = rule.getEnabled() != null ? rule.getEnabled() : true;
                if (!isEnabled) {
                    continue;
                }

                Integer conditionValue = currentVariables.getOrDefault(conditionVar, 0);
                boolean triggered;
                
                if (rule.isRandomCondition()) {
                    triggered = evaluateRandomCondition(rule);
                } else {
                    triggered = evaluateCondition(rule, conditionValue);
                }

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

    public boolean evaluateRandomCondition(Rule rule) {
        Double probability = rule.getConditionProbability();
        double p = probability != null ? probability : 0.5;
        double randomValue = random.nextDouble();
        boolean result = randomValue < p;
        log.debug("Random condition: random({}) < {} = {}", randomValue, p, result);
        return result;
    }

    public int executeAction(Rule rule, Map<String, Integer> variables) {
        String actionType = rule.getActionType();
        Integer actionValue = rule.getActionValue();
        String targetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
        String sourceVar = rule.getActionSourceVariable();
        Integer actionMin = rule.getActionMin();
        Integer actionMax = rule.getActionMax();

        int currentValue = variables.getOrDefault(targetVar, 0);

        if ("random_set".equals(actionType)) {
            int min = actionMin != null ? actionMin : 0;
            int max = actionMax != null ? actionMax : 100;
            if (min > max) {
                int temp = min;
                min = max;
                max = temp;
            }
            int randomResult = random.nextInt(max - min + 1) + min;
            log.debug("Random action: random({}~{}) = {}", min, max, randomResult);
            return randomResult;
        }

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

    private String buildConditionExpression(Rule rule, Integer currentValue) {
        String conditionType = rule.getConditionType();
        Integer conditionValue = rule.getConditionValue();
        String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
        Double probability = rule.getConditionProbability();

        if ("random_less_than".equals(conditionType)) {
            double p = probability != null ? probability : 0.5;
            return String.format("IF random < %.2f (概率触发)", p);
        }

        return switch (conditionType) {
            case "always" -> String.format("IF %s (总是执行)", conditionVar);
            case "greater_than" -> String.format("IF %s > %d (当前=%d)", conditionVar, 
                    conditionValue != null ? conditionValue : 0, currentValue);
            case "less_than" -> String.format("IF %s < %d (当前=%d)", conditionVar, 
                    conditionValue != null ? conditionValue : 0, currentValue);
            case "equals" -> String.format("IF %s == %d (当前=%d)", conditionVar, 
                    conditionValue != null ? conditionValue : 0, currentValue);
            case "greater_than_or_equal" -> String.format("IF %s >= %d (当前=%d)", conditionVar, 
                    conditionValue != null ? conditionValue : 0, currentValue);
            case "less_than_or_equal" -> String.format("IF %s <= %d (当前=%d)", conditionVar, 
                    conditionValue != null ? conditionValue : 0, currentValue);
            case "even" -> String.format("IF %s %% 2 == 0 (当前=%d, 是偶数=%b)", conditionVar, 
                    currentValue, currentValue % 2 == 0);
            case "odd" -> String.format("IF %s %% 2 == 1 (当前=%d, 是奇数=%b)", conditionVar, 
                    currentValue, currentValue % 2 != 0);
            default -> String.format("IF %s (未知条件)", conditionVar);
        };
    }

    private String buildActionExpression(Rule rule) {
        String actionType = rule.getActionType();
        Integer actionValue = rule.getActionValue();
        String targetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
        String sourceVar = rule.getActionSourceVariable();
        Integer actionMin = rule.getActionMin();
        Integer actionMax = rule.getActionMax();

        if ("random_set".equals(actionType)) {
            int min = actionMin != null ? actionMin : 0;
            int max = actionMax != null ? actionMax : 100;
            return String.format("THEN %s = random(%d~%d)", targetVar, min, max);
        }

        return switch (actionType) {
            case "add" -> String.format("THEN %s + %d", targetVar, actionValue != null ? actionValue : 0);
            case "subtract" -> String.format("THEN %s - %d", targetVar, actionValue != null ? actionValue : 0);
            case "multiply" -> String.format("THEN %s * %d", targetVar, actionValue != null ? actionValue : 0);
            case "divide" -> String.format("THEN %s / %d", targetVar, actionValue != null ? actionValue : 0);
            case "set" -> String.format("THEN %s = %d", targetVar, actionValue != null ? actionValue : 0);
            case "copy" -> String.format("THEN %s = %s", targetVar, sourceVar != null ? sourceVar : "?");
            default -> String.format("THEN %s (未知行为)", targetVar);
        };
    }

    public Random getRandom() {
        return random;
    }
}
