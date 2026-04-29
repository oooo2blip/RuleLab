<template>
  <div class="rule-tree-node" :style="nodeStyle">
    <div 
      class="rule-item"
      :class="{ 
        disabled: !node.enabled,
        'is-executing': isCurrentlyExecuting(node.id),
        'triggered': wasTriggered(node.id),
        'condition-block': isConditionBlock
      }"
    >
      <div class="rule-header">
        <div class="rule-order-controls">
          <button 
            class="btn-icon order-btn" 
            @click="$emit('move-node-up', node.id, index)"
            :disabled="disabled"
            title="上移"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="18 15 12 9 6 15"/>
            </svg>
          </button>
          <button 
            class="btn-icon order-btn" 
            @click="$emit('move-node-down', node.id, index)"
            :disabled="disabled"
            title="下移"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="6 9 12 15 18 9"/>
            </svg>
          </button>
          <span class="rule-index">#{{ node.orderIndex + 1 }}</span>
        </div>
        
        <div class="rule-type-badge">
          <span v-if="isConditionBlock" class="type-badge block">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M16 18h6v-6"/>
              <path d="M14 14l8 8"/>
              <path d="M8 6H2v6"/>
              <path d="M10 10l-8-8"/>
            </svg>
            条件块
          </span>
          <span v-else class="type-badge rule">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="20 6 9 17 4 12"/>
            </svg>
            规则
          </span>
        </div>
        
        <div class="rule-actions">
          <button 
            class="btn-icon" 
            :class="{ active: node.enabled }"
            @click="$emit('toggle-node', node.id)"
            :disabled="disabled"
            :title="node.enabled ? '禁用规则' : '启用规则'"
          >
            <svg v-if="node.enabled" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
              <circle cx="12" cy="12" r="3"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/>
              <line x1="1" y1="1" x2="23" y2="23"/>
            </svg>
          </button>
          <button 
            class="btn-icon delete" 
            @click="$emit('delete-node', node.id)"
            :disabled="disabled"
            title="删除规则"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="3 6 5 6 21 6"/>
              <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
              <line x1="10" y1="11" x2="10" y2="17"/>
              <line x1="14" y1="11" x2="14" y2="17"/>
            </svg>
          </button>
        </div>
      </div>
      
      <div class="rule-content">
        <template v-if="isConditionBlock">
          <div class="condition-block-content">
            <div class="condition-group-header">
              <span class="group-keyword">IF</span>
              <span class="group-logic" v-if="node.conditionLogic">
                ({{ node.conditionLogic }})
              </span>
            </div>
            
            <div class="condition-group">
              <div 
                v-for="(condition, idx) in nodeConditions" 
                :key="idx"
                class="group-condition"
              >
                <span v-if="idx > 0" class="logic-operator">{{ node.conditionLogic || 'AND' }}</span>
                <span class="condition-text">{{ formatCondition(condition) }}</span>
              </div>
            </div>
            
            <div class="branch-actions">
              <button 
                class="btn btn-outline small"
                @click="$emit('add-child', node.id, 'then')"
                :disabled="disabled"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <line x1="12" y1="5" x2="12" y2="19"/>
                  <line x1="5" y1="12" x2="19" y2="12"/>
                </svg>
                添加 THEN 规则
              </button>
              <button 
                v-if="node.hasElse"
                class="btn btn-outline small"
                @click="$emit('add-child', node.id, 'else')"
                :disabled="disabled"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <line x1="12" y1="5" x2="12" y2="19"/>
                  <line x1="5" y1="12" x2="19" y2="12"/>
                </svg>
                添加 ELSE 规则
              </button>
            </div>
          </div>
        </template>
        
        <template v-else>
          <div class="rule-section">
            <div class="section-header">
              <span class="section-label">条件</span>
              <div class="var-select-wrapper">
                <span class="var-prefix">IF</span>
                <span class="var-name">{{ node.conditionVariable }}</span>
              </div>
            </div>
            <div class="rule-expression">
              <span class="condition-type">{{ formatConditionType(node.conditionType) }}</span>
              <template v-if="needsConditionValue(node.conditionType)">
                <span class="condition-value">{{ node.conditionValue }}</span>
              </template>
              <template v-else-if="node.conditionType === 'random_less_than'">
                <span class="condition-value">< {{ node.conditionProbability || 0.5 }}</span>
              </template>
            </div>
          </div>
          
          <div class="rule-arrow">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="5" y1="12" x2="19" y2="12"/>
              <polyline points="12 5 19 12 12 19"/>
            </svg>
          </div>
          
          <div class="rule-section">
            <div class="section-header">
              <span class="section-label">行为</span>
              <div class="var-select-wrapper">
                <span class="var-prefix">THEN</span>
                <span class="var-name">{{ node.actionTargetVariable }}</span>
              </div>
            </div>
            <div class="rule-expression">
              <span class="action-type">{{ formatActionType(node.actionType) }}</span>
              <template v-if="needsActionValue(node.actionType)">
                <span class="action-value">{{ node.actionValue }}</span>
              </template>
              <template v-else-if="node.actionType === 'copy'">
                <span class="action-value">= {{ node.actionSourceVariable }}</span>
              </template>
              <template v-else-if="node.actionType === 'random_set'">
                <span class="action-value">= random({{ node.actionMin || 0 }}~{{ node.actionMax || 100 }})</span>
              </template>
            </div>
          </div>
        </template>
      </div>

      <div v-if="isCurrentlyExecuting(node.id)" class="execution-indicator">
        <span class="indicator-dot"></span>
        <span>正在执行...</span>
      </div>
    </div>
    
    <template v-if="isConditionBlock && hasThenChildren">
      <div class="branch-section then-branch">
        <div class="branch-header">
          <span class="branch-keyword">THEN</span>
          <span class="branch-count">{{ thenChildren.length }} 条规则</span>
        </div>
        <div class="branch-children">
          <RuleTreeNode
            v-for="(child, idx) in thenChildren"
            :key="child.id"
            :node="child"
            :index="idx"
            :depth="depth + 1"
            :variables="variables"
            :execution-history="executionHistory"
            :disabled="disabled"
            @toggle-node="$emit('toggle-node', $event)"
            @delete-node="$emit('delete-node', $event)"
            @update-node="$emit('update-node', ...arguments)"
            @add-child="$emit('add-child', ...arguments)"
            @move-node-up="$emit('move-node-up', ...arguments)"
            @move-node-down="$emit('move-node-down', ...arguments)"
          />
        </div>
      </div>
    </template>
    
    <template v-if="isConditionBlock && hasElseChildren">
      <div class="branch-section else-branch">
        <div class="branch-header">
          <span class="branch-keyword">ELSE</span>
          <span class="branch-count">{{ elseChildren.length }} 条规则</span>
        </div>
        <div class="branch-children">
          <RuleTreeNode
            v-for="(child, idx) in elseChildren"
            :key="child.id"
            :node="child"
            :index="idx"
            :depth="depth + 1"
            :variables="variables"
            :execution-history="executionHistory"
            :disabled="disabled"
            @toggle-node="$emit('toggle-node', $event)"
            @delete-node="$emit('delete-node', $event)"
            @update-node="$emit('update-node', ...arguments)"
            @add-child="$emit('add-child', ...arguments)"
            @move-node-up="$emit('move-node-up', ...arguments)"
            @move-node-down="$emit('move-node-down', ...arguments)"
          />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent } from 'vue'

