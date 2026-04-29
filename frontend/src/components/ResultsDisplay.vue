<template>
  <div class="results-display">
    <div class="display-header">
      <div class="header-left">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
          <polyline points="14 2 14 8 20 8"/>
          <line x1="16" y1="13" x2="8" y2="13"/>
          <line x1="16" y1="17" x2="8" y2="17"/>
          <polyline points="10 9 9 9 8 9"/>
        </svg>
        <span>执行日志</span>
        <span v-if="executionHistory.length > 0" class="step-count">
          {{ executionHistory.length }} 步
        </span>
      </div>
      <div v-if="isRunning" class="running-indicator">
        <span class="indicator-dot"></span>
        <span>执行中...</span>
      </div>
    </div>

    <div class="display-content">
      <div v-if="executionHistory.length === 0" class="empty-history">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/>
          <line x1="12" y1="8" x2="12" y2="12"/>
          <line x1="12" y1="16" x2="12.01" y2="16"/>
        </svg>
        <p>暂无执行记录</p>
        <span>点击"开始运行"按钮执行规则</span>
      </div>

      <div v-else class="history-container">
        <div class="variables-summary">
          <div class="summary-title">变量状态</div>
          <div class="summary-variables">
            <div 
              v-for="(value, name) in currentVariables" 
              :key="name" 
              class="summary-var"
              :class="{ 'is-changing': isVariableChanging(name) }"
            >
              <span class="var-name">{{ name }}</span>
              <span class="var-value" :class="{ 'is-flashing': isVariableFlashing(name) }">
                {{ value }}
              </span>
            </div>
          </div>
        </div>

        <div class="history-list" ref="historyListRef">
          <TransitionGroup name="fade-in">
            <div 
              v-for="(record, index) in executionHistory" 
              :key="record.roundNumber" 
              class="history-item"
              :class="{ 
                'is-latest': isLatest(index),
                'has-changes': hasChanges(record),
                'no-changes': !hasChanges(record),
                'is-new': isNewItem(record.roundNumber)
              }"
            >
              <div class="item-step">
                <span class="step-badge">
                  <svg v-if="record.ruleTriggered && record.variableChanges.length > 0" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <polyline points="20 6 9 17 4 12"/>
                  </svg>
                  <svg v-else-if="record.ruleTriggered" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                  </svg>
                  <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <line x1="18" y1="6" x2="6" y2="18"/>
                    <line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </span>
                <span class="step-number">第 {{ record.roundNumber }} 步</span>
              </div>
              
              <div class="item-content">
                <div v-if="record.triggeredRuleId" class="rule-info">
                  <span class="rule-label">执行规则:</span>
                  <span class="rule-id-badge">#{{ record.triggeredRuleId }}</span>
                  <span v-if="record.conditionVariable" class="condition-var">
                    IF {{ record.conditionVariable }}
                  </span>
                  <span v-if="record.actionTargetVariable" class="action-var">
                    → {{ record.actionTargetVariable }}
                  </span>
                </div>
                
                <div v-if="record.variableChanges && record.variableChanges.length > 0" class="variable-changes">
                  <span class="changes-label">变量变化:</span>
                  <div class="change-list">
                    <div 
                      v-for="change in record.variableChanges" 
                      :key="change.variableName"
                      class="change-item"
                    >
                      <span class="change-var">{{ change.variableName }}</span>
                      <div class="change-flow">
                        <span class="change-before">{{ change.valueBefore }}</span>
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                          <line x1="5" y1="12" x2="19" y2="12"/>
                          <polyline points="12 5 19 12 12 19"/>
                        </svg>
                        <span class="change-after">{{ change.valueAfter }}</span>
                        <span 
                          class="change-delta"
                          :class="{ 
                            positive: change.valueAfter - change.valueBefore > 0,
                            negative: change.valueAfter - change.valueBefore < 0
                          }"
                        >
                          ({{ change.valueAfter - change.valueBefore > 0 ? '+' : '' }}{{ change.valueAfter - change.valueBefore }})
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
                
                <div v-else-if="record.ruleTriggered" class="no-change-indicator">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                  </svg>
                  规则触发，但变量值未变化
                </div>

                <div v-else class="no-trigger-indicator">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <line x1="18" y1="6" x2="6" y2="18"/>
                    <line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                  规则条件不满足，跳过
                </div>
              </div>
              
              <div class="item-status">
                <span v-if="record.completed" class="status-badge completed">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <polyline points="20 6 9 17 4 12"/>
                  </svg>
                </span>
                <span v-else-if="isRunning && isLatest(index)" class="status-badge running">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="10"/>
                  </svg>
                </span>
              </div>
            </div>
          </TransitionGroup>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, nextTick } from 'vue'

