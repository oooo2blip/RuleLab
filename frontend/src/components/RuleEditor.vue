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
        <span>单轮模式：按顺序执行，每条规则立即更新变量</span>
      </div>
    </div>

    <div class="rule-list" :class="{ 'list-empty': rules.length === 0 }">
      <TransitionGroup name="list">
        <div 
          v-for="(rule, index) in rules" 
          :key="rule.id" 
          class="rule-item"
          :class="{ 
            disabled: !rule.enabled,
            'is-executing': isCurrentlyExecuting(rule.id),
            'triggered': wasTriggered(rule.id)
          }"
        >
          <div class="rule-header">
            <div class="rule-order-controls">
              <button 
                class="btn-icon order-btn" 
                @click="handleMoveUp(rule, index)"
                :disabled="disabled || index === 0"
                title="上移"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline points="18 15 12 9 6 15"/>
                </svg>
              </button>
              <button 
                class="btn-icon order-btn" 
                @click="handleMoveDown(rule, index)"
                :disabled="disabled || index === rules.length - 1"
                title="下移"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline points="6 9 12 15 18 9"/>
                </svg>
              </button>
              <span class="rule-index">#{{ rule.orderIndex + 1 }}</span>
            </div>
            <div class="rule-actions">
              <button 
                class="btn-icon" 
                :class="{ active: rule.enabled }"
                @click="toggleRule(rule)"
                :disabled="disabled"
                :title="rule.enabled ? '禁用规则' : '启用规则'"
              >
                <svg v-if="rule.enabled" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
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
                @click="deleteRule(rule)"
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
            <div class="rule-section">
              <div class="section-header">
                <span class="section-label">条件</span>
                <div class="var-select-wrapper">
                  <span class="var-prefix">IF</span>
                  <select 
                    v-model="rule.conditionVariable" 
                    class="select var-select"
                    @change="updateRule(rule)"
                    :disabled="disabled || rule.conditionType === 'random_less_than'"
                  >
                    <option v-for="v in availableVariables" :key="v" :value="v">
                      {{ v }}
                    </option>
                  </select>
                </div>
              </div>
              <div class="rule-expression">
                <select 
                  v-model="rule.conditionType" 
                  class="select condition-select"
                  @change="updateRule(rule)"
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
                
                <template v-if="needsConditionValue(rule.conditionType)">
                  <input 
                    type="number" 
                    v-model.number="rule.conditionValue" 
                    class="input value-input"
                    :class="{ 'input-error': isConditionValueInvalid(rule) }"
                    @change="updateRule(rule)"
                    @input="onRuleInputChange(rule, 'condition')"
                    :disabled="disabled"
                    placeholder="N"
                  />
                </template>
                
                <template v-if="rule.conditionType === 'random_less_than'">
                  <div class="random-probability-input">
                    <input 
                      type="number" 
                      v-model.number="rule.conditionProbability" 
                      class="input probability-input"
                      :class="{ 'input-error': isProbabilityInvalid(rule) }"
                      @change="updateRule(rule)"
                      @input="onRuleInputChange(rule, 'probability')"
                      :disabled="disabled"
                      placeholder="概率 p"
                      min="0"
                      max="1"
                      step="0.01"
                    />
                    <span class="probability-hint">0.0 ~ 1.0</span>
                  </div>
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
                  <select 
                    v-model="rule.actionTargetVariable" 
                    class="select var-select"
                    @change="updateRule(rule)"
                    :disabled="disabled"
                  >
                    <option v-for="v in availableVariables" :key="v" :value="v">
                      {{ v }}
                    </option>
                  </select>
                </div>
              </div>
              <div class="rule-expression">
                <select 
                  v-model="rule.actionType" 
                  class="select action-select"
                  @change="updateRule(rule)"
                  :disabled="disabled"
                >
                  <option value="add">+ N (加)</option>
                  <option value="subtract">- N (减)</option>
                  <option value="multiply">* N (乘)</option>
                  <option value="divide">/ N (除)</option>
                  <option value="set">= N (赋值)</option>
                  <option value="copy">= [变量]</option>
                  <option value="random_set">= random(a~b) (随机值)</option>
                </select>
                
                <template v-if="needsActionValue(rule.actionType)">
                  <input 
                    type="number" 
                    v-model.number="rule.actionValue" 
                    class="input value-input"
                    :class="{ 'input-error': isActionValueInvalid(rule) }"
                    @change="updateRule(rule)"
                    @input="onRuleInputChange(rule, 'action')"
                    :disabled="disabled"
                    placeholder="N"
                  />
                </template>

                <template v-if="rule.actionType === 'copy'">
                  <select 
                    v-model="rule.actionSourceVariable" 
                    class="select source-select"
                    @change="updateRule(rule)"
                    :disabled="disabled"
                  >
                    <option v-for="v in availableVariables" :key="v" :value="v">
                      {{ v }}
                    </option>
                  </select>
                </template>

                <template v-if="rule.actionType === 'random_set'">
                  <div class="random-range-input">
                    <input 
                      type="number" 
                      v-model.number="rule.actionMin" 
                      class="input range-input"
                      :class="{ 'input-error': isRandomRangeInvalid(rule) }"
                      @change="updateRule(rule)"
                      @input="onRuleInputChange(rule, 'actionMin')"
                      :disabled="disabled"
                      placeholder="min"
                    />
                    <span class="range-separator">~</span>
                    <input 
                      type="number" 
                      v-model.number="rule.actionMax" 
                      class="input range-input"
                      :class="{ 'input-error': isRandomRangeInvalid(rule) }"
                      @change="updateRule(rule)"
                      @input="onRuleInputChange(rule, 'actionMax')"
                      :disabled="disabled"
                      placeholder="max"
                    />
                  </div>
                </template>
              </div>
            </div>
          </div>

          <div v-if="isCurrentlyExecuting(rule.id)" class="execution-indicator">
            <span class="indicator-dot"></span>
            <span>正在执行...</span>
          </div>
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
        <div class="form-group">
          <label>条件变量</label>
          <select 
            v-model="newRule.conditionVariable" 
            class="select"
            :disabled="disabled || newRule.conditionType === 'random_less_than'"
          >
            <option v-for="v in availableVariables" :key="v" :value="v">
              {{ v }}
            </option>
          </select>
        </div>
        <div class="form-group">
          <label>条件类型</label>
          <select 
            v-model="newRule.conditionType" 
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

        <template v-if="needsConditionValue(newRule.conditionType)">
          <div class="form-group">
            <label>条件值 N <span class="required-mark">*</span></label>
            <input 
              type="number" 
              v-model.number="newRule.conditionValue" 
              class="input"
              :class="{ 'input-error': isNewConditionValueInvalid }"
              :disabled="disabled"
              placeholder="输入数值"
            />
          </div>
        </template>

        <template v-if="newRule.conditionType === 'random_less_than'">
          <div class="form-group">
            <label>概率 p <span class="required-mark">*</span></label>
            <input 
              type="number" 
              v-model.number="newRule.conditionProbability" 
              class="input"
              :class="{ 'input-error': isNewProbabilityInvalid }"
              :disabled="disabled"
              placeholder="0.0 ~ 1.0"
              min="0"
              max="1"
              step="0.01"
            />
          </div>
        </template>
      </div>

      <div class="form-row">
        <div class="form-group">
          <label>目标变量</label>
          <select 
            v-model="newRule.actionTargetVariable" 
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
            v-model="newRule.actionType" 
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

        <template v-if="needsActionValue(newRule.actionType)">
          <div class="form-group">
            <label>行为值 N <span class="required-mark">*</span></label>
            <input 
              type="number" 
              v-model.number="newRule.actionValue" 
              class="input"
              :class="{ 'input-error': isNewActionValueInvalid }"
              :disabled="disabled"
              placeholder="输入数值"
            />
          </div>
        </template>

        <template v-if="newRule.actionType === 'copy'">
          <div class="form-group">
            <label>源变量 <span class="required-mark">*</span></label>
            <select 
              v-model="newRule.actionSourceVariable" 
              class="select"
              :disabled="disabled"
            >
              <option v-for="v in availableVariables" :key="v" :value="v">
                {{ v }}
              </option>
            </select>
          </div>
        </template>

        <template v-if="newRule.actionType === 'random_set'">
          <div class="form-group">
            <label>随机范围 <span class="required-mark">*</span></label>
            <div class="range-input-group">
              <input 
                type="number" 
                v-model.number="newRule.actionMin" 
                class="input range-input"
                :class="{ 'input-error': isNewRandomRangeInvalid }"
                :disabled="disabled"
                placeholder="min"
              />
              <span class="range-separator">~</span>
              <input 
                type="number" 
                v-model.number="newRule.actionMax" 
                class="input range-input"
                :class="{ 'input-error': isNewRandomRangeInvalid }"
                :disabled="disabled"
                placeholder="max"
              />
            </div>
          </div>
        </template>
      </div>

      <button 
        class="btn btn-primary add-btn"
        @click="addRule"
        :disabled="disabled || !isValidNewRule"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        添加规则
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'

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

