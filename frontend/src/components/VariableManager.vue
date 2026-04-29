<template>
  <div class="variable-manager">
    <div class="manager-header">
      <div class="header-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M4 7V4h16v3"/>
          <path d="M9 20h6"/>
          <path d="M12 4v16"/>
        </svg>
        <span>变量管理</span>
        <span class="var-count">{{ variables.length }} 个变量</span>
      </div>
    </div>

    <div class="variable-list" :class="{ 'list-empty': variables.length === 0 }">
      <TransitionGroup name="list">
        <div 
          v-for="variable in variables" 
          :key="variable.id" 
          class="variable-item"
          :class="{ 'is-primary': variable.isPrimary, 'is-flashing': isFlashing(variable.name) }"
        >
          <div class="variable-header">
            <span class="var-badge" :class="{ primary: variable.isPrimary }">
              <svg v-if="variable.isPrimary" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
              </svg>
              <span v-else>{{ variable.orderIndex + 1 }}</span>
            </span>
            <span class="var-name">{{ variable.name }}</span>
            <div class="variable-actions">
              <button 
                v-if="!variable.isPrimary"
                class="btn-icon delete" 
                @click="handleDelete(variable)"
                :disabled="disabled"
                title="删除变量"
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
          
          <div class="variable-content">
            <div class="var-input-group">
              <label>初始值</label>
              <div class="input-wrapper">
                <input 
                  type="number" 
                  v-model.number="variable.initialValue"
                  class="input value-input"
                  @change="handleUpdate(variable)"
                  :disabled="disabled"
                  placeholder="0"
                />
              </div>
            </div>
            <div class="var-input-group">
              <label>当前值</label>
              <div class="current-value">
                <span class="value" :class="{ changed: isValueChanged(variable) }">
                  {{ getCurrentValue(variable.name) }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </TransitionGroup>

      <div v-if="variables.length === 0" class="empty-state">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M4 7V4h16v3"/>
          <path d="M9 20h6"/>
          <path d="M12 4v16"/>
        </svg>
        <p>暂无变量</p>
        <span>点击下方按钮添加第一个变量</span>
      </div>
    </div>

    <div class="add-var-form" :class="{ disabled: disabled }">
      <div class="form-header">
        <span class="form-title">添加新变量</span>
      </div>
      
      <div class="form-row">
        <div class="form-group">
          <label>变量名</label>
          <input 
            type="text" 
            v-model="newVariable.name"
            class="input"
            :class="{ 'input-error': isNameInvalid }"
            :disabled="disabled"
            placeholder="输入变量名"
          />
          <Transition name="error-fade">
            <div v-if="isNameInvalid" class="field-error inline">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <circle cx="12" cy="12" r="10"/>
                <line x1="12" y1="8" x2="12" y2="12"/>
                <line x1="12" y1="16" x2="12.01" y2="16"/>
              </svg>
              <span>{{ nameError }}</span>
            </div>
          </Transition>
        </div>

        <div class="form-group">
          <label>初始值</label>
          <input 
            type="number" 
            v-model.number="newVariable.initialValue"
            class="input"
            :disabled="disabled"
            placeholder="0"
          />
        </div>
      </div>

      <button 
        class="btn btn-primary add-btn"
        @click="handleAdd"
        :disabled="disabled || !isValidNewVariable"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        添加变量
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'

const props = defineProps({
  variables: {
    type: Array,
    default: () => []
  },
  currentVariables: {
    type: Object,
    default: () => ({})
  },
  variablesBefore: {
    type: Object,
    default: () => ({})
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['add-variable', 'delete-variable', 'update-variable'])

const newVariable = ref({
  name: '',
  initialValue: 0
})

const flashingVars = ref(new Set())

watch(() => props.currentVariables, (newVars, oldVars) => {
  if (!oldVars) return
  for (const [name, value] of Object.entries(newVars)) {
    if (oldVars[name] !== undefined && oldVars[name] !== value) {
      triggerFlash(name)
    }
  }
}, { deep: true })

const isValidNewVariable = computed(() => {
  const { name, initialValue } = newVariable.value
  if (!name || name.trim() === '') return false
  if (!/^[a-zA-Z_][a-zA-Z0-9_]*$/.test(name.trim())) return false
  const exists = props.variables.some(v => v.name === name.trim())
  if (exists) return false
  return true
})

const isNameInvalid = computed(() => {
  const name = newVariable.value.name
  if (!name || name.trim() === '') return false
  if (!/^[a-zA-Z_][a-zA-Z0-9_]*$/.test(name.trim())) return true
  const exists = props.variables.some(v => v.name === name.trim())
  if (exists) return true
  return false
})

const nameError = computed(() => {
  const name = newVariable.value.name
  if (!/^[a-zA-Z_][a-zA-Z0-9_]*$/.test(name.trim())) {
    return '变量名必须以字母或下划线开头'
  }
  const exists = props.variables.some(v => v.name === name.trim())
  if (exists) return '变量名已存在'
  return ''
})

function getCurrentValue(name) {
  if (props.currentVariables && props.currentVariables[name] !== undefined) {
    return props.currentVariables[name]
  }
  const variable = props.variables.find(v => v.name === name)
  return variable ? variable.initialValue : 0
}

function isValueChanged(variable) {
  if (!props.currentVariables || Object.keys(props.currentVariables).length === 0) {
    return false
  }
  const current = getCurrentValue(variable.name)
  return current !== variable.initialValue
}

function isFlashing(name) {
  return flashingVars.value.has(name)
}

function triggerFlash(name) {
  flashingVars.value.add(name)
  setTimeout(() => {
    flashingVars.value.delete(name)
  }, 800)
}

function handleAdd() {
  if (!isValidNewVariable.value) return
  
  emit('add-variable', {
    name: newVariable.value.name.trim(),
    initialValue: newVariable.value.initialValue || 0
  })
  
  newVariable.value = {
    name: '',
    initialValue: 0
  }
}

function handleDelete(variable) {
  emit('delete-variable', variable.id)
}

function handleUpdate(variable) {
  emit('update-variable', variable.id, {
    initialValue: variable.initialValue
  })
}
</script>

<style scoped>
.variable-manager {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  height: 100%;
}

.manager-header {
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

.var-count {
  margin-left: auto;
  font-size: 12px;
  font-weight: 400;
  color: var(--text-secondary);
  background: var(--bg-secondary);
  padding: 2px 8px;
  border-radius: 4px;
}

.variable-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  min-height: 100px;
}

.variable-list.list-empty {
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

.variable-item {
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
  transition: all 0.2s ease;
}

.variable-item:last-child {
  margin-bottom: 0;
}

.variable-item.is-primary {
  border-left: 3px solid var(--accent-primary);
}

.variable-item.is-flashing .value {
  animation: value-flash 0.8s ease;
}

.variable-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-color);
}

.var-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  color: var(--text-secondary);
}

.var-badge.primary {
  background: rgba(88, 166, 255, 0.1);
  border-color: var(--accent-primary);
  color: var(--accent-primary);
}

.var-badge svg {
  width: 14px;
  height: 14px;
}

.var-name {
  flex: 1;
  margin-left: 12px;
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.variable-actions {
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

.btn-icon.delete:hover:not(:disabled) {
  color: var(--accent-danger);
  border-color: var(--accent-danger);
}

.btn-icon svg {
  width: 16px;
  height: 16px;
}

.variable-content {
  display: flex;
  gap: 16px;
}

.var-input-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.var-input-group label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
}

.input-wrapper {
  display: flex;
  align-items: center;
}

.value-input {
  font-family: var(--font-mono);
}

.current-value {
  display: flex;
  align-items: center;
  min-height: 38px;
  padding: 8px 12px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
}

.current-value .value {
  font-family: var(--font-mono);
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
  transition: all 0.3s ease;
}

.current-value .value.changed {
  color: var(--accent-primary);
}

.add-var-form {
  padding: 16px;
  background: var(--bg-tertiary);
  border-top: 1px solid var(--border-color);
}

.add-var-form.disabled {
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
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: 500;
}

.input-error {
  border-color: var(--accent-danger) !important;
  background: rgba(248, 81, 73, 0.05) !important;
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

@keyframes value-flash {
  0% {
    color: var(--text-primary);
    transform: scale(1);
  }
  50% {
    color: var(--accent-success);
    transform: scale(1.2);
  }
  100% {
    color: var(--accent-primary);
    transform: scale(1);
  }
}
</style>