const props = defineProps({
  executionHistory: {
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
  isRunning: {
    type: Boolean,
    default: false
  }
})

const historyListRef = ref(null)
const newRoundNumbers = ref(new Set())
const prevHistoryLength = ref(0)
const flashingVariables = ref(new Set())
const changingVariables = ref(new Set())

watch(() => props.executionHistory.length, (newLength, oldLength) => {
  if (newLength > oldLength) {
    const newRecords = props.executionHistory.slice(oldLength)
    newRecords.forEach(record => {
      newRoundNumbers.value.add(record.roundNumber)
      if (record.variableChanges) {
        record.variableChanges.forEach(change => {
          triggerVariableFlash(change.variableName)
          changingVariables.value.add(change.variableName)
        })
      }
    })
    
    setTimeout(() => {
      newRecords.forEach(record => {
        newRoundNumbers.value.delete(record.roundNumber)
        if (record.variableChanges) {
          record.variableChanges.forEach(change => {
            changingVariables.value.delete(change.variableName)
          })
        }
      })
    }, 800)
  }
  prevHistoryLength.value = newLength
})

watch(() => props.executionHistory, async () => {
  await nextTick()
  if (historyListRef.value) {
    historyListRef.value.scrollTop = historyListRef.value.scrollHeight
  }
}, { deep: true })

function isLatest(index) {
  return index === props.executionHistory.length - 1
}

function hasChanges(record) {
  return record.variableChanges && record.variableChanges.length > 0
}

function isNewItem(roundNumber) {
  return newRoundNumbers.value.has(roundNumber)
}

function isVariableFlashing(name) {
  return flashingVariables.value.has(name)
}

function isVariableChanging(name) {
  return changingVariables.value.has(name)
}

function triggerVariableFlash(name) {
  flashingVariables.value.add(name)
  setTimeout(() => {
    flashingVariables.value.delete(name)
  }, 800)
}
</script>

<style scoped>
.results-display {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
  min-height: 0;
}

.display-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-primary);
  font-weight: 600;
  font-size: 14px;
}

.header-left svg {
  width: 20px;
  height: 20px;
  color: var(--accent-primary);
}

.step-count {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: var(--text-secondary);
  background: var(--bg-secondary);
  padding: 2px 8px;
  border-radius: 4px;
}

.running-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px;
  background: rgba(63, 185, 80, 0.1);
  border: 1px solid var(--accent-success);
  border-radius: 4px;
  font-size: 12px;
  color: var(--accent-success);
}

.indicator-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-success);
  animation: pulse 1.5s ease-in-out infinite;
}

.display-content {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.empty-history {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 40px 20px;
  color: var(--text-secondary);
}

.empty-history svg {
  width: 48px;
  height: 48px;
  opacity: 0.5;
}

.empty-history p {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.empty-history span {
  font-size: 12px;
}

.history-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.variables-summary {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px 20px;
  background: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.summary-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.summary-variables {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.summary-var {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  transition: all 0.3s ease;
}

.summary-var.is-changing {
  border-color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.05);
}

.var-name {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 500;
  color: var(--text-secondary);
}

.var-value {
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  transition: all 0.3s ease;
}

.var-value.is-flashing {
  animation: value-flash 0.8s ease;
  color: var(--accent-success);
}

.history-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  scroll-behavior: smooth;
}

.history-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 16px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  margin-bottom: 8px;
  transition: all 0.2s ease;
}

.history-item:last-child {
  margin-bottom: 0;
}

.history-item.is-latest {
  border-color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.05);
}

