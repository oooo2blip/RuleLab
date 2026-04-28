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
          <span class="label-hint">state 初始数值</span>
        </label>
        <div class="control-input-wrapper">
          <input 
            type="number" 
            v-model.number="localInitialValue"
            class="input"
            :disabled="isRunning"
            @change="handleChange"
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
      </div>

      <div class="control-group">
        <label class="control-label">
          <span>当前状态</span>
          <span class="label-hint">当前 state 值</span>
        </label>
        <div class="current-state-display">
          <div class="state-value" :class="{ changed: hasChanged }">
            {{ currentState }}
          </div>
          <div class="state-badge" v-if="isRunning">
            <span class="badge-dot"></span>
            运行中
          </div>
        </div>
      </div>

      <div class="control-actions">
        <button 
          class="btn btn-primary action-btn start-btn"
          @click="handleStart"
          :disabled="isRunning"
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
import { ref, watch, computed } from 'vue'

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
  }
})

const emit = defineEmits(['update-initial-value', 'start-execution', 'reset-execution'])

const localInitialValue = ref(props.initialValue)
const prevState = ref(props.currentState)

const hasChanged = computed(() => {
  return prevState.value !== props.currentState
})

watch(() => props.initialValue, (newVal) => {
  localInitialValue.value = newVal
})

watch(() => props.currentState, (newVal, oldVal) => {
  prevState.value = oldVal
  if (newVal !== oldVal) {
    setTimeout(() => {
      prevState.value = newVal
    }, 500)
  }
})

function handleChange() {
  emit('update-initial-value', localInitialValue.value)
}

function handleStart() {
  emit('start-execution')
}

function handleReset() {
  emit('reset-execution')
}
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

.current-state-display {
  display: flex;
  align-items: center;
  gap: 12px;
}

.state-value {
  font-family: var(--font-mono);
  font-size: 32px;
  font-weight: 700;
  color: var(--accent-primary);
  transition: all 0.3s ease;
}

.state-value.changed {
  animation: value-change 0.5s ease;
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
  opacity: 0.7;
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

@keyframes value-change {
  0% {
    transform: scale(1);
    color: var(--accent-primary);
  }
  50% {
    transform: scale(1.2);
    color: var(--accent-success);
  }
  100% {
    transform: scale(1);
    color: var(--accent-primary);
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
