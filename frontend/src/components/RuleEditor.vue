<template>
  <div class="rule-editor">
    <div class="editor-header">
      <div class="header-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M9 11l3 3L22 4"/>
          <path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/>
        </svg>
        <span>规则编辑区</span>
        <span class="rule-count">{{ rules.length }} 条规则</span>
      </div>
      <div class="header-hint">
        <span>支持嵌套条件块 (IF/ELSE) 和多条件组合 (AND/OR)</span>
      </div>
    </div>

    <div class="rule-list" :class="{ 'list-empty': rules.length === 0 }">
      <TransitionGroup name="list">
        <div 
          v-for="(rule, index) in rules" 
          :key="rule.id"
        >
          <RuleTreeNode
            :node="rule"
            :index="index"
            :depth="0"
            :variables="availableVariables"
            :execution-history="executionHistory"
            :disabled="disabled"
            @toggle-node="handleToggleNode"
            @delete-node="handleDeleteNode"
            @update-node="handleUpdateNode"
            @add-child="handleAddChild"
            @move-node-up="handleMoveNodeUp"
            @move-node-down="handleMoveNodeDown"
          />
        </div>
      </TransitionGroup>

      <div v-if="rules.length === 0" class="empty-state">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <rect x="3" y="11" width="18" height="11" rx="2" ry="2"/>
          <path d="M7 11V7a5 5 0 0 1 10 0v4"/>
        </svg>
        <p>暂无规则</p>
        <span>点击下方按钮添加第一条规则</span>
      </div>
    </div>

    <div class="add-rule-form" :class="{ disabled: disabled }">
      <div class="form-header">
        <span class="form-title">添加新规则</span>
      </div>
      
      <div class="form-row">
        <div class="form-group full-width">
          <label>规则类型</label>
          <div class="type-selector">
            <label class="type-option" :class="{ active: newRuleType === 'simple' }">
              <input type="radio" v-model="newRuleType" value="simple" :disabled="disabled">
              <span>简单规则</span>
              <span class="type-hint">单一条件 → 单一行为</span>
            </label>
            <label class="type-option" :class="{ active: newRuleType === 'condition_block' }">
              <input type="radio" v-model="newRuleType" value="condition_block" :disabled="disabled">
              <span>条件块</span>
              <span class="type-hint">IF/ELSE 嵌套结构</span>
            </label>
          </div>
        </div>
      </div>

      <template v-if="newRuleType === 'simple'">
        <div class="form-section">
          <div class="section-title">
            <span class="icon">📋</span>
            <span>条件设置</span>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>条件变量</label>
              <select 
                v-model="newSimpleRule.conditionVariable" 
                class="select"
                :disabled="disabled || newSimpleRule.conditionType === 'random_less_than'"
              >
                <option v-for="v in availableVariables" :key="v" :value="v">
                  {{ v }}
                </option>
              </select>
            </div>
            <div class="form-group">
              <label>条件类型</label>
              <select 
                v-model="newSimpleRule.conditionType" 
                class="select"
                :disabled="disabled"
              >
                <option value="always">总是执行</option>
                <option value="equals">== N</option>
                <option value="greater_than">> N</option>
                <option value="greater_than_or_equal">>= N</option>
                <option value="less_than">< N</option>
                <option value="less_than_or_equal"><= N</option>
                <option value="even">% 2 == 0</option>
                <option value="odd">% 2 == 1</option>
                <option value="random_less_than">random < p (概率触发)</option>
              </select>
            </div>

            <template v-if="needsConditionValue(newSimpleRule.conditionType)">
              <div class="form-group">
                <label>条件值 N <span class="required-mark">*</span></label>
                <input 
                  type="number" 
                  v-model.number="newSimpleRule.conditionValue" 
                  class="input"
                  :disabled="disabled"
                  placeholder="输入数值"
                />
              </div>
            </template>

            <template v-if="newSimpleRule.conditionType === 'random_less_than'">
              <div class="form-group">
                <label>概率 p <span class="required-mark">*</span></label>
                <input 
                  type="number" 
                  v-model.number="newSimpleRule.conditionProbability" 
                  class="input"
                  :disabled="disabled"
                  placeholder="0.0 ~ 1.0"
                  min="0"
                  max="1"
                  step="0.01"
                />
              </div>
            </template>
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">
            <span class="icon">⚡</span>
            <span>行为设置</span>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>目标变量</label>
              <select 
                v-model="newSimpleRule.actionTargetVariable" 
                class="select"
                :disabled="disabled"
              >
                <option v-for="v in availableVariables" :key="v" :value="v">
                  {{ v }}
                </option>
              </select>
            </div>
            <div class="form-group">
              <label>行为类型</label>
              <select 
                v-model="newSimpleRule.actionType" 
                class="select"
                :disabled="disabled"
              >
                <option value="add">+ N (增加)</option>
                <option value="subtract">- N (减少)</option>
                <option value="multiply">* N (乘以)</option>
                <option value="divide">/ N (除以)</option>
                <option value="set">= N (赋值)</option>
                <option value="copy">= [变量]</option>
                <option value="random_set">= random(a~b) (随机值)</option>
              </select>
            </div>

            <template v-if="needsActionValue(newSimpleRule.actionType)">
              <div class="form-group">
                <label>行为值 N <span class="required-mark">*</span></label>
                <input 
                  type="number" 
                  v-model.number="newSimpleRule.actionValue" 
                  class="input"
                  :disabled="disabled"
                  placeholder="输入数值"
                />
              </div>
            </template>

            <template v-if="newSimpleRule.actionType === 'copy'">
              <div class="form-group">
                <label>源变量 <span class="required-mark">*</span></label>
                <select 
                  v-model="newSimpleRule.actionSourceVariable" 
                  class="select"
                  :disabled="disabled"
                >
                  <option v-for="v in availableVariables" :key="v" :value="v">
                    {{ v }}
                  </option>
                </select>
              </div>
            </template>

            <template v-if="newSimpleRule.actionType === 'random_set'">
              <div class="form-group">
                <label>随机范围 <span class="required-mark">*</span></label>
                <div class="range-input-group">
                  <input 
                    type="number" 
                    v-model.number="newSimpleRule.actionMin" 
                    class="input range-input"
                    :disabled="disabled"
                    placeholder="min"
                  />
                  <span class="range-separator">~</span>
                  <input 
                    type="number" 
                    v-model.number="newSimpleRule.actionMax" 
                    class="input range-input"
                    :disabled="disabled"
                    placeholder="max"
                  />
                </div>
              </div>
            </template>
          </div>
        </div>
      </template>

      <template v-else-if="newRuleType === 'condition_block'">
        <div class="form-section">
          <div class="section-title">
            <span class="icon">🔀</span>
            <span>条件组设置</span>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>逻辑运算</label>
              <select 
                v-model="newConditionBlock.logic" 
                class="select"
                :disabled="disabled"
              >
                <option value="AND">全部满足 (AND)</option>
                <option value="OR">任一满足 (OR)</option>
              </select>
            </div>
          </div>
          
          <div class="conditions-list">
            <div 
              v-for="(condition, index) in newConditionBlock.conditions" 
              :key="index"
              class="condition-item"
            >
              <div class="condition-header">
                <span v-if="index > 0" class="logic-label">{{ newConditionBlock.logic }}</span>
                <span class="condition-index">条件 {{ index + 1 }}</span>
                <button 
                  v-if="newConditionBlock.conditions.length > 1"
                  class="btn-icon small"
                  @click="removeNewCondition(index)"
                  :disabled="disabled"
                >
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <line x1="18" y1="6" x2="6" y2="18"/>
                    <line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </button>
              </div>
              <div class="form-row compact">
                <div class="form-group">
                  <label>变量</label>
                  <select 
                    v-model="condition.conditionVariable" 
                    class="select"
                    :disabled="disabled || condition.conditionType === 'random_less_than'"
                  >
                    <option v-for="v in availableVariables" :key="v" :value="v">
                      {{ v }}
                    </option>
                  </select>
                </div>
                <div class="form-group">
                  <label>类型</label>
                  <select 
                    v-model="condition.conditionType" 
                    class="select"
                    :disabled="disabled"
                  >
                    <option value="always">总是</option>
                    <option value="equals">== N</option>
                    <option value="greater_than">> N</option>
                    <option value="greater_than_or_equal">>= N</option>
                    <option value="less_than">< N</option>
                    <option value="less_than_or_equal"><= N</option>
                    <option value="even">偶数</option>
                    <option value="odd">奇数</option>
                    <option value="random_less_than">概率</option>
                  </select>
                </div>
                <template v-if="needsConditionValue(condition.conditionType)">
                  <div class="form-group">
                    <label>值</label>
                    <input 
                      type="number" 
                      v-model.number="condition.conditionValue" 
                      class="input"
                      :disabled="disabled"
                      placeholder="N"
                    />
                  </div>
                </template>
                <template v-if="condition.conditionType === 'random_less_than'">
                  <div class="form-group">
                    <label>概率</label>
                    <input 
                      type="number" 
                      v-model.number="condition.conditionProbability" 
                      class="input"
                      :disabled="disabled"
                      placeholder="0.0~1.0"
                      min="0"
                      max="1"
                      step="0.01"
                    />
                  </div>
                </template>
              </div>
            </div>
            <button 
              class="btn btn-outline add-condition-btn"
              @click="addNewCondition"
              :disabled="disabled"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="12" y1="5" x2="12" y2="19"/>
                <line x1="5" y1="12" x2="19" y2="12"/>
              </svg>
              添加条件
            </button>
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">
            <span class="icon">🔧</span>
            <span>选项</span>
          </div>
          <div class="form-row">
            <div class="form-group checkbox-group">
              <label class="checkbox-label">
                <input type="checkbox" v-model="newConditionBlock.hasElse" :disabled="disabled">
                <span>包含 ELSE 分支</span>
              </label>
            </div>
          </div>
        </div>
      </template>

      <button 
        class="btn btn-primary add-btn"
        @click="addRule"
        :disabled="disabled || !isValidNewRule"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        添加{{ newRuleType === 'simple' ? '规则' : '条件块' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, h } from 'vue'
import RuleTreeNode from './RuleTreeNode.vue'

const props = defineProps({
  rules: {
    type: Array,
    default: () => []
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

const emit = defineEmits([
  'add-rule', 'delete-rule', 'update-rule', 
  'move-rule-up', 'move-rule-down',
  'add-condition-block', 'update-condition-block'
])

const newRuleType = ref('simple')

const newSimpleRule = ref({
  conditionType: 'always',
  conditionValue: null,
  conditionVariable: 'value',
  conditionProbability: 0.5,
  actionType: 'add',
  actionValue: null,
  actionTargetVariable: 'value',
  actionSourceVariable: 'value',
  actionMin: 0,
  actionMax: 100
})

const newConditionBlock = ref({
  logic: 'AND',
  conditions: [
    {
      conditionType: 'always',
      conditionVariable: 'value',
      conditionValue: null,
      conditionProbability: 0.5
    }
  ],
  hasElse: false
})

const availableVariables = computed(() => {
  if (props.variables && props.variables.length > 0) {
    return props.variables.map(v => v.name)
  }
  return ['value']
})

watch(() => props.variables, (newVars) => {
  if (newVars && newVars.length > 0) {
    const defaultVar = newVars[0].name
    if (!availableVariables.value.includes(newSimpleRule.value.conditionVariable)) {
      newSimpleRule.value.conditionVariable = defaultVar
    }
    if (!availableVariables.value.includes(newSimpleRule.value.actionTargetVariable)) {
      newSimpleRule.value.actionTargetVariable = defaultVar
    }
    if (!availableVariables.value.includes(newSimpleRule.value.actionSourceVariable)) {
      newSimpleRule.value.actionSourceVariable = defaultVar
    }
    newConditionBlock.value.conditions.forEach(c => {
      if (!availableVariables.value.includes(c.conditionVariable)) {
        c.conditionVariable = defaultVar
      }
    })
  }
}, { immediate: true, deep: true })

const isValidNewRule = computed(() => {
  if (newRuleType.value === 'simple') {
    const { conditionType, conditionValue, conditionProbability, actionType, actionValue, actionMin, actionMax } = newSimpleRule.value
    
    if (!actionType) return false
    
    if (needsActionValue(actionType)) {
      if (actionValue === null || actionValue === undefined || isNaN(actionValue)) return false
    }
    
    if (needsConditionValue(conditionType)) {
      if (conditionValue === null || conditionValue === undefined || isNaN(conditionValue)) return false
    }
    
    if (conditionType === 'random_less_than') {
      if (conditionProbability === null || conditionProbability === undefined || isNaN(conditionProbability)) return false
      if (conditionProbability < 0 || conditionProbability > 1) return false
    }
    
    if (actionType === 'random_set') {
      if (actionMin === null || actionMin === undefined || isNaN(actionMin)) return false
      if (actionMax === null || actionMax === undefined || isNaN(actionMax)) return false
      if (actionMin > actionMax) return false
    }
    
    return true
  } else {
    if (newConditionBlock.value.conditions.length === 0) return false
    
    for (const condition of newConditionBlock.value.conditions) {
      if (needsConditionValue(condition.conditionType)) {
        if (condition.conditionValue === null || condition.conditionValue === undefined || isNaN(condition.conditionValue)) {
          return false
        }
      }
      if (condition.conditionType === 'random_less_than') {
        if (condition.conditionProbability === null || condition.conditionProbability === undefined || isNaN(condition.conditionProbability)) {
          return false
        }
        if (condition.conditionProbability < 0 || condition.conditionProbability > 1) {
          return false
        }
      }
    }
    
    return true
  }
})

function needsConditionValue(conditionType) {
  return ['greater_than', 'less_than', 'equals', 'greater_than_or_equal', 'less_than_or_equal'].includes(conditionType)
}

function needsActionValue(actionType) {
  return ['add', 'subtract', 'multiply', 'divide', 'set'].includes(actionType)
}

function addNewCondition() {
  const defaultVar = availableVariables.value[0] || 'value'
  newConditionBlock.value.conditions.push({
    conditionType: 'always',
    conditionVariable: defaultVar,
    conditionValue: null,
    conditionProbability: 0.5
  })
}

function removeNewCondition(index) {
  if (newConditionBlock.value.conditions.length > 1) {
    newConditionBlock.value.conditions.splice(index, 1)
  }
}

function resetNewRule() {
  const defaultVar = availableVariables.value[0] || 'value'
  newSimpleRule.value = {
    conditionType: 'always',
    conditionValue: null,
    conditionVariable: defaultVar,
    conditionProbability: 0.5,
    actionType: 'add',
    actionValue: null,
    actionTargetVariable: defaultVar,
    actionSourceVariable: defaultVar,
    actionMin: 0,
    actionMax: 100
  }
  newConditionBlock.value = {
    logic: 'AND',
    conditions: [
      {
        conditionType: 'always',
        conditionVariable: defaultVar,
        conditionValue: null,
        conditionProbability: 0.5
      }
    ],
    hasElse: false
  }
}

function addRule() {
  if (!isValidNewRule.value) return
  
  if (newRuleType.value === 'simple') {
    const ruleData = {
      nodeType: 'rule',
      conditionType: newSimpleRule.value.conditionType,
      conditionVariable: newSimpleRule.value.conditionVariable,
      actionType: newSimpleRule.value.actionType,
      actionTargetVariable: newSimpleRule.value.actionTargetVariable,
      orderIndex: props.rules.length,
      enabled: true
    }
    
    if (needsConditionValue(newSimpleRule.value.conditionType)) {
      ruleData.conditionValue = newSimpleRule.value.conditionValue
    }
    
    if (newSimpleRule.value.conditionType === 'random_less_than') {
      ruleData.conditionProbability = newSimpleRule.value.conditionProbability
    }
    
    if (needsActionValue(newSimpleRule.value.actionType)) {
      ruleData.actionValue = newSimpleRule.value.actionValue
    }
    
    if (newSimpleRule.value.actionType === 'copy') {
      ruleData.actionSourceVariable = newSimpleRule.value.actionSourceVariable
    }
    
    if (newSimpleRule.value.actionType === 'random_set') {
      ruleData.actionMin = newSimpleRule.value.actionMin
      ruleData.actionMax = newSimpleRule.value.actionMax
    }
    
    emit('add-rule', ruleData)
  } else {
    const conditionBlockData = {
      nodeType: 'condition_block',
      conditionLogic: newConditionBlock.value.logic,
      hasElse: newConditionBlock.value.hasElse,
      conditions: JSON.parse(JSON.stringify(newConditionBlock.value.conditions)),
      orderIndex: props.rules.length,
      enabled: true,
      thenChildren: [],
      elseChildren: []
    }
    
    emit('add-rule', conditionBlockData)
  }
  
  resetNewRule()
}

function handleToggleNode(nodeId) {
  const rule = findNodeById(props.rules, nodeId)
  if (rule) {
    const newEnabled = !rule.enabled
    emit('update-rule', nodeId, { enabled: newEnabled })
  }
}

function handleDeleteNode(nodeId) {
  emit('delete-rule', nodeId)
}

function handleUpdateNode(nodeId, updates) {
  emit('update-rule', nodeId, updates)
}

function handleAddChild(parentId, branchType) {
  const defaultVar = availableVariables.value[0] || 'value'
  const childData = {
    nodeType: 'rule',
    conditionType: 'always',
    conditionVariable: defaultVar,
    actionType: 'add',
    actionTargetVariable: defaultVar,
    parentId: parentId,
    branchType: branchType,
    orderIndex: 0,
    enabled: true
  }
  emit('add-rule', childData)
}

function handleMoveNodeUp(nodeId, index) {
  emit('move-rule-up', nodeId, index)
}

function handleMoveNodeDown(nodeId, index) {
  emit('move-rule-down', nodeId, index)
}

function findNodeById(nodes, id) {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.thenChildren && node.thenChildren.length > 0) {
      const found = findNodeById(node.thenChildren, id)
      if (found) return found
    }
    if (node.elseChildren && node.elseChildren.length > 0) {
      const found = findNodeById(node.elseChildren, id)
      if (found) return found
    }
  }
  return null
}
</script>

<style scoped>
.rule-editor {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
}

.editor-header {
  padding: 16px 20px;
  background: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-primary);
  font-weight: 600;
}

.header-title svg {
  width: 20px;
  height: 20px;
  color: var(--accent-primary);
}

.rule-count {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: var(--text-secondary);
  background: var(--bg-secondary);
  padding: 2px 8px;
  border-radius: 4px;
}

.header-hint {
  font-size: 11px;
  color: var(--text-secondary);
  background: rgba(88, 166, 255, 0.1);
  padding: 4px 10px;
  border-radius: 4px;
  border: 1px solid rgba(88, 166, 255, 0.2);
}

.rule-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  min-height: 100px;
}

