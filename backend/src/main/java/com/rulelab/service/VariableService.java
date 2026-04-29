package com.rulelab.service;

import com.rulelab.dto.VariableDTO;
import com.rulelab.entity.Variable;
import com.rulelab.repository.VariableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class VariableService {

    private final VariableRepository variableRepository;

    public void initializeDefaultVariables() {
        if (variableRepository.count() == 0) {
            Variable valueVar = new Variable();
            valueVar.setName("value");
            valueVar.setInitialValue(1);
            valueVar.setIsPrimary(true);
            valueVar.setOrderIndex(0);
            variableRepository.save(valueVar);
            log.info("Created default variable: value");
        }
    }

    public List<VariableDTO> getAllVariables() {
        initializeDefaultVariables();
        return variableRepository.findAllByOrderByOrderIndexAsc().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public VariableDTO getPrimaryVariable() {
        initializeDefaultVariables();
        return variableRepository.findByIsPrimaryTrue()
                .map(this::convertToDTO)
                .orElseGet(() -> {
                    initializeDefaultVariables();
                    return variableRepository.findByIsPrimaryTrue()
                            .map(this::convertToDTO)
                            .orElseThrow(() -> new RuntimeException("No primary variable found"));
                });
    }

    @Transactional
    public VariableDTO createVariable(VariableDTO variableDTO) {
        if (variableRepository.existsByName(variableDTO.getName())) {
            throw new RuntimeException("Variable with name '" + variableDTO.getName() + "' already exists");
        }

        Variable variable = convertToEntity(variableDTO);
        if (variable.getOrderIndex() == null) {
            long count = variableRepository.count();
            variable.setOrderIndex((int) count);
        }
        variable.setIsPrimary(false);

        Variable saved = variableRepository.save(variable);
        log.info("Created variable: {}", saved.getName());
        return convertToDTO(saved);
    }

    @Transactional
    public VariableDTO updateVariable(Long id, VariableDTO variableDTO) {
        return variableRepository.findById(id)
                .map(variable -> {
                    if (variableDTO.getName() != null && !variableDTO.getName().equals(variable.getName())) {
                        if (variableRepository.existsByName(variableDTO.getName())) {
                            throw new RuntimeException("Variable with name '" + variableDTO.getName() + "' already exists");
                        }
                        variable.setName(variableDTO.getName());
                    }
                    if (variableDTO.getInitialValue() != null) {
                        variable.setInitialValue(variableDTO.getInitialValue());
                    }
                    if (variableDTO.getOrderIndex() != null) {
                        variable.setOrderIndex(variableDTO.getOrderIndex());
                    }
                    Variable updated = variableRepository.save(variable);
                    log.info("Updated variable: {}", updated.getName());
                    return convertToDTO(updated);
                })
                .orElseThrow(() -> new RuntimeException("Variable not found with id: " + id));
    }

    @Transactional
    public void deleteVariable(Long id) {
        Variable variable = variableRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Variable not found with id: " + id));
        
        if (variable.getIsPrimary()) {
            throw new RuntimeException("Cannot delete primary variable");
        }
        
        variableRepository.deleteById(id);
        log.info("Deleted variable: {}", variable.getName());
    }

    @Transactional
    public void reorderVariables(List<Long> orderedIds) {
        List<Variable> variables = variableRepository.findAllByOrderByOrderIndexAsc();
        
        for (int i = 0; i < orderedIds.size(); i++) {
            Long id = orderedIds.get(i);
            for (Variable var : variables) {
                if (var.getId().equals(id)) {
                    var.setOrderIndex(i);
                    variableRepository.save(var);
                    break;
                }
            }
        }
        log.info("Reordered variables");
    }

    private VariableDTO convertToDTO(Variable variable) {
        VariableDTO dto = new VariableDTO();
        dto.setId(variable.getId());
        dto.setName(variable.getName());
        dto.setInitialValue(variable.getInitialValue());
        dto.setIsPrimary(variable.getIsPrimary());
        dto.setOrderIndex(variable.getOrderIndex());
        return dto;
    }

    private Variable convertToEntity(VariableDTO dto) {
        Variable variable = new Variable();
        variable.setId(dto.getId());
        variable.setName(dto.getName());
        variable.setInitialValue(dto.getInitialValue() != null ? dto.getInitialValue() : 0);
        variable.setIsPrimary(dto.getIsPrimary() != null ? dto.getIsPrimary() : false);
        variable.setOrderIndex(dto.getOrderIndex());
        return variable;
    }
}