const props = defineProps({
  node: {
    type: Object,
    required: true
  },
  index: {
    type: Number,
    default: 0
  },
  depth: {
    type: Number,
    default: 0
  },
  variables: {
    type: Array,
    default: () => []
  },
  executionHistory: {
    type: Array,
    default: () => []
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

defineEmits([
  'toggle-node', 'delete-node', 'update-node', 
  'add-child', 'move-node-up', 'move-node-down'
])

const RuleTreeNode = defineAsyncComponent(() => import('./RuleTreeNode.vue'))

const isConditionBlock = computed(() => {
  return props.node.nodeType === 'condition_block'
})

const thenChildren = computed(() => {
  return props.node.thenChildren || []
})

const elseChildren = computed(() => {
  return props.node.elseChildren || []
})

const hasThenChildren = computed(() => {
  return thenChildren.value.length > 0
})

const hasElseChildren = computed(() => {
  return elseChildren.value.length > 0
})

const nodeConditions = computed(() => {
  if (props.node.conditions && Array.isArray(props.node.conditions)) {
    return props.node.conditions
  }
  return []
})

const nodeStyle = computed(() => {
  const indent = props.depth * 24
  return {
    marginLeft: `${indent}px`
  }
})

function isCurrentlyExecuting(ruleId) {
  if (props.executionHistory.length === 0) return false
  const latest = props.executionHistory[props.executionHistory.length - 1]
  return latest.triggeredRuleId === ruleId && !latest.completed
}

function wasTriggered(ruleId) {
  return props.executionHistory.some(r => r.triggeredRuleId === ruleId && r.ruleTriggered)
}

function needsConditionValue(conditionType) {
  return ['greater_than', 'less_than', 'equals', 'greater_than_or_equal', 'less_than_or_equal'].includes(conditionType)
}

function needsActionValue(actionType) {
  return ['add', 'subtract', 'multiply', 'divide', 'set'].includes(actionType)
}

function formatConditionType(conditionType) {
  const map = {
    'always': '(总是执行)',
    'equals': '==',
    'greater_than': '>',
    'greater_than_or_equal': '>=',
    'less_than': '<',
    'less_than_or_equal': '<=',
    'even': '% 2 == 0',
    'odd': '% 2 == 1',
    'random_less_than': 'random'
  }
  return map[conditionType] || conditionType
}

function formatActionType(actionType) {
  const map = {
    'add': '+',
    'subtract': '-',
    'multiply': '*',
    'divide': '/',
    'set': '=',
    'copy': '',
    'random_set': ''
  }
  return map[actionType] || actionType
}

function formatCondition(condition) {
  if (!condition) return ''
  
  const type = condition.conditionType
  const varName = condition.conditionVariable || 'value'
  
  if (type === 'always') {
    return `${varName} (总是执行)`
  }
  
  if (type === 'random_less_than') {
    const p = condition.conditionProbability || 0.5
    return `random < ${p}`
  }
  
  if (type === 'even') {
    return `${varName} % 2 == 0`
  }
  
  if (type === 'odd') {
    return `${varName} % 2 == 1`
  }
  
  const operators = {
    'equals': '==',
    'greater_than': '>',
    'greater_than_or_equal': '>=',
    'less_than': '<',
    'less_than_or_equal': '<='
  }
  
  const op = operators[type] || '==='
  const value = condition.conditionValue !== null && condition.conditionValue !== undefined ? condition.conditionValue : '?'
  
  return `${varName} ${op} ${value}`
}
</script>

<style scoped>
.rule-tree-node {
  margin-bottom: 8px;
}

.rule-item {
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
  transition: all 0.3s ease;
  position: relative;
}

.rule-item:last-child {
  margin-bottom: 0;
}

.rule-item.disabled {
  opacity: 0.5;
}

.rule-item:hover:not(.disabled) {
  border-color: var(--accent-primary);
}

.rule-item.is-executing {
  border-color: var(--accent-primary);
  box-shadow: 0 0 20px rgba(88, 166, 255, 0.3);
  animation: executing-pulse 1s ease-in-out infinite;
}

.rule-item.triggered {
  border-left: 3px solid var(--accent-success);
}

.rule-item.condition-block {
  border-left: 3px solid var(--accent-warning);
}

.rule-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-color);
}

.rule-order-controls {
  display: flex;
  align-items: center;
  gap: 6px;
}

.order-btn {
  padding: 4px !important;
  width: 24px !important;
  height: 24px !important;
}

.order-btn svg {
  width: 12px !important;
  height: 12px !important;
}

.rule-index {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
}

.rule-type-badge {
  display: flex;
  align-items: center;
  gap: 6px;
}

.type-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}

