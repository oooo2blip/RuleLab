<template>
  <div class="control-panel">
    <div class="panel-header">
      <div class="header-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/>
          <polygon points="10 8 16 12 10 16 10 8"/>
        </svg>
        <span>控制面板</span>
      </div>
    </div>

    <div class="panel-content">
      <div class="control-group">
        <label class="control-label">
          <span>初始值</span>
          <span class="label-hint">state 初始数值 (范围: -1000 ~ 1000)</span>
        </label>
        <div class="control-input-wrapper">
          <input 
            type="number" 
            v-model.number="localInitialValue"
            class="input"
            :class="{ 'input-error': hasInitialValueError }"
            :disabled="isRunning"
            @input="validateInitialValue"
            @change="handleInitialValueChange"
            min="-1000"
            max="1000"
          />
          <div class="input-suffix">
            <svg v-if="isRunning" class="running-icon animate-pulse-glow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="5"/>
              <path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/>
            </svg>
          </div>
        </div>
        <Transition name="error-fade">
          <div v-if="hasInitialValueError" class="error-message">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/>
              <line x1="12" y1="8" x2="12" y2="12"/>
              <line x1="12" y1="16" x2="12.01" y2="16"/>
            </svg>
            <span>初始值必须在 -1000 ~ 1000 范围内</span>
          </div>
        </Transition>
      </div>

      <div class="control-group">
        <label class="control-label">
          <span>当前状态</span>
          <span class="label-hint">当前 state 值</span>
        </label>
        <div class="current-state-display">
          <div 
            class="state-value" 
            :class="{ 
              'value-changed': hasChanged,
              'value-flash': isFlashing
            }"
            @animationend="onAnimationEnd"
          >
            {{ currentState }}
          </div>
          <div class="state-badge" v-if="isRunning">
            <span class="badge-dot"></span>
            运行中
          </div>
          <div v-if="hasNetworkError" class="state-badge error">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/>
              <line x1="15" y1="9" x2="9" y2="15"/>
              <line x1="9" y1="9" x2="15" y2="15"/>
            </svg>
            连接失败
          </div>
        </div>
      </div>

      <div class="control-actions">
        <button 
          class="btn btn-primary action-btn start-btn"
          :class="{ 'btn-loading': isRunning }"
          @click="handleStart"
          :disabled="isRunning || hasInitialValueError"
        >
          <svg v-if="!isRunning" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="5 3 19 12 5 21 5 3"/>
          </svg>
          <svg v-else class="animate-pulse-glow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
          </svg>
          <span>{{ isRunning ? '运行中...' : '开始运行' }}</span>
        </button>

        <button 
          v-if="hasNetworkError"
          class="btn action-btn retry-btn"
          @click="handleRetry"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
            <path d="M3 3v5h5"/>
          </svg>
          <span>重试连接</span>
        </button>
        <button 
          v-else
          class="btn action-btn reset-btn"
          @click="handleReset"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
            <path d="M3 3v5h5"/>
          </svg>
          <span>重置</span>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, computed, nextTick } from 'vue'

