package com.rulelab.entity;

import jakarta.persistence.*;
import lombok.Data;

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
}
