<template>
  <div class="app-container">
    <header class="app-header">
      <div class="header-left">
        <div class="logo">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/>
            <path d="M2 17l10 5 10-5"/>
            <path d="M2 12l10 5 10-5"/>
          </svg>
        </div>
        <div class="title-group">
          <h1 class="app-title">规则实验系统</h1>
          <span class="app-subtitle">Rule Experiment Lab</span>
        </div>
      </div>
      <div class="header-right">
        <div class="status-indicator" :class="{ running: isRunning }">
          <span class="status-dot"></span>
          <span class="status-text">{{ isRunning ? '运行中' : '就绪' }}</span>
        </div>
      </div>
    </header>

    <main class="app-main">
      <div class="main-left">
        <RuleEditor 
          :rules="rules"
          @add-rule="handleAddRule"
          @delete-rule="handleDeleteRule"
          @update-rule="handleUpdateRule"
          :disabled="isRunning"
        />
      </div>

      <div class="main-right">
        <ControlPanel 
          :initial-value="initialValue"
          :is-running="isRunning"
          :current-state="currentState"
          @update-initial-value="handleUpdateInitialValue"
          @start-execution="handleStartExecution"
          @reset-execution="handleResetExecution"
        />
        
        <ResultsDisplay 
          :execution-history="executionHistory"
          :is-running="isRunning"
        />
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import RuleEditor from './components/RuleEditor.vue'
import ControlPanel from './components/ControlPanel.vue'
import ResultsDisplay from './components/ResultsDisplay.vue'
import { 
  getRules, 
  createRule, 
  deleteRule, 
  updateRule,
  startExecution,
  resetExecution,
  getExecutionState
} from './api'

const rules = ref([])
const initialValue = ref(1)
const isRunning = ref(false)
const currentState = ref(1)
const executionHistory = ref([])

let pollInterval = null

const fetchRules = async () => {
  try {
    const response = await getRules()
    rules.value = response.data
  } catch (error) {
    console.error('Failed to fetch rules:', error)
  }
}

const fetchExecutionState = async () => {
  try {
    const response = await getExecutionState()
    const state = response.data
    isRunning.value = state.isRunning
    currentState.value = state.currentState
    executionHistory.value = state.executionHistory
  } catch (error) {
    console.error('Failed to fetch execution state:', error)
  }
}

const handleAddRule = async (rule) => {
  try {
    await createRule(rule)
    await fetchRules()
  } catch (error) {
    console.error('Failed to add rule:', error)
  }
}

const handleDeleteRule = async (id) => {
  try {
    await deleteRule(id)
    await fetchRules()
  } catch (error) {
    console.error('Failed to delete rule:', error)
  }
}

const handleUpdateRule = async (id, rule) => {
  try {
    await updateRule(id, rule)
    await fetchRules()
  } catch (error) {
    console.error('Failed to update rule:', error)
  }
}

const handleUpdateInitialValue = (value) => {
  initialValue.value = value
}

const handleStartExecution = async () => {
  try {
    await startExecution(initialValue.value)
    await fetchExecutionState()
    startPolling()
  } catch (error) {
    console.error('Failed to start execution:', error)
  }
}

const handleResetExecution = async () => {
  try {
    await resetExecution()
    await fetchExecutionState()
    await fetchRules()
    stopPolling()
  } catch (error) {
    console.error('Failed to reset execution:', error)
  }
}

const startPolling = () => {
  if (pollInterval) clearInterval(pollInterval)
  pollInterval = setInterval(async () => {
    await fetchExecutionState()
    if (!isRunning.value) {
      stopPolling()
    }
  }, 500)
}

const stopPolling = () => {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
}

onMounted(async () => {
  await fetchRules()
  await fetchExecutionState()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.app-container {
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 24px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--accent-primary);
}

.logo svg {
  width: 100%;
  height: 100%;
}

.title-group {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.app-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.app-subtitle {
  font-size: 12px;
  color: var(--text-secondary);
  font-family: var(--font-mono);
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
  transition: all 0.3s ease;
}

.status-indicator.running {
  background: rgba(63, 185, 80, 0.1);
  border-color: var(--accent-success);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--text-secondary);
  transition: all 0.3s ease;
}

.status-indicator.running .status-dot {
  background: var(--accent-success);
  animation: pulse 1.5s ease-in-out infinite;
}

.status-text {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
  transition: all 0.3s ease;
}

.status-indicator.running .status-text {
  color: var(--accent-success);
}

.app-main {
  flex: 1;
  display: flex;
  gap: 24px;
  padding: 24px;
  overflow: hidden;
}

.main-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.main-right {
  width: 480px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

@media (max-width: 1200px) {
  .app-main {
    flex-direction: column;
    padding: 16px;
  }

  .main-right {
    width: 100%;
  }
}
</style>