const props = defineProps({
  initialValue: {
    type: Number,
    default: 1
  },
  isRunning: {
    type: Boolean,
    default: false
  },
  currentState: {
    type: Number,
    default: 1
  },
  hasNetworkError: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update-initial-value', 'start-execution', 'reset-execution', 'retry-connection'])

const localInitialValue = ref(props.initialValue)
const prevState = ref(props.currentState)
const hasInitialValueError = ref(false)
const isFlashing = ref(false)
const animationCount = ref(0)

const hasChanged = computed(() => {
  return prevState.value !== props.currentState
})

watch(() => props.initialValue, (newVal) => {
  localInitialValue.value = newVal
  validateInitialValue()
})

watch(() => props.currentState, (newVal, oldVal) => {
  prevState.value = oldVal
  if (newVal !== oldVal) {
    triggerFlashAnimation()
    setTimeout(() => {
      prevState.value = newVal
    }, 1600)
  }
})

function validateInitialValue() {
  const value = localInitialValue.value
  if (value === null || value === undefined || isNaN(value)) {
    hasInitialValueError.value = true
  } else if (value < -1000 || value > 1000) {
    hasInitialValueError.value = true
  } else {
    hasInitialValueError.value = false
  }
}

function handleInitialValueChange() {
  if (!hasInitialValueError.value) {
    emit('update-initial-value', localInitialValue.value)
  }
}

function triggerFlashAnimation() {
  animationCount.value = 0
  isFlashing.value = false
  nextTick(() => {
    isFlashing.value = true
  })
}

function onAnimationEnd() {
  animationCount.value++
  if (animationCount.value < 2) {
    isFlashing.value = false
    nextTick(() => {
      isFlashing.value = true
    })
  }
}

function handleStart() {
  if (hasInitialValueError.value) return
  emit('start-execution')
}

function handleReset() {
  emit('reset-execution')
}

function handleRetry() {
  emit('retry-connection')
}

validateInitialValue()
</script>

<style scoped>
.control-panel {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
}

.panel-header {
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
  font-size: 14px;
}

.header-title svg {
  width: 20px;
  height: 20px;
  color: var(--accent-primary);
}

.panel-content {
  padding: 20px;
}

.control-group {
  margin-bottom: 20px;
}

.control-label {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-bottom: 8px;
}

.control-label span:first-child {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.label-hint {
  font-size: 11px;
  color: var(--text-secondary);
}

.control-input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.control-input-wrapper .input {
  width: 100%;
  padding-right: 40px;
  font-family: var(--font-mono);
  font-size: 16px;
  font-weight: 600;
  transition: all 0.2s ease;
}

.control-input-wrapper .input-error {
  border-color: var(--accent-danger);
  background: rgba(248, 81, 73, 0.05);
}

.control-input-wrapper .input-error:focus {
  border-color: var(--accent-danger);
  box-shadow: 0 0 0 3px rgba(248, 81, 73, 0.1);
}

.input-suffix {
  position: absolute;
  right: 12px;
  display: flex;
  align-items: center;
}

.running-icon {
  width: 16px;
  height: 16px;
  color: var(--accent-success);
}

.error-message {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  padding: 8px 12px;
  background: rgba(248, 81, 73, 0.1);
  border: 1px solid var(--accent-danger);
  border-radius: 4px;
}

.error-message svg {
  width: 16px;
  height: 16px;
  color: var(--accent-danger);
  flex-shrink: 0;
}

.error-message span {
  font-size: 12px;
  color: var(--accent-danger);
}

.current-state-display {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.state-value {
  font-family: var(--font-mono);
  font-size: 32px;
  font-weight: 700;
  color: var(--accent-primary);
  transition: all 0.3s ease;
}

.state-value.value-changed {
  animation: value-change 0.8s ease;
}

.state-value.value-flash {
  animation: color-flash 0.8s ease;
}

.state-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background: rgba(63, 185, 80, 0.1);
  border: 1px solid var(--accent-success);
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--accent-success);
}

.state-badge.error {
  background: rgba(248, 81, 73, 0.1);
  border-color: var(--accent-danger);
  color: var(--accent-danger);
}

.state-badge.error svg {
  width: 14px;
  height: 14px;
}

.badge-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-success);
  animation: pulse 1.5s ease-in-out infinite;
}

.control-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 16px;
  font-weight: 600;
  font-size: 14px;
}

.action-btn svg {
  width: 18px;
  height: 18px;
}

.start-btn {
  flex: 2;
}

.start-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.start-btn.btn-loading {
  background: rgba(63, 185, 80, 0.8);
  border-color: var(--accent-success);
}

.reset-btn {
  background: var(--bg-tertiary);
  border-color: var(--border-color);
  color: var(--text-primary);
}

.reset-btn:hover:not(:disabled) {
  background: var(--border-color);
  border-color: var(--text-secondary);
}

.retry-btn {
  background: var(--accent-warning);
  border-color: var(--accent-warning);
  color: var(--bg-primary);
}

.retry-btn:hover:not(:disabled) {
  background: #e3b341;
  border-color: #e3b341;
}

@keyframes value-change {
  0% {
    transform: scale(1);
    color: var(--accent-primary);
  }
  50% {
    transform: scale(1.3);
    color: var(--accent-success);
  }
  100% {
    transform: scale(1);
    color: var(--accent-primary);
  }
}

@keyframes color-flash {
  0% {
    color: var(--accent-primary);
    transform: scale(1);
  }
  25% {
    color: var(--accent-success);
    transform: scale(1.3);
  }
  50% {
    color: var(--accent-primary);
    transform: scale(1.15);
  }
  75% {
    color: var(--accent-success);
    transform: scale(1.3);
  }
  100% {
    color: var(--accent-primary);
    transform: scale(1);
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

.error-fade-enter-active,
.error-fade-leave-active {
  transition: all 0.3s ease;
}

.error-fade-enter-from,
.error-fade-leave-to {
  opacity: 0;
  transform: translateY(-5px);
}
</style>
