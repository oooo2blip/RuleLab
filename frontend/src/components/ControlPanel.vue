<template>
  <div class="control-panel">
    <div class="panel-header">
      <h3 class="panel-title">执行控制</h3>
    </div>

    <div class="control-section">
      <div class="control-group">
        <div class="group-header">
          <span class="group-label">单次执行</span>
        </div>
        <div class="control-row primary-action">
          <button 
            class="btn btn-primary btn-lg" 
            @click="$emit('start-execution')"
            :disabled="isRunning || isBatchRunning"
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
      </div>

      <div class="control-group">
        <div class="group-header">
          <span class="group-label">批量模拟</span>
          <span class="group-hint">运行 N 次并统计结果</span>
        </div>
        <div class="control-row settings-row">
          <div class="settings-group">
            <label class="settings-label">运行次数</label>
            <input 
              type="number" 
              v-model.number="batchRuns" 
              class="input settings-input"
              :disabled="isBatchRunning"
              min="1"
              max="10000"
            />
          </div>
          <div class="settings-group">
            <label class="settings-label">最大步数</label>
            <input 
              type="number" 
              v-model.number="batchMaxSteps" 
              class="input settings-input"
              :disabled="isBatchRunning"
              min="1"
              max="1000"
            />
          </div>
        </div>
        <div class="control-row batch-action">
          <button 
            class="btn btn-secondary btn-lg" 
            @click="$emit('start-batch-execution', batchRuns, batchMaxSteps)"
            :disabled="isRunning || isBatchRunning"
          >
            <svg v-if="!isBatchRunning" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
              <circle cx="9" cy="7" r="4"/>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
            </svg>
            <svg v-else class="spinner" viewBox="0 0 24 24">
              <circle cx="12" cy="12" r="10" stroke="currentColor" stroke-width="2" fill="none" stroke-dasharray="30 70"/>
            </svg>
            <span>{{ isBatchRunning ? '批量模拟中...' : '运行多次' }}</span>
          </button>
        </div>
      </div>

      <div v-if="batchResults" class="results-section">
        <div class="results-header">
          <span class="results-title">统计结果</span>
          <span class="results-count">{{ batchResults.results?.length || 0 }} 次运行</span>
        </div>
        <div class="results-grid">
          <div class="result-item">
            <span class="result-label">平均值</span>
            <span class="result-value avg">{{ formatNumber(batchResults.statistics?.avg) }}</span>
          </div>
          <div class="result-item">
            <span class="result-label">最大值</span>
            <span class="result-value max">{{ formatNumber(batchResults.statistics?.max) }}</span>
          </div>
          <div class="result-item">
            <span class="result-label">最小值</span>
            <span class="result-value min">{{ formatNumber(batchResults.statistics?.min) }}</span>
          </div>
          <div v-if="batchResults.statistics?.median !== undefined" class="result-item">
            <span class="result-label">中位数</span>
            <span class="result-value median">{{ formatNumber(batchResults.statistics?.median) }}</span>
          </div>
        </div>
        <div v-if="batchResults.mainVariable" class="main-var-info">
          <span class="info-label">统计变量:</span>
          <span class="info-value">{{ batchResults.mainVariable }}</span>
        </div>
      </div>

      <div class="control-row secondary-action">
        <button 
          class="btn btn-outline" 
          @click="$emit('reset-execution')"
          :disabled="isRunning || isBatchRunning"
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
import { ref, computed } from 'vue'

const props = defineProps({
  variables: {
    type: Array,
    default: () => []
  },
  isRunning: {
    type: Boolean,
    default: false
  },
  isBatchRunning: {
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
  },
  batchResults: {
    type: Object,
    default: null
  }
})

defineEmits(['start-execution', 'start-batch-execution', 'reset-execution', 'retry-connection'])

const batchRuns = ref(100)
const batchMaxSteps = ref(50)

function formatNumber(value) {
  if (value === null || value === undefined) return '-'
  if (typeof value === 'number' && Number.isInteger(value)) {
    return value.toString()
  }
  return Number(value).toFixed(2)
}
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
  gap: 16px;
}

.control-group {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.group-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.group-hint {
  font-size: 11px;
  color: var(--text-muted);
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

.settings-row {
  display: flex;
  gap: 12px;
}

.settings-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.settings-label {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: 500;
}

.settings-input {
  width: 100%;
  font-size: 14px;
}

.batch-action {
  justify-content: stretch;
}

.batch-action .btn {
  width: 100%;
}

.btn-secondary {
  background: var(--accent-secondary);
  color: var(--accent-secondary-text);
  border: 1px solid var(--accent-secondary);
}

.btn-secondary:hover:not(:disabled) {
  background: var(--accent-secondary-hover);
  border-color: var(--accent-secondary-hover);
}

.btn-secondary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.results-section {
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 12px;
}

.results-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.results-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-success);
}

.results-count {
  font-size: 11px;
  color: var(--text-secondary);
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.result-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px;
  background: var(--bg-secondary);
  border-radius: 6px;
}

.result-label {
  font-size: 10px;
  color: var(--text-secondary);
  text-transform: uppercase;
}

.result-value {
  font-family: var(--font-mono);
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.result-value.avg {
  color: var(--accent-primary);
}

.result-value.max {
  color: var(--accent-success);
}

.result-value.min {
  color: var(--accent-danger);
}

.result-value.median {
  color: var(--accent-warning);
}

.main-var-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--border-color);
}

.info-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.info-value {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-primary);
}

.secondary-action {
  justify-content: stretch;
}

.secondary-action .btn {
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
