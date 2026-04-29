package com.rulelab.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "variables", uniqueConstraints = {
    @UniqueConstraint(columnNames = "name")
})
public class Variable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "initial_value", nullable = false)
    private Integer initialValue = 0;

    @Column(name = "is_primary", nullable = false)
    private Boolean isPrimary = false;

    @Column(name = "order_index")
    private Integer orderIndex = 0;
}
