package com.rulelab.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.dto.RuleNodeDTO;
import com.rulelab.dto.TreeExecutionResultDTO;
import com.rulelab.dto.VariableChangeDTO;
import com.rulelab.entity.Rule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class TreeRuleEngine {

    private static final int MAX_ROUNDS = 50;
    private final Random random = new Random();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<TreeExecutionResultDTO> executeTreeRules(List<Rule> rules, Map<String, Integer> initialVariables) {
        List<TreeExecutionResultDTO> allResults = new ArrayList<>();
        Map<String, Integer> currentVariables = new LinkedHashMap<>(initialVariables);
        
        List<Rule> rootRules = buildTreeStructure(rules);
        
        log.info("Starting tree rule engine with initial variables: {}", initialVariables);
        
        int stepNumber = 0;
        for (Rule rule : rootRules) {
            stepNumber++;
            Map<String, Integer> variablesBefore = new LinkedHashMap<>(currentVariables);
            
            TreeExecutionResultDTO result = executeNode(rule, currentVariables, stepNumber, 0);
            allResults.add(result);
            
            log.info("Step {}: Node {} - type={}, conditionSatisfied={}", 
                    stepNumber, rule.getId(), rule.getNodeType(), result.getConditionSatisfied());
        }
        
        return allResults;
    }

    public List<TreeExecutionResultDTO> executeTreeRulesMultiRound(List<Rule> rules, Map<String, Integer> initialVariables) {
        List<TreeExecutionResultDTO> allRoundResults = new ArrayList<>();
        Map<String, Integer> currentVariables = new LinkedHashMap<>(initialVariables);
        List<Rule> rootRules = buildTreeStructure(rules);
        
        int round = 0;
        log.info("Starting multi-round tree rule engine with initial variables: {}", initialVariables);
        
        while (round < MAX_ROUNDS) {
            round++;
            Map<String, Integer> stateBeforeRound = new LinkedHashMap<>(currentVariables);
            boolean hasChanges = false;
            
            for (Rule rule : rootRules) {
                TreeExecutionResultDTO result = executeNode(rule, currentVariables, round, 0);
                allRoundResults.add(result);
                
                if (result.getVariableChanges() != null && !result.getVariableChanges().isEmpty()) {
                    hasChanges = true;
                }
            }
            
            log.info("Round {}: hasChanges={}", round, hasChanges);
            
            if (!hasChanges) {
                log.info("No changes in round {}, stopping execution");
                break;
            }
        }
        
        return allRoundResults;
    }

    private TreeExecutionResultDTO executeNode(Rule rule, Map<String, Integer> currentVariables, int roundNumber, int depth) {
        boolean isEnabled = rule.getEnabled() != null ? rule.getEnabled() : true;
        
        TreeExecutionResultDTO.TreeExecutionResultDTOBuilder resultBuilder = TreeExecutionResultDTO.builder()
                .nodeId(rule.getId())
                .nodeType(rule.getNodeType())
                .roundNumber(roundNumber)
                .depth(depth)
                .nodeEnabled(isEnabled)
                .variablesBefore(new LinkedHashMap<>(currentVariables));
        
        if (!isEnabled) {
            return resultBuilder
                    .conditionSatisfied(false)
                    .variablesAfter(new LinkedHashMap<>(currentVariables))
                    .variableChanges(new ArrayList<>())
                    .build();
        }
        
        if (rule.isConditionBlock()) {
            return executeConditionBlock(rule, currentVariables, roundNumber, depth, resultBuilder);
        } else {
            return executeSimpleRule(rule, currentVariables, roundNumber, depth, resultBuilder);
        }
    }

    private TreeExecutionResultDTO executeConditionBlock(
            Rule rule, 
            Map<String, Integer> currentVariables, 
            int roundNumber, 
            int depth,
            TreeExecutionResultDTO.TreeExecutionResultDTOBuilder resultBuilder) {
        
        List<TreeExecutionResultDTO.ConditionResultDTO> conditionResults = evaluateConditionGroup(rule, currentVariables);
        boolean conditionSatisfied = isConditionGroupSatisfied(rule, conditionResults);
        
        resultBuilder.conditionResults(conditionResults)
                .conditionSatisfied(conditionSatisfied);
        
        List<TreeExecutionResultDTO> thenBranchResults = new ArrayList<>();
        List<TreeExecutionResultDTO> elseBranchResults = new ArrayList<>();
        List<VariableChangeDTO> allChanges = new ArrayList<>();
        
        if (conditionSatisfied) {
            resultBuilder.branchTaken("THEN");
            int childStep = 0;
            for (Rule child : rule.getThenChildren()) {
                childStep++;
                TreeExecutionResultDTO childResult = executeNode(child, currentVariables, roundNumber, depth + 1);
                thenBranchResults.add(childResult);
                if (childResult.getVariableChanges() != null) {
                    allChanges.addAll(childResult.getVariableChanges());
                }
            }
        } else if (rule.getHasElse() != null && rule.getHasElse()) {
            resultBuilder.branchTaken("ELSE");
            int childStep = 0;
            for (Rule child : rule.getElseChildren()) {
                childStep++;
                TreeExecutionResultDTO childResult = executeNode(child, currentVariables, roundNumber, depth + 1);
                elseBranchResults.add(childResult);
                if (childResult.getVariableChanges() != null) {
                    allChanges.addAll(childResult.getVariableChanges());
                }
            }
        }
        
        return resultBuilder
                .thenBranchResults(thenBranchResults)
                .elseBranchResults(elseBranchResults)
                .variablesAfter(new LinkedHashMap<>(currentVariables))
                .variableChanges(allChanges)
                .build();
    }

    private TreeExecutionResultDTO executeSimpleRule(
            Rule rule, 
            Map<String, Integer> currentVariables, 
            int roundNumber, 
            int depth,
            TreeExecutionResultDTO.TreeExecutionResultDTOBuilder resultBuilder) {
        
        String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
        String actionTargetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
        
        List<TreeExecutionResultDTO.ConditionResultDTO> conditionResults = new ArrayList<>();
        boolean conditionSatisfied;
        
        if (rule.isRandomCondition()) {
            conditionSatisfied = evaluateRandomCondition(rule, conditionResults);
        } else if (rule.getConditionGroup() != null || rule.getConditionGroupJson() != null) {
            conditionResults = evaluateConditionGroup(rule, currentVariables);
            conditionSatisfied = isConditionGroupSatisfied(rule, conditionResults);
        } else {
            Integer conditionValue = currentVariables.getOrDefault(conditionVar, 0);
            conditionSatisfied = evaluateSingleCondition(rule, conditionValue, conditionResults, currentVariables);
        }
        
        resultBuilder.conditionResults(conditionResults)
                .conditionSatisfied(conditionSatisfied);
        
        List<TreeExecutionResultDTO.ActionResultDTO> actionResults = new ArrayList<>();
        List<VariableChangeDTO> changes = new ArrayList<>();
        
        if (conditionSatisfied) {
            Integer originalValue = currentVariables.getOrDefault(actionTargetVar, 0);
            Integer newValue = executeAction(rule, currentVariables, actionResults);
            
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
        
        return resultBuilder
                .actionResults(actionResults)
                .actionsExecuted(conditionSatisfied && !changes.isEmpty())
                .variablesAfter(new LinkedHashMap<>(currentVariables))
                .variableChanges(changes)
                .build();
    }

    private List<TreeExecutionResultDTO.ConditionResultDTO> evaluateConditionGroup(
            Rule rule, Map<String, Integer> currentVariables) {
        
        List<TreeExecutionResultDTO.ConditionResultDTO> results = new ArrayList<>();
        
        RuleNodeDTO.ConditionGroupDTO conditionGroup = rule.getConditionGroup();
        if (conditionGroup == null && rule.getConditionGroupJson() != null) {
            try {
                conditionGroup = objectMapper.readValue(
                        rule.getConditionGroupJson(), 
                        new TypeReference<RuleNodeDTO.ConditionGroupDTO>() {});
            } catch (JsonProcessingException e) {
                log.warn("Failed to parse conditionGroupJson: {}", e.getMessage());
            }
        }
        
        if (conditionGroup != null) {
            if (conditionGroup.getConditions() != null) {
                for (RuleNodeDTO.ConditionDTO cond : conditionGroup.getConditions()) {
                    TreeExecutionResultDTO.ConditionResultDTO result = evaluateCondition(cond, currentVariables);
                    results.add(result);
                }
            }
            
            if (conditionGroup.getGroups() != null) {
                for (RuleNodeDTO.ConditionGroupDTO subgroup : conditionGroup.getGroups()) {
                    Rule tempRule = new Rule();
                    tempRule.setConditionLogic(subgroup.getLogic());
                    tempRule.setConditionGroup(subgroup);
                    results.addAll(evaluateConditionGroup(tempRule, currentVariables));
                }
            }
        }
        
        return results;
    }

    private boolean isConditionGroupSatisfied(
            Rule rule, 
            List<TreeExecutionResultDTO.ConditionResultDTO> conditionResults) {
        
        if (conditionResults.isEmpty()) {
            return true;
        }
        
        String logic = rule.getConditionLogic() != null ? rule.getConditionLogic() : "AND";
        
        if ("AND".equals(logic)) {
            return conditionResults.stream().allMatch(r -> Boolean.TRUE.equals(r.getResult()));
        } else {
            return conditionResults.stream().anyMatch(r -> Boolean.TRUE.equals(r.getResult()));
        }
    }

    private TreeExecutionResultDTO.ConditionResultDTO evaluateCondition(
            RuleNodeDTO.ConditionDTO condition, 
            Map<String, Integer> currentVariables) {
        
        String conditionType = condition.getConditionType();
        String conditionVar = condition.getConditionVariable() != null ? condition.getConditionVariable() : "value";
        Integer conditionValue = condition.getConditionValue();
        Double probability = condition.getConditionProbability();
        
        Integer currentValue = currentVariables.getOrDefault(conditionVar, 0);
        
        TreeExecutionResultDTO.ConditionResultDTO.ConditionResultDTOBuilder builder = 
                TreeExecutionResultDTO.ConditionResultDTO.builder()
                        .conditionType(conditionType)
                        .conditionVariable(conditionVar)
                        .currentValue(currentValue);
        
        boolean result;
        String expression;
        
        if ("random_less_than".equals(conditionType)) {
            double p = probability != null ? probability : 0.5;
            double randomValue = random.nextDouble();
            result = randomValue < p;
            expression = String.format("IF random < %.2f (随机值=%.4f)", p, randomValue);
            builder.conditionProbability(p);
        } else {
            builder.conditionValue(conditionValue);
            expression = buildConditionExpression(conditionType, conditionVar, conditionValue, currentValue);
            
            result = switch (conditionType) {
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
        
        return builder.result(result).expression(expression).build();
    }

    private boolean evaluateSingleCondition(
            Rule rule, 
            Integer currentValue,
            List<TreeExecutionResultDTO.ConditionResultDTO> results,
            Map<String, Integer> currentVariables) {
        
        String conditionType = rule.getConditionType();
        String conditionVar = rule.getConditionVariable() != null ? rule.getConditionVariable() : "value";
        Integer conditionValue = rule.getConditionValue();
        Double probability = rule.getConditionProbability();
        
        TreeExecutionResultDTO.ConditionResultDTO.ConditionResultDTOBuilder builder = 
                TreeExecutionResultDTO.ConditionResultDTO.builder()
                        .conditionType(conditionType)
                        .conditionVariable(conditionVar)
                        .currentValue(currentValue);
        
        boolean result;
        String expression;
        
        if ("random_less_than".equals(conditionType)) {
            double p = probability != null ? probability : 0.5;
            double randomValue = random.nextDouble();
            result = randomValue < p;
            expression = String.format("IF random < %.2f (随机值=%.4f)", p, randomValue);
            builder.conditionProbability(p);
        } else {
            builder.conditionValue(conditionValue);
            expression = buildConditionExpression(conditionType, conditionVar, conditionValue, currentValue);
            
            result = switch (conditionType) {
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
        
        results.add(builder.result(result).expression(expression).build());
        return result;
    }

    private boolean evaluateRandomCondition(
            Rule rule, 
            List<TreeExecutionResultDTO.ConditionResultDTO> results) {
        
        Double probability = rule.getConditionProbability();
        double p = probability != null ? probability : 0.5;
        double randomValue = random.nextDouble();
        boolean result = randomValue < p;
        
        String expression = String.format("IF random < %.2f (随机值=%.4f)", p, randomValue);
        
        results.add(TreeExecutionResultDTO.ConditionResultDTO.builder()
                .conditionType("random_less_than")
                .conditionProbability(p)
                .result(result)
                .expression(expression)
                .build());
        
        return result;
    }

    private Integer executeAction(
            Rule rule, 
            Map<String, Integer> currentVariables,
            List<TreeExecutionResultDTO.ActionResultDTO> actionResults) {
        
        String actionType = rule.getActionType();
        Integer actionValue = rule.getActionValue();
        String targetVar = rule.getActionTargetVariable() != null ? rule.getActionTargetVariable() : "value";
        String sourceVar = rule.getActionSourceVariable();
        Integer actionMin = rule.getActionMin();
        Integer actionMax = rule.getActionMax();
        
        int currentValue = currentVariables.getOrDefault(targetVar, 0);
        
        TreeExecutionResultDTO.ActionResultDTO.ActionResultDTOBuilder builder = 
                TreeExecutionResultDTO.ActionResultDTO.builder()
                        .actionType(actionType)
                        .actionTargetVariable(targetVar)
                        .valueBefore(currentValue);
        
        int result;
        String expression;
        
        if ("random_set".equals(actionType)) {
            int min = actionMin != null ? actionMin : 0;
            int max = actionMax != null ? actionMax : 100;
            int randomResult = random.nextInt(max - min + 1) + min;
            result = randomResult;
            expression = String.format("THEN %s = random(%d~%d) (结果=%d)", targetVar, min, max, randomResult);
            builder.randomMin(min)
                    .randomMax(max)
                    .randomResult(randomResult);
        } else {
            builder.actionValue(actionValue);
            builder.actionSourceVariable(sourceVar);
            
            expression = buildActionExpression(actionType, targetVar, actionValue, sourceVar, actionMin, actionMax);
            
            result = switch (actionType) {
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
                    yield currentVariables.getOrDefault(sourceVar, 0);
                }
                default -> {
                    log.warn("Unknown action type: {}", actionType);
                    yield currentValue;
                }
            };
        }
        
        builder.valueAfter(result).expression(expression);
        actionResults.add(builder.build());
        
        return result;
    }

    private String buildConditionExpression(String conditionType, String conditionVar, Integer conditionValue, Integer currentValue) {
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

    private String buildActionExpression(String actionType, String targetVar, Integer actionValue, String sourceVar, Integer min, Integer max) {
        return switch (actionType) {
            case "add" -> String.format("THEN %s + %d", targetVar, actionValue != null ? actionValue : 0);
            case "subtract" -> String.format("THEN %s - %d", targetVar, actionValue != null ? actionValue : 0);
            case "multiply" -> String.format("THEN %s * %d", targetVar, actionValue != null ? actionValue : 0);
            case "divide" -> String.format("THEN %s / %d", targetVar, actionValue != null ? actionValue : 0);
            case "set" -> String.format("THEN %s = %d", targetVar, actionValue != null ? actionValue : 0);
            case "copy" -> String.format("THEN %s = %s", targetVar, sourceVar != null ? sourceVar : "?");
            case "random_set" -> String.format("THEN %s = random(%d~%d)", targetVar, 
                    min != null ? min : 0, max != null ? max : 100);
            default -> String.format("THEN %s (未知行为)", targetVar);
        };
    }

    private List<Rule> buildTreeStructure(List<Rule> allRules) {
        Map<Long, Rule> ruleMap = new HashMap<>();
        List<Rule> rootRules = new ArrayList<>();
        
        for (Rule rule : allRules) {
            rule.setThenChildren(new ArrayList<>());
            rule.setElseChildren(new ArrayList<>());
            ruleMap.put(rule.getId(), rule);
        }
        
        for (Rule rule : allRules) {
            if (rule.getParentId() == null) {
                rootRules.add(rule);
            } else {
                Rule parent = ruleMap.get(rule.getParentId());
                if (parent != null) {
                    if ("then".equals(rule.getBranchType())) {
                        parent.getThenChildren().add(rule);
                    } else if ("else".equals(rule.getBranchType())) {
                        parent.getElseChildren().add(rule);
                    }
                }
            }
        }
        
        rootRules.sort(Comparator.comparing(r -> r.getOrderIndex() != null ? r.getOrderIndex() : 0));
        
        for (Rule rule : allRules) {
            rule.getThenChildren().sort(Comparator.comparing(r -> r.getOrderIndex() != null ? r.getOrderIndex() : 0));
            rule.getElseChildren().sort(Comparator.comparing(r -> r.getOrderIndex() != null ? r.getOrderIndex() : 0));
        }
        
        return rootRules;
    }

    public Random getRandom() {
        return random;
    }
}
