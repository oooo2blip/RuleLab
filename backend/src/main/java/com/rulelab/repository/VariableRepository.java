package com.rulelab.repository;

import com.rulelab.entity.Variable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VariableRepository extends JpaRepository<Variable, Long> {
    List<Variable> findAllByOrderByOrderIndexAsc();
    Optional<Variable> findByName(String name);
    Optional<Variable> findByIsPrimaryTrue();
    boolean existsByName(String name);
}
