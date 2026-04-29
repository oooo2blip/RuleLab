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
        <div class="status-indicator" :class="{ running: isRunning, error: hasNetworkError }">
          <span class="status-dot"></span>
          <span class="status-text">{{ statusText }}</span>
        </div>
      </div>
    </header>

    <main class="app-main">
      <div class="main-left">
        <RuleEditor 
          :rules="rules"
          :variables="variables"
          :execution-history="executionHistory"
          @add-rule="handleAddRule"
          @delete-rule="handleDeleteRule"
          @update-rule="handleUpdateRule"
          @move-rule-up="handleMoveRuleUp"
          @move-rule-down="handleMoveRuleDown"
          :disabled="isRunning"
        />
      </div>

      <div class="main-right">
        <div class="right-section controls-section">
          <div class="panel-group">
            <ControlPanel 
              :variables="variables"
              :is-running="isRunning"
              :is-batch-running="isBatchRunning"
              :current-variables="currentVariables"
              :has-network-error="hasNetworkError"
              :batch-results="batchResults"
              @start-execution="handleStartExecution"
              @start-batch-execution="handleStartBatchExecution"
              @reset-execution="handleResetExecution"
              @retry-connection="handleRetryConnection"
            />
          </div>
        </div>

        <div class="right-section variables-section">
          <VariableManager
            :variables="variables"
            :current-variables="currentVariables"
            @add-variable="handleAddVariable"
            @delete-variable="handleDeleteVariable"
            @update-variable="handleUpdateVariable"
            :disabled="isRunning"
          />
        </div>

        <div class="right-section results-section">
          <ResultsDisplay 
            :execution-history="executionHistory"
            :current-variables="currentVariables"
            :is-running="isRunning"
          />
        </div>
      </div>
    </main>

    <Transition name="toast">
      <div v-if="toast.show" class="toast-container" :class="toast.type">
        <div class="toast-icon">
          <svg v-if="toast.type === 'success'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="20 6 9 17 4 12"/>
          </svg>
          <svg v-else-if="toast.type === 'error'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <line x1="15" y1="9" x2="9" y2="15"/>
            <line x1="9" y1="9" x2="15" y2="15"/>
          </svg>
          <svg v-else-if="toast.type === 'warning'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
            <line x1="12" y1="9" x2="12" y2="13"/>
            <line x1="12" y1="17" x2="12.01" y2="17"/>
          </svg>
        </div>
        <span class="toast-message">{{ toast.message }}</span>
      </div>
    </Transition>

    <Transition name="modal">
      <div v-if="networkErrorModal.show" class="modal-overlay" @click="closeNetworkErrorModal">
        <div class="modal-content" @click.stop>
          <div class="modal-header">
            <svg class="modal-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/>
              <line x1="12" y1="8" x2="12" y2="12"/>
              <line x1="12" y1="16" x2="12.01" y2="16"/>
            </svg>
            <h3 class="modal-title">连接失败</h3>
          </div>
          <div class="modal-body">
            <p>无法连接到后端服务器</p>
            <p class="hint">请检查后端服务是否已启动</p>
          </div>
          <div class="modal-actions">
            <button class="btn modal-btn cancel" @click="closeNetworkErrorModal">
              关闭
            </button>
            <button class="btn btn-primary modal-btn retry" @click="handleRetryConnection">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/>
                <path d="M3 3v5h5"/>
              </svg>
              重试连接
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import RuleEditor from './components/RuleEditor.vue'
import ControlPanel from './components/ControlPanel.vue'
import ResultsDisplay from './components/ResultsDisplay.vue'
import VariableManager from './components/VariableManager.vue'
import { 
  getRules, 
  createRule, 
  deleteRule, 
  updateRule,
  moveRuleUp,
  moveRuleDown,
  getVariables,
  createVariable,
  deleteVariable as deleteVariableApi,
  updateVariable as updateVariableApi,
  startExecutionWithVariables,
  resetExecution,
  getExecutionState,
  runBatchSimulation
} from './api'

const rules = ref([])
const variables = ref([])
const isRunning = ref(false)
const isBatchRunning = ref(false)
const currentVariables = ref({})
const executionHistory = ref([])
const batchResults = ref(null)

const hasNetworkError = ref(false)
const networkErrorModal = ref({
  show: false,
  message: ''
})

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let pollInterval = null
let toastTimeout = null

const statusText = computed(() => {
  if (hasNetworkError.value) return '连接失败'
  if (isRunning.value) return '运行中'
  return '就绪'
})

const showToast = (message, type = 'success') => {
  toast.value = {
    show: true,
    message,
    type
  }
  
  if (toastTimeout) {
    clearTimeout(toastTimeout)
  }
  
  toastTimeout = setTimeout(() => {
    toast.value.show = false
  }, 2000)
}