.rule-list.list-empty {
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: var(--text-secondary);
}

.empty-state svg {
  width: 48px;
  height: 48px;
  opacity: 0.5;
}

.empty-state p {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.empty-state span {
  font-size: 12px;
}

.add-rule-form {
  padding: 16px;
  background: var(--bg-tertiary);
  border-top: 1px solid var(--border-color);
}

.add-rule-form.disabled {
  opacity: 0.5;
}

.form-header {
  margin-bottom: 12px;
}

.form-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.form-section {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-primary);
}

.section-title .icon {
  font-size: 14px;
}

.form-row {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.form-row:last-child {
  margin-bottom: 0;
}

.form-row.compact {
  gap: 8px;
}

.form-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 120px;
}

.form-group.full-width {
  flex: 0 0 100%;
}

.form-group label {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: 500;
}

.required-mark {
  color: var(--accent-danger);
  margin-left: 2px;
}

.type-selector {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.type-option {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 16px;
  background: var(--bg-secondary);
  border: 2px solid var(--border-color);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
  flex: 1;
  min-width: 180px;
}

.type-option:hover:not(:has(:disabled)) {
  border-color: var(--accent-primary);
}

.type-option.active {
  border-color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.05);
}

.type-option input[type="radio"] {
  margin-right: 8px;
}

