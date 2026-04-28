package com.rulelab.repository;

import com.rulelab.entity.Rule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RuleRepository extends JpaRepository<Rule, Long> {
    List<Rule> findByEnabledTrueOrderByOrderIndexAsc();
    List<Rule> findAllByOrderByOrderIndexAsc();
}
