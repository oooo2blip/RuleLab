package com.rulelab.engine;

import com.rulelab.dto.ExecutionResultDTO;
import com.rulelab.entity.Rule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class RuleEngine {

    private static final int MAX_ROUNDS = 50;

    public List<ExecutionResultDTO> executeRules(List<Rule> rules, int initialValue) {
        List<ExecutionResultDTO> results = new ArrayList<>();
        int currentState = initialValue;
        int round = 0;

        log.info("Starting rule engine with initial value: {}", initialValue);

        while (round < MAX_ROUNDS) {
            round++;
            int stateBefore = currentState;
            List<Long> triggeredRuleIds = new ArrayList<>();

            for (Rule rule : rules) {
                if (rule.getEnabled() != null && !rule.getEnabled()) {
                    continue;
                }

                if (evaluateCondition(rule, currentState)) {
                    currentState = executeAction(rule, currentState);
                    triggeredRuleIds.add(rule.getId());
                    log.debug("Rule {} triggered in round {}, state changed to {}", rule.getId(), round, currentState);
                }
            }

            ExecutionResultDTO result = ExecutionResultDTO.builder()
                    .roundNumber(round)
                    .stateBefore(stateBefore)
                    .stateAfter(currentState)
                    .triggeredRuleIds(triggeredRuleIds)
                    .completed(false)
                    .build();

            results.add(result);
            log.info("Round {}: state {} -> {}, triggered rules: {}", round, stateBefore, currentState, triggeredRuleIds);

            if (stateBefore == currentState) {
                log.info("No changes in round {}, stopping execution");
                break;
            }
        }

        if (!results.isEmpty()) {
            results.get(results.size() - 1).setCompleted(true);
        }

        log.info("Rule engine completed after {} rounds", results.size());
        return results;
    }

    public boolean evaluateCondition(Rule rule, int currentState) {
        String conditionType = rule.getConditionType();
        Integer conditionValue = rule.getConditionValue();

        return switch (conditionType) {
            case "always" -> true;
            case "greater_than" -> conditionValue != null && currentState > conditionValue;
            case "less_than" -> conditionValue != null && currentState < conditionValue;
            case "even" -> currentState % 2 == 0;
            default -> {
                log.warn("Unknown condition type: {}", conditionType);
                yield false;
            }
        };
    }

    public int executeAction(Rule rule, int currentState) {
        String actionType = rule.getActionType();
        int actionValue = rule.getActionValue();

        return switch (actionType) {
            case "add" -> currentState + actionValue;
            case "subtract" -> currentState - actionValue;
            case "multiply" -> currentState * actionValue;
            default -> {
                log.warn("Unknown action type: {}", actionType);
                yield currentState;
            }
        };
    }
}