.type-option span {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.type-option .type-hint {
  font-size: 11px;
  font-weight: 400;
  color: var(--text-secondary);
}

.conditions-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.condition-item {
  padding: 12px;
  background: var(--bg-primary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
}

.condition-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.logic-label {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 700;
  color: var(--accent-warning);
  background: rgba(210, 153, 34, 0.15);
  padding: 2px 8px;
  border-radius: 4px;
}

.condition-index {
  font-size: 11px;
  color: var(--text-secondary);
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
  border-color: var(--accent-danger);
  color: var(--accent-danger);
}

.btn-icon:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-icon.small {
  width: 24px;
  height: 24px;
}

.btn-icon svg {
  width: 14px;
  height: 14px;
}

.add-condition-btn {
  align-self: flex-start;
  gap: 6px;
  font-size: 12px;
}

.add-condition-btn svg {
  width: 14px;
  height: 14px;
}

.checkbox-group {
  flex-direction: row;
  align-items: center;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 13px;
  color: var(--text-primary);
}

.checkbox-label input[type="checkbox"] {
  width: 16px;
  height: 16px;
}

.range-input-group {
  display: flex;
  align-items: center;
  gap: 4px;
}

.range-input {
  width: 80px;
}

.range-separator {
  font-family: var(--font-mono);
  color: var(--text-secondary);
  font-weight: 600;
}

.add-btn {
  width: 100%;
  gap: 8px;
  margin-top: 8px;
}

.add-btn svg {
  width: 18px;
  height: 18px;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 500;
  border: 1px solid;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  background: transparent;
  color: var(--text-primary);
  border-color: var(--border-color);
}

.btn:hover:not(:disabled) {
  background: var(--bg-tertiary);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-primary {
  background: var(--accent-primary);
  border-color: var(--accent-primary);
  color: var(--bg-primary);
}

.btn-primary:hover:not(:disabled) {
  background: #79c0ff;
  border-color: #79c0ff;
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

.select, .input {
  font-family: var(--font-mono);
  font-size: 13px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  padding: 8px 12px;
  color: var(--text-primary);
  transition: border-color 0.2s ease;
}

.select:focus, .input:focus {
  outline: none;
  border-color: var(--accent-primary);
  box-shadow: 0 0 0 3px rgba(88, 166, 255, 0.1);
}

.select:disabled, .input:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.select {
  cursor: pointer;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='%238b949e' stroke-width='2'%3E%3Cpath d='M6 9l6 6 6-6'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 8px center;
  padding-right: 32px;
}

.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}

.list-enter-from,
.list-leave-to {
  opacity: 0;
  transform: translateX(-20px);
}

.list-leave-active {
  position: absolute;
}

@media (max-width: 768px) {
  .form-row {
    flex-direction: column;
  }
  
  .form-group {
    min-width: auto;
  }
  
  .type-selector {
    flex-direction: column;
  }
  
  .type-option {
    min-width: auto;
  }
}
</style>
