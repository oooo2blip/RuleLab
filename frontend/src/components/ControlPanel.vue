<template>
  <div class="control-panel">
    <div class="panel-header">
      <h3 class="panel-title">执行控制</h3>
    </div>

    <div class="control-section">
      <div class="control-row primary-action">
        <button 
          class="btn btn-primary btn-lg" 
          @click="$emit('start-execution')"
          :disabled="isRunning"
        >
          <svg v-if="!isRunning" viewBox="0 0 24 24" fill="currentColor">
            <path d="M8 5v14l11-7z"/>
          </svg>
          <svg v-else class="spinner" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="10" stroke="currentColor" stroke-width="2" fill="none" stroke-dasharray="30 70"/>
          </svg>
          <span>{{ isRunning ? '执行中...' : '执行规则' }}</span>
        </button>
      </div>

      <div class="control-row secondary-action">
        <button 
          class="btn btn-outline" 
          @click="$emit('reset-execution')"
          :disabled="isRunning"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
            <path d="M3 3v5h5"/>
          </svg>
          重置
        </button>
      </div>

      <div v-if="hasNetworkError" class="error-section">
        <button 
          class="btn btn-warning"
          @click="$emit('retry-connection')"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
            <line x1="12" y1="9" x2="12" y2="13"/>
            <line x1="12" y1="17" x2="12.01" y2="17"/>
          </svg>
          连接失败 - 重试
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  variables: {
    type: Array,
    default: () => []
  },
  isRunning: {
    type: Boolean,
    default: false
  },
  currentVariables: {
    type: Object,
    default: () => ({})
  },
  hasNetworkError: {
    type: Boolean,
    default: false
  }
})

defineEmits(['start-execution', 'reset-execution', 'retry-connection'])
</script>

<style scoped>
.control-panel {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
}

.panel-header {
  padding: 12px 16px;
  background: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.control-section {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.control-row {
  display: flex;
  align-items: center;
  justify-content: center;
}

.primary-action {
  justify-content: stretch;
}

.primary-action .btn {
  width: 100%;
}

.btn-lg {
  padding: 14px 24px;
  font-size: 15px;
}

.btn-lg svg {
  width: 20px;
  height: 20px;
}

.spinner {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.error-section {
  animation: shake 0.5s ease-in-out;
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-4px); }
  75% { transform: translateX(4px); }
}
</style>