const showNetworkError = (message) => {
  hasNetworkError.value = true
  networkErrorModal.value = {
    show: true,
    message
  }
  showToast('连接失败', 'error')
}

const closeNetworkErrorModal = () => {
  networkErrorModal.value.show = false
}

const fetchRules = async () => {
  try {
    const response = await getRules()
    rules.value = response.data
    hasNetworkError.value = false
    return true
  } catch (error) {
    console.error('Failed to fetch rules:', error)
    return false
  }
}

const fetchVariables = async () => {
  try {
    const response = await getVariables()
    variables.value = response.data
    hasNetworkError.value = false
    return true
  } catch (error) {
    console.error('Failed to fetch variables:', error)
    return false
  }
}

const fetchExecutionState = async () => {
  try {
    const response = await getExecutionState()
    const state = response.data
    
    if (!isRunning.value) {
      isRunning.value = state.isRunning
      currentVariables.value = state.currentVariables || {}
      executionHistory.value = state.executionHistory || []
    } else {
      isRunning.value = state.isRunning
      currentVariables.value = state.currentVariables || {}
      
      const existingRoundNumbers = new Set(executionHistory.value.map(r => r.roundNumber))
      const newRecords = (state.executionHistory || []).filter(r => !existingRoundNumbers.has(r.roundNumber))
      
      if (newRecords.length > 0) {
        executionHistory.value = [...executionHistory.value, ...newRecords]
      }
    }
    
    hasNetworkError.value = false
    return true
  } catch (error) {
    console.error('Failed to fetch execution state:', error)
    return false
  }
}

const handleAddRule = async (rule) => {
  try {
    await createRule(rule)
    await fetchRules()
    showToast('规则添加成功', 'success')
  } catch (error) {
    console.error('Failed to add rule:', error)
    showToast('规则添加失败', 'error')
  }
}

