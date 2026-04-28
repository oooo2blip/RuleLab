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
    </div>

    <div class="rule-list" :class="{ 'list-empty': rules.length === 0 }">
      <TransitionGroup name="list">
        <div 
          v-for="rule in rules" 
          :key="rule.id" 
          class="rule-item"
          :class="{ disabled: !rule.enabled }"
        >
          <div class="rule-header">
            <span class="rule-index">#{{ rule.orderIndex + 1 }}</span>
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
              <span class="section-label">条件</span>
              <div class="rule-expression">
                <select 
                  v-model="rule.conditionType" 
                  class="select condition-select"
                  @change="updateRule(rule)"
                  :disabled="disabled"
                >
                  <option value="always">总是执行</option>
                  <option value="greater_than">value > N</option>
                  <option value="less_than">value < N</option>
                  <option value="even">value % 2 == 0</option>
                </select>
                
                <input 
                  v-if="needsConditionValue(rule.conditionType)"
                  type="number" 
                  v-model.number="rule.conditionValue" 
                  class="input value-input"
                  @change="updateRule(rule)"
                  :disabled="disabled"
                  placeholder="N"
                />
              </div>
            </div>
            
            <div class="rule-arrow">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="5" y1="12" x2="19" y2="12"/>
                <polyline points="12 5 19 12 12 19"/>
              </svg>
            </div>
            
            <div class="rule-section">
              <span class="section-label">行为</span>
              <div class="rule-expression">
                <select 
                  v-model="rule.actionType" 
                  class="select action-select"
                  @change="updateRule(rule)"
                  :disabled="disabled"
                >
                  <option value="add">+ N</option>
                  <option value="subtract">- N</option>
                  <option value="multiply">* N</option>
                </select>
                
                <input 
                  type="number" 
                  v-model.number="rule.actionValue" 
                  class="input value-input"
                  @change="updateRule(rule)"
                  :disabled="disabled"
                  placeholder="N"
                />
              </div>
            </div>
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
          <label>条件类型</label>
          <select 
            v-model="newRule.conditionType" 
            class="select"
            :disabled="disabled"
          >
            <option value="always">总是执行</option>
            <option value="greater_than">value > N</option>
            <option value="less_than">value < N</option>
            <option value="even">value % 2 == 0</option>
          </select>
        </div>

        <div 
          v-if="needsConditionValue(newRule.conditionType)"
          class="form-group"
        >
          <label>条件值 N</label>
          <input 
            type="number" 
            v-model.number="newRule.conditionValue" 
            class="input"
            :disabled="disabled"
            placeholder="输入数值"
          />
        </div>
      </div>

      <div class="form-row">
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
          </select>
        </div>

        <div class="form-group">
          <label>行为值 N</label>
          <input 
            type="number" 
            v-model.number="newRule.actionValue" 
            class="input"
            :disabled="disabled"
            placeholder="输入数值"
          />
        </div>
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
import { ref, computed } from 'vue'

const props = defineProps({
  rules: {
    type: Array,
    default: () => []
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['add-rule', 'delete-rule', 'update-rule'])

const newRule = ref({
  conditionType: 'always',
  conditionValue: 0,
  actionType: 'add',
  actionValue: 1,
  orderIndex: 0,
  enabled: true
})

const isValidNewRule = computed(() => {
  const { conditionType, conditionValue, actionType, actionValue } = newRule.value
  
  if (!actionType) return false
  if (actionValue === undefined || actionValue === null) return false
  
  if (needsConditionValue(conditionType)) {
    if (conditionValue === undefined || conditionValue === null) return false
  }
  
  return true
})

function needsConditionValue(conditionType) {
  return ['greater_than', 'less_than'].includes(conditionType)
}

function addRule() {
  if (!isValidNewRule.value) return
  
  emit('add-rule', {
    conditionType: newRule.value.conditionType,
    conditionValue: needsConditionValue(newRule.value.conditionType) ? newRule.value.conditionValue : null,
    actionType: newRule.value.actionType,
    actionValue: newRule.value.actionValue,
    orderIndex: props.rules.length,
    enabled: true
  })
  
  newRule.value = {
    conditionType: 'always',
    conditionValue: 0,
    actionType: 'add',
    actionValue: 1,
    orderIndex: 0,
    enabled: true
  }
}

function deleteRule(rule) {
  emit('delete-rule', rule.id)
}

function updateRule(rule) {
  emit('update-rule', rule.id, {
    conditionType: rule.conditionType,
    conditionValue: needsConditionValue(rule.conditionType) ? rule.conditionValue : null,
    actionType: rule.actionType,
    actionValue: rule.actionValue,
    enabled: rule.enabled,
    orderIndex: rule.orderIndex
  })
}

function toggleRule(rule) {
  rule.enabled = !rule.enabled
  emit('update-rule', rule.id, {
    enabled: rule.enabled
  })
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
  margin-left: auto;
  font-size: 12px;
  font-weight: 400;
  color: var(--text-secondary);
  background: var(--bg-secondary);
  padding: 2px 8px;
  border-radius: 4px;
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
  transition: all 0.2s ease;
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

.rule-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-color);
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
  align-items: center;
  gap: 16px;
}

.rule-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.section-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.rule-expression {
  display: flex;
  align-items: center;
  gap: 8px;
}

.select, .input {
  font-family: var(--font-mono);
  font-size: 13px;
}

.condition-select, .action-select {
  flex: 1;
}

.value-input {
  width: 100px;
}

.rule-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  padding-top: 20px;
  color: var(--text-secondary);
}

.rule-arrow svg {
  width: 24px;
  height: 24px;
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
}

.form-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: 500;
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
</style>
