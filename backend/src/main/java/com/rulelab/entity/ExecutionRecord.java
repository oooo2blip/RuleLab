package com.rulelab.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "execution_records")
public class ExecutionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "round_number", nullable = false)
    private Integer roundNumber;

    @Column(name = "state_before", nullable = false)
    private Integer stateBefore;

    @Column(name = "state_after", nullable = false)
    private Integer stateAfter;

    @Column(name = "triggered_rules")
    private String triggeredRules;

    @Column(name = "execution_time")
    private LocalDateTime executionTime;

    @PrePersist
    public void prePersist() {
        if (executionTime == null) {
            executionTime = LocalDateTime.now();
        }
    }
}