const emit = defineEmits(['add-rule', 'delete-rule', 'update-rule', 'move-rule-up', 'move-rule-down'])

const newRule = ref({
  conditionType: 'always',
  conditionValue: null,
  conditionVariable: 'value',
  conditionProbability: 0.5,
  actionType: 'add',
  actionValue: null,
  actionTargetVariable: 'value',
  actionSourceVariable: 'value',
  actionMin: 0,
  actionMax: 100,
  orderIndex: 0,
  enabled: true
})

const touchedFields = ref(new Map())

const availableVariables = computed(() => {
  if (props.variables && props.variables.length > 0) {
    return props.variables.map(v => v.name)
  }
  return ['value']
})

watch(() => props.variables, (newVars) => {
  if (newVars && newVars.length > 0) {
    const defaultVar = newVars[0].name
    if (!newRule.value.conditionVariable || !availableVariables.value.includes(newRule.value.conditionVariable)) {
      newRule.value.conditionVariable = defaultVar
    }
    if (!newRule.value.actionTargetVariable || !availableVariables.value.includes(newRule.value.actionTargetVariable)) {
      newRule.value.actionTargetVariable = defaultVar
    }
    if (!newRule.value.actionSourceVariable || !availableVariables.value.includes(newRule.value.actionSourceVariable)) {
      newRule.value.actionSourceVariable = defaultVar
    }
  }
}, { immediate: true, deep: true })