.history-item.has-changes {
  border-left: 3px solid var(--accent-success);
}

.history-item.no-changes {
  border-left: 3px solid var(--text-secondary);
  opacity: 0.7;
}

.history-item.is-new {
  animation: fadeInSlide 0.6s ease-out;
}

.item-step {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.step-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 50%;
  color: var(--text-secondary);
  transition: all 0.3s ease;
}

.history-item.has-changes .step-badge {
  background: rgba(63, 185, 80, 0.1);
  border-color: var(--accent-success);
  color: var(--accent-success);
}

.history-item.no-changes .step-badge {
  color: var(--text-secondary);
}

.step-badge svg {
  width: 16px;
  height: 16px;
}

.step-number {
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 600;
  color: var(--text-secondary);
}

.item-content {
  flex: 1;
  min-width: 0;
}

.rule-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.rule-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.rule-id-badge {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  background: rgba(88, 166, 255, 0.1);
  border: 1px solid rgba(88, 166, 255, 0.3);
  border-radius: 4px;
  color: var(--accent-primary);
}

.condition-var, .action-var {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--text-secondary);
}

.variable-changes {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.changes-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.change-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.change-item {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 6px 10px;
  background: var(--bg-secondary);
  border-radius: 4px;
}

.change-var {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-primary);
  min-width: 60px;
}

.change-flow {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-mono);
}

.change-before {
  font-size: 13px;
  color: var(--text-secondary);
}

.change-flow svg {
  width: 14px;
  height: 14px;
  color: var(--text-secondary);
}

.change-after {
  font-size: 14px;
  font-weight: 700;
  color: var(--accent-success);
}

.change-delta {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 3px;
  margin-left: 4px;
}

.change-delta.positive {
  color: var(--accent-success);
  background: rgba(63, 185, 80, 0.1);
}

.change-delta.negative {
  color: var(--accent-danger);
  background: rgba(248, 81, 73, 0.1);
}

.no-change-indicator,
.no-trigger-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}

.no-change-indicator svg,
.no-trigger-indicator svg {
  width: 14px;
  height: 14px;
}

.item-status {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.status-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
}

.status-badge.completed {
  color: var(--accent-success);
  background: rgba(63, 185, 80, 0.1);
}

.status-badge.running {
  color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.1);
  animation: pulse-glow 1.5s ease-in-out infinite;
}

.status-badge svg {
  width: 14px;
  height: 14px;
}

.fade-in-enter-active {
  animation: fadeInSlide 0.6s ease-out;
}

.fade-in-leave-active {
  transition: all 0.3s ease;
}

.fade-in-enter-from,
.fade-in-leave-to {
  opacity: 0;
  transform: translateX(-20px);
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
    color: var(--accent-success);
    transform: scale(1);
  }
}

@keyframes fadeInSlide {
  0% {
    opacity: 0;
    transform: translateX(-30px) scale(0.95);
    box-shadow: 0 0 0 0 rgba(88, 166, 255, 0);
  }
  50% {
    opacity: 0.8;
    transform: translateX(5px) scale(1.02);
    box-shadow: 0 0 20px 5px rgba(88, 166, 255, 0.2);
  }
  100% {
    opacity: 1;
    transform: translateX(0) scale(1);
    box-shadow: 0 0 0 0 rgba(88, 166, 255, 0);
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

@keyframes pulse-glow {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(88, 166, 255, 0.4);
  }
  50% {
    box-shadow: 0 0 0 6px rgba(88, 166, 255, 0);
  }
}
</style>