.type-badge svg {
  width: 14px;
  height: 14px;
}

.type-badge.rule {
  background: rgba(88, 166, 255, 0.15);
  color: var(--accent-primary);
}

.type-badge.block {
  background: rgba(210, 153, 34, 0.15);
  color: var(--accent-warning);
}

.rule-actions {
  display: flex;
  gap: 8px;
}

.btn-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s ease;
  color: var(--text-secondary);
}

.btn-icon:hover:not(:disabled) {
  background: var(--bg-tertiary);
  border-color: var(--accent-primary);
  color: var(--accent-primary);
}

.btn-icon:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-icon.active {
  color: var(--accent-success);
  border-color: var(--accent-success);
}

.btn-icon.delete:hover:not(:disabled) {
  color: var(--accent-danger);
  border-color: var(--accent-danger);
}

.btn-icon svg {
  width: 16px;
  height: 16px;
}

.rule-content {
  display: flex;
  align-items: stretch;
  gap: 16px;
  flex-wrap: wrap;
}

.condition-block-content {
  flex: 1;
  width: 100%;
}

.condition-group-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.group-keyword {
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 700;
  color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.15);
  padding: 4px 12px;
  border-radius: 4px;
}

.group-logic {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--accent-warning);
  background: rgba(210, 153, 34, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
}