const isValidNewRule = computed(() => {
  const { conditionType, conditionValue, conditionProbability, actionType, actionValue, actionMin, actionMax } = newRule.value
  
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
})

const isNewConditionValueInvalid = computed(() => {
  if (!needsConditionValue(newRule.value.conditionType)) return false
  const value = newRule.value.conditionValue
  return value === null || value === undefined || isNaN(value)
})

const isNewProbabilityInvalid = computed(() => {
  if (newRule.value.conditionType !== 'random_less_than') return false
  const p = newRule.value.conditionProbability
  return p === null || p === undefined || isNaN(p) || p < 0 || p > 1
})

const isNewActionValueInvalid = computed(() => {
  if (!needsActionValue(newRule.value.actionType)) return false
  const value = newRule.value.actionValue
  return value === null || value === undefined || isNaN(value)
})

const isNewRandomRangeInvalid = computed(() => {
  if (newRule.value.actionType !== 'random_set') return false
  const min = newRule.value.actionMin
  const max = newRule.value.actionMax
  return (min === null || min === undefined || isNaN(min)) || 
         (max === null || max === undefined || isNaN(max)) || 
         (min > max)
})

function needsConditionValue(conditionType) {
  return ['greater_than', 'less_than', 'equals', 'greater_than_or_equal', 'less_than_or_equal'].includes(conditionType)
}

