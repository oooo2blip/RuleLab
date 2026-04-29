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
        <span>运行结果</span>
        <span v-if="executionHistory.length > 0" class="round-count">
          {{ executionHistory.length }} 轮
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
        <p>暂无运行记录</p>
        <span>点击"开始运行"按钮执行规则</span>
      </div>

      <div v-else class="history-container">
        <div class="history-summary">
          <div class="summary-item">
            <span class="summary-label">初始值</span>
            <span class="summary-value">{{ initialValue }}</span>
          </div>
          <div class="summary-arrow">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="5" y1="12" x2="19" y2="12"/>
              <polyline points="12 5 19 12 12 19"/>
            </svg>
          </div>
          <div class="summary-item">
            <span class="summary-label">最终值</span>
            <span class="summary-value final">{{ finalValue }}</span>
          </div>
          <div class="summary-arrow">
            <span class="delta" :class="{ positive: delta > 0, negative: delta < 0 }">
              {{ delta > 0 ? '+' : '' }}{{ delta }}
            </span>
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
                'has-change': hasChange(record),
                'no-change': !hasChange(record),
                'is-new': isNewItem(record.roundNumber)
              }"
            >
              <div class="item-round">
                <span class="round-badge">
                  #{{ record.roundNumber }}
                </span>
              </div>
              
              <div class="item-content">
                <div class="value-flow">
                  <span class="value before">{{ record.stateBefore }}</span>
                  <span class="arrow">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <line x1="5" y1="12" x2="19" y2="12"/>
                      <polyline points="12 5 19 12 12 19"/>
                    </svg>
                  </span>
                  <span class="value after" :class="{ changed: hasChange(record) }">
                    {{ record.stateAfter }}
                  </span>
                </div>
                
                <div v-if="hasChange(record)" class="triggered-rules">
                  <span class="rules-label">触发规则:</span>
                  <div class="rule-tags">
                    <span 
                      v-for="ruleId in record.triggeredRuleIds" 
                      :key="ruleId"
                      class="rule-tag"
                    >
                      #{{ ruleId }}
                    </span>
                  </div>
                </div>
                
                <div v-else class="no-change-indicator">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="10"/>
                    <line x1="12" y1="8" x2="12" y2="12"/>
                    <line x1="12" y1="16" x2="12.01" y2="16"/>
                  </svg>
                  无变化，停止执行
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
  isRunning: {
    type: Boolean,
    default: false
  }
})

const historyListRef = ref(null)
const newRoundNumbers = ref(new Set())
const prevHistoryLength = ref(0)

const initialValue = computed(() => {
  if (props.executionHistory.length === 0) return 0
  return props.executionHistory[0].stateBefore
})

const finalValue = computed(() => {
  if (props.executionHistory.length === 0) return 0
  return props.executionHistory[props.executionHistory.length - 1].stateAfter
})

const delta = computed(() => {
  return finalValue.value - initialValue.value
})

function isLatest(index) {
  return index === props.executionHistory.length - 1
}

function hasChange(record) {
  return record.stateBefore !== record.stateAfter
}

function isNewItem(roundNumber) {
  return newRoundNumbers.value.has(roundNumber)
}

watch(() => props.executionHistory.length, (newLength, oldLength) => {
  if (newLength > oldLength) {
    const newRecords = props.executionHistory.slice(oldLength)
    newRecords.forEach(record => {
      newRoundNumbers.value.add(record.roundNumber)
    })
    
    setTimeout(() => {
      newRecords.forEach(record => {
        newRoundNumbers.value.delete(record.roundNumber)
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

.round-count {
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

.history-summary {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 16px 20px;
  background: var(--bg-tertiary);
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.summary-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.summary-label {
  font-size: 11px;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.summary-value {
  font-family: var(--font-mono);
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

.summary-value.final {
  color: var(--accent-success);
}

.summary-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
}

.summary-arrow svg {
  width: 20px;
  height: 20px;
  color: var(--text-secondary);
}

.delta {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 4px;
}

.delta.positive {
  color: var(--accent-success);
  background: rgba(63, 185, 80, 0.1);
}

.delta.negative {
  color: var(--accent-danger);
  background: rgba(248, 81, 73, 0.1);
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

.history-item.has-change {
  border-left: 3px solid var(--accent-success);
}

.history-item.no-change {
  border-left: 3px solid var(--text-secondary);
  opacity: 0.8;
}

.history-item.is-new {
  animation: fadeInSlide 0.6s ease-out;
}

.item-round {
  flex-shrink: 0;
}

.round-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 4px 8px;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  color: var(--accent-primary);
  background: rgba(88, 166, 255, 0.1);
  border: 1px solid rgba(88, 166, 255, 0.3);
  border-radius: 4px;
}

.item-content {
  flex: 1;
  min-width: 0;
}

.value-flow {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.value {
  font-family: var(--font-mono);
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.value.after.changed {
  color: var(--accent-success);
}

.arrow {
  display: flex;
  align-items: center;
  color: var(--text-secondary);
}

.arrow svg {
  width: 16px;
  height: 16px;
}

.triggered-rules {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rules-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.rule-tags {
  display: flex;
  gap: 4px;
}

.rule-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 2px 6px;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 600;
  color: var(--accent-warning);
  background: rgba(210, 153, 34, 0.1);
  border: 1px solid rgba(210, 153, 34, 0.3);
  border-radius: 3px;
}

.no-change-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}

.no-change-indicator svg {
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