.condition-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
}

.group-condition {
  display: flex;
  align-items: center;
  gap: 8px;
}

.logic-operator {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 700;
  color: var(--accent-warning);
  background: rgba(210, 153, 34, 0.15);
  padding: 2px 8px;
  border-radius: 4px;
}

.condition-text {
  font-family: var(--font-mono);
  font-size: 13px;
  color: var(--text-primary);
}

.branch-actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  font-size: 13px;
  font-weight: 500;
  border: 1px solid;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  background: transparent;
  color: var(--text-primary);
  border-color: var(--border-color);
  gap: 6px;
}

.btn:hover:not(:disabled) {
  background: var(--bg-tertiary);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn.small {
  padding: 6px 12px;
  font-size: 12px;
}

.btn.small svg {
  width: 14px;
  height: 14px;
}

.btn-outline {
  background: transparent;
  border-color: var(--border-color);
  color: var(--text-primary);
}

.btn-outline:hover:not(:disabled) {
  background: var(--bg-tertiary);
  border-color: var(--accent-primary);
}

.rule-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 200px;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.section-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.var-select-wrapper {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
}

.var-prefix {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  color: var(--accent-primary);
  padding: 2px 6px;
  background: rgba(88, 166, 255, 0.1);
  border-radius: 3px;
}

.var-name {
  font-family: var(--font-mono);
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.rule-expression {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-family: var(--font-mono);
}

.condition-type, .action-type {
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 500;
}

.condition-value, .action-value {
  font-size: 14px;
  color: var(--accent-primary);
  font-weight: 700;
}

.rule-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  padding-top: 24px;
  color: var(--text-secondary);
  flex-shrink: 0;
}

.rule-arrow svg {
  width: 24px;
  height: 24px;
}

.execution-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
  color: var(--accent-primary);
  font-size: 12px;
  font-weight: 500;
}

.indicator-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--accent-primary);
  animation: pulse 1s ease-in-out infinite;
}

.branch-section {
  margin-left: 24px;
  margin-top: 8px;
}

.branch-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 6px 6px 0 0;
}

.then-branch .branch-header {
  background: rgba(63, 185, 80, 0.1);
  border-left: 3px solid var(--accent-success);
}

.else-branch .branch-header {
  background: rgba(248, 81, 73, 0.1);
  border-left: 3px solid var(--accent-danger);
}

.branch-keyword {
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 700;
}

.then-branch .branch-keyword {
  color: var(--accent-success);
}

.else-branch .branch-keyword {
  color: var(--accent-danger);
}

.branch-count {
  font-size: 11px;
  color: var(--text-secondary);
}

.branch-children {
  padding: 12px;
  background: var(--bg-primary);
  border-radius: 0 0 6px 6px;
  border: 1px solid var(--border-color);
  border-top: none;
}

@keyframes executing-pulse {
  0%, 100% {
    box-shadow: 0 0 20px rgba(88, 166, 255, 0.3);
  }
  50% {
    box-shadow: 0 0 30px rgba(88, 166, 255, 0.5);
  }
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}
</style>