function needsActionValue(actionType) {
  return ['add', 'subtract', 'multiply', 'divide', 'set'].includes(actionType)
}

function isConditionValueInvalid(rule) {
  if (!needsConditionValue(rule.conditionType)) return false
  const isTouched = touchedFields.value.get(`${rule.id}-condition`)
  if (!isTouched) return false
  const value = rule.conditionValue
  return value === null || value === undefined || isNaN(value)
}

function isProbabilityInvalid(rule) {
  if (rule.conditionType !== 'random_less_than') return false
  const isTouched = touchedFields.value.get(`${rule.id}-probability`)
  if (!isTouched) return false
  const p = rule.conditionProbability
  return p === null || p === undefined || isNaN(p) || p < 0 || p > 1
}

function isActionValueInvalid(rule) {
  if (!needsActionValue(rule.actionType)) return false
  const isTouched = touchedFields.value.get(`${rule.id}-action`)
  if (!isTouched) return false
  const value = rule.actionValue
  return value === null || value === undefined || isNaN(value)
}

function isRandomRangeInvalid(rule) {
  if (rule.actionType !== 'random_set') return false
  const isTouched = touchedFields.value.get(`${rule.id}-randomRange`)
  if (!isTouched) return false
  const min = rule.actionMin
  const max = rule.actionMax
  return (min === null || min === undefined || isNaN(min)) || 
         (max === null || max === undefined || isNaN(max)) || 
         (min > max)
}

function onRuleInputChange(rule, field) {
  if (field === 'actionMin' || field === 'actionMax') {
    touchedFields.value.set(`${rule.id}-randomRange`, true)
  } else {
    touchedFields.value.set(`${rule.id}-${field}`, true)
  }
}

function isCurrentlyExecuting(ruleId) {
  if (props.executionHistory.length === 0) return false
  const latest = props.executionHistory[props.executionHistory.length - 1]
  return latest.triggeredRuleId === ruleId && !latest.completed
}

function wasTriggered(ruleId) {
  return props.executionHistory.some(r => r.triggeredRuleId === ruleId && r.ruleTriggered)
}

function addRule() {
  if (!isValidNewRule.value) return
  
  const ruleData = {
    conditionType: newRule.value.conditionType,
    conditionVariable: newRule.value.conditionVariable || 'value',
    actionType: newRule.value.actionType,
    actionTargetVariable: newRule.value.actionTargetVariable || 'value',
    orderIndex: props.rules.length,
    enabled: true
  }
  
  if (needsConditionValue(newRule.value.conditionType)) {
    ruleData.conditionValue = newRule.value.conditionValue
  }
  
  if (newRule.value.conditionType === 'random_less_than') {
    ruleData.conditionProbability = newRule.value.conditionProbability
  }
  
  if (needsActionValue(newRule.value.actionType)) {
    ruleData.actionValue = newRule.value.actionValue
  }
  
  if (newRule.value.actionType === 'copy') {
    ruleData.actionSourceVariable = newRule.value.actionSourceVariable
  }
  
  if (newRule.value.actionType === 'random_set') {
    ruleData.actionMin = newRule.value.actionMin
    ruleData.actionMax = newRule.value.actionMax
  }
  
  emit('add-rule', ruleData)
  
  newRule.value = {
    conditionType: 'always',
    conditionValue: null,
    conditionVariable: availableVariables.value[0] || 'value',
    conditionProbability: 0.5,
    actionType: 'add',
    actionValue: null,
    actionTargetVariable: availableVariables.value[0] || 'value',
    actionSourceVariable: availableVariables.value[0] || 'value',
    actionMin: 0,
    actionMax: 100,
    orderIndex: 0,
    enabled: true
  }
}

