package com.rulelab.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.rulelab.dto.RuleNodeDTO;
import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "rules")
public class Rule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "condition_type", nullable = false)
    private String conditionType;

    @Column(name = "condition_value")
    private Integer conditionValue;

    @Column(name = "condition_variable")
    private String conditionVariable = "value";

    @Column(name = "action_type", nullable = false)
    private String actionType;

    @Column(name = "action_value")
    private Integer actionValue;

    @Column(name = "action_target_variable")
    private String actionTargetVariable = "value";

    @Column(name = "action_source_variable")
    private String actionSourceVariable;

    @Column(name = "order_index")
    private Integer orderIndex;

    @Column(name = "enabled")
    private Boolean enabled = true;

    @Column(name = "node_type")
    private String nodeType = "rule";

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "branch_type")
    private String branchType;

    @Column(name = "condition_logic")
    private String conditionLogic = "AND";

    @Column(name = "condition_group_json", columnDefinition = "TEXT")
    private String conditionGroupJson;

    @Column(name = "has_else")
    private Boolean hasElse = false;

    @Column(name = "depth")
    private Integer depth = 0;

    @Column(name = "condition_probability")
    private Double conditionProbability;

    @Column(name = "action_min")
    private Integer actionMin;

    @Column(name = "action_max")
    private Integer actionMax;

    @Transient
    private List<Rule> thenChildren = new ArrayList<>();

    @Transient
    private List<Rule> elseChildren = new ArrayList<>();

    @Transient
    private RuleNodeDTO.ConditionGroupDTO conditionGroup;

    public boolean isConditionBlock() {
        return "condition_block".equals(nodeType);
    }

    public boolean isRule() {
        return "rule".equals(nodeType);
    }

    public boolean isRandomCondition() {
        return "random_less_than".equals(conditionType);
    }

    public boolean isRandomAction() {
        return "random_set".equals(actionType);
    }
}