const handleDeleteRule = async (id) => {
  try {
    await deleteRule(id)
    await fetchRules()
    showToast('规则删除成功', 'success')
  } catch (error) {
    console.error('Failed to delete rule:', error)
    showToast('规则删除失败', 'error')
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

const handleMoveRuleUp = async (id) => {
  try {
    await moveRuleUp(id)
    await fetchRules()
  } catch (error) {
    console.error('Failed to move rule up:', error)
  }
}

const handleMoveRuleDown = async (id) => {
  try {
    await moveRuleDown(id)
    await fetchRules()
  } catch (error) {
    console.error('Failed to move rule down:', error)
  }
}

const handleAddVariable = async (variable) => {
  try {
    await createVariable(variable)
    await fetchVariables()
    showToast('变量添加成功', 'success')
  } catch (error) {
    console.error('Failed to add variable:', error)
    if (error.response && error.response.status === 400) {
      showToast('变量名已存在', 'error')
    } else {
      showToast('变量添加失败', 'error')
    }
  }
}

const handleDeleteVariable = async (id) => {
  try {
    await deleteVariableApi(id)
    await fetchVariables()
    await fetchRules()
    showToast('变量删除成功', 'success')
  } catch (error) {
    console.error('Failed to delete variable:', error)
    showToast('变量删除失败（主变量不可删除）', 'error')
  }
}

const handleUpdateVariable = async (id, variable) => {
  try {
    await updateVariableApi(id, variable)
    await fetchVariables()
  } catch (error) {
    console.error('Failed to update variable:', error)
  }
}

const handleStartExecution = async () => {
  if (rules.value.length === 0) {
    showToast('请先添加至少一条规则', 'warning')
    return
  }
  
  const enabledRules = rules.value.filter(r => r.enabled)
  if (enabledRules.length === 0) {
    showToast('请至少启用一条规则', 'warning')
    return
  }
  
  const initialVariables = {}
  for (const variable of variables.value) {
    initialVariables[variable.name] = variable.initialValue != null ? variable.initialValue : 0
  }
  
  isRunning.value = true
  executionHistory.value = []
  currentVariables.value = { ...initialVariables }
  
  startPolling()
  
  try {
    await startExecutionWithVariables(initialVariables, false)
  } catch (error) {
    console.error('Failed to start execution:', error)
    showToast('启动执行失败', 'error')
    isRunning.value = false
    stopPolling()
  }
}

const handleStartBatchExecution = async (runs, maxSteps) => {
  if (rules.value.length === 0) {
    showToast('请先添加至少一条规则', 'warning')
    return
  }
  
  const enabledRules = rules.value.filter(r => r.enabled)
  if (enabledRules.length === 0) {
    showToast('请至少启用一条规则', 'warning')
    return
  }
  
  const initialVariables = {}
  for (const variable of variables.value) {
    initialVariables[variable.name] = variable.initialValue != null ? variable.initialValue : 0
  }
  
  isBatchRunning.value = true
  batchResults.value = null
  
  try {
    const response = await runBatchSimulation({
      runs: runs,
      maxSteps: maxSteps,
      variables: initialVariables
    })
    
    batchResults.value = response.data
    showToast(`批量模拟完成 (${runs} 次)`, 'success')
  } catch (error) {
    console.error('Failed to start batch simulation:', error)
    showToast('批量模拟失败', 'error')
  } finally {
    isBatchRunning.value = false
  }
}

const handleResetExecution = async () => {
  try {
    await resetExecution()
    await fetchExecutionState()
    await fetchRules()
    stopPolling()
    batchResults.value = null
    showToast('重置成功', 'success')
  } catch (error) {
    console.error('Failed to reset execution:', error)
    showToast('重置失败', 'error')
  }
}

const handleRetryConnection = async () => {
  closeNetworkErrorModal()
  
  const rulesSuccess = await fetchRules()
  const varsSuccess = await fetchVariables()
  const stateSuccess = await fetchExecutionState()
  
  if (rulesSuccess && varsSuccess && stateSuccess) {
    hasNetworkError.value = false
    showToast('连接恢复成功', 'success')
  } else {
    showNetworkError('连接失败')
  }
}

const startPolling = () => {
  if (pollInterval) clearInterval(pollInterval)
  pollInterval = setInterval(async () => {
    const success = await fetchExecutionState()
    
    if (!success) {
      hasNetworkError.value = true
    }
    
    if (!isRunning.value) {
      stopPolling()
    }
  }, 300)
}

const stopPolling = () => {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
}

onMounted(async () => {
  const rulesSuccess = await fetchRules()
  const varsSuccess = await fetchVariables()
  const stateSuccess = await fetchExecutionState()
  
  if (!rulesSuccess || !varsSuccess || !stateSuccess) {
    showNetworkError('连接失败')
  }
})

onUnmounted(() => {
  stopPolling()
  if (toastTimeout) {
    clearTimeout(toastTimeout)
  }
})
</script>

<style scoped>
.app-container {
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  position: relative;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 24px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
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

.status-indicator.error {
  background: rgba(248, 81, 73, 0.1);
  border-color: var(--accent-danger);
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

.status-indicator.error .status-dot {
  background: var(--accent-danger);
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

.status-indicator.error .status-text {
  color: var(--accent-danger);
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
  min-height: 0;
}

.main-right {
  width: 420px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 0;
}

.right-section {
  display: flex;
  flex-direction: column;
}

.controls-section {
  flex-shrink: 0;
}

.variables-section {
  flex: 1;
  min-height: 0;
}

.results-section {
  flex: 2;
  min-height: 0;
}

.panel-group {
  width: 100%;
}

.toast-container {
  position: fixed;
  top: 80px;
  right: 24px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  z-index: 1000;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

.toast-container.success {
  background: rgba(63, 185, 80, 0.95);
  color: var(--bg-primary);
}

.toast-container.error {
  background: rgba(248, 81, 73, 0.95);
  color: var(--bg-primary);
}

.toast-container.warning {
  background: rgba(210, 153, 34, 0.95);
  color: var(--bg-primary);
}

.toast-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}

.toast-icon svg {
  width: 20px;
  height: 20px;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.modal-content {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 24px;
  max-width: 400px;
  width: 90%;
}

.modal-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.modal-icon {
  width: 28px;
  height: 28px;
  color: var(--accent-danger);
}

.modal-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.modal-body {
  margin-bottom: 24px;
}

.modal-body p {
  font-size: 14px;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.modal-body .hint {
  font-size: 12px;
  color: var(--text-secondary);
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.modal-btn {
  padding: 10px 20px;
  font-size: 14px;
  font-weight: 500;
}

.modal-btn.cancel {
  background: var(--bg-tertiary);
  border-color: var(--border-color);
}

.modal-btn.retry {
  display: flex;
  align-items: center;
  gap: 8px;
}

.modal-btn.retry svg {
  width: 16px;
  height: 16px;
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.3s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

.modal-enter-active,
.modal-leave-active {
  transition: all 0.3s ease;
}

.modal-enter-from .modal-content,
.modal-leave-to .modal-content {
  opacity: 0;
  transform: scale(0.9);
}

.modal-enter-from .modal-overlay,
.modal-leave-to .modal-overlay {
  opacity: 0;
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
    overflow-y: auto;
  }

  .main-right {
    width: 100%;
  }
}
</style>