function deleteRule(rule) {
  emit('delete-rule', rule.id)
}

function updateRule(rule) {
  const updates = {
    conditionType: rule.conditionType,
    conditionVariable: rule.conditionVariable,
    actionType: rule.actionType,
    actionTargetVariable: rule.actionTargetVariable,
    enabled: rule.enabled,
    orderIndex: rule.orderIndex
  }
  
  if (needsConditionValue(rule.conditionType)) {
    updates.conditionValue = rule.conditionValue
  }
  
  if (rule.conditionType === 'random_less_than') {
    updates.conditionProbability = rule.conditionProbability
  }
  
  if (needsActionValue(rule.actionType)) {
    updates.actionValue = rule.actionValue
  }
  
  if (rule.actionType === 'copy') {
    updates.actionSourceVariable = rule.actionSourceVariable
  }
  
  if (rule.actionType === 'random_set') {
    updates.actionMin = rule.actionMin
    updates.actionMax = rule.actionMax
  }
  
  emit('update-rule', rule.id, updates)
}

function toggleRule(rule) {
  rule.enabled = !rule.enabled
  emit('update-rule', rule.id, {
    enabled: rule.enabled
  })
}

function handleMoveUp(rule, index) {
  if (index === 0) return
  emit('move-rule-up', rule.id, index)
}

function handleMoveDown(rule, index) {
  if (index === props.rules.length - 1) return
  emit('move-rule-down', rule.id, index)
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

.rule-item {
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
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

.rule-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 250px;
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

.var-select {
  max-width: 120px;
  font-size: 12px !important;
}

.source-select {
  max-width: 120px;
}

.rule-expression {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.select, .input {
  font-family: var(--font-mono);
  font-size: 13px;
}

.condition-select, .action-select {
  flex: 1;
  min-width: 140px;
}

.value-input {
  width: 100px;
  transition: all 0.2s ease;
}

.input-error {
  border-color: var(--accent-danger) !important;
  background: rgba(248, 81, 73, 0.05) !important;
}

.input-error:focus {
  border-color: var(--accent-danger) !important;
  box-shadow: 0 0 0 3px rgba(248, 81, 73, 0.1) !important;
}

.field-error {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--accent-danger);
  white-space: nowrap;
}

.field-error.inline {
  margin-top: 4px;
}

.field-error svg {
  width: 14px;
  height: 14px;
  flex-shrink: 0;
}

.random-probability-input {
  display: flex;
  align-items: center;
  gap: 6px;
}

.probability-input {
  width: 80px;
}

.probability-hint {
  font-size: 11px;
  color: var(--text-secondary);
}

.random-range-input {
  display: flex;
  align-items: center;
  gap: 4px;
}

.range-input {
  width: 70px;
}

.range-separator {
  font-family: var(--font-mono);
  color: var(--text-secondary);
  font-weight: 600;
}

.range-input-group {
  display: flex;
  align-items: center;
  gap: 4px;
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

.form-row {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.form-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 120px;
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

.add-btn {
  width: 100%;
  gap: 8px;
  margin-top: 8px;
}

.add-btn svg {
  width: 18px;
  height: 18px;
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

.error-fade-enter-active,
.error-fade-leave-active {
  transition: all 0.2s ease;
}

.error-fade-enter-from,
.error-fade-leave-to {
  opacity: 0;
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

@media (max-width: 768px) {
  .rule-content {
    flex-direction: column;
    align-items: stretch;
  }
  
  .rule-arrow {
    padding-top: 0;
    transform: rotate(90deg);
  }
  
  .rule-section {
    min-width: auto;
  }
  
  .form-row {
    flex-direction: column;
  }
  
  .form-group {
    min-width: auto;
  }
}
</style>
