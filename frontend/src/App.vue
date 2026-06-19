<template>
  <div class="app-container">
    <header class="app-header">
      <div class="header-left">
        <el-icon :size="24" class="text-cyan-400">
          <Monitor />
        </el-icon>
        <h1 class="app-title">OPC-UA 工业节点浏览与数据采集</h1>
      </div>
      <div class="header-tabs">
        <el-radio-group :model-value="store.currentView" size="default" @update:model-value="handleChange">
          <el-radio-button value="realtime">实时监控</el-radio-button>
          <el-radio-button value="history">历史回放</el-radio-button>
        </el-radio-group>
      </div>
      <div class="header-right">
        <el-badge :value="unackedAlarmCount" :hidden="unackedAlarmCount === 0" class="alarm-badge">
          <el-icon :size="20" class="text-yellow-400">
            <Bell />
          </el-icon>
        </el-badge>
        <span class="time-display">{{ currentTime }}</span>
        <el-tag v-if="store.isConnected" type="success" effect="dark" class="status-tag">
          <span class="status-dot online"></span>在线
        </el-tag>
        <el-tag v-else type="danger" effect="dark" class="status-tag">
          <span class="status-dot offline"></span>离线
        </el-tag>
        <el-button
          v-if="store.currentView === 'realtime'"
          :type="store.isConnected ? 'danger' : 'success'"
          size="small"
          @click="toggleConnection"
        >
          {{ store.isConnected ? '断开' : '连接' }}
        </el-button>
      </div>
    </header>
    <div v-if="store.currentView === 'realtime'" class="app-main">
      <aside class="left-panel">
        <NodeTree />
      </aside>
      <main class="main-content">
        <DataDashboard />
      </main>
    </div>
    <div v-else class="app-main full-width">
      <HistoryPlayback />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Monitor, Bell } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useOpcuaStore } from './store/opcua'
import NodeTree from './components/NodeTree.vue'
import DataDashboard from './components/DataDashboard.vue'
import HistoryPlayback from './components/HistoryPlayback.vue'

const store = useOpcuaStore()
const currentTime = ref('')
const updateTimer = ref<number | null>(null)
const timeTimer = ref<number | null>(null)
const unackedAlarmCount = computed(() => store.alarms.filter(a => !a.acknowledged).length)

function updateTime() {
  const now = new Date()
  currentTime.value = now.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

function toggleConnection() {
  if (store.isConnected) {
    store.disconnect()
    if (updateTimer.value) {
      clearInterval(updateTimer.value)
      updateTimer.value = null
    }
    ElMessage.warning('已断开 OPC-UA 连接')
  } else {
    store.connect()
    startSimulation()
    ElMessage.success('已连接 OPC-UA 服务器')
  }
}

function startSimulation() {
  updateTimer.value = window.setInterval(() => {
    store.simulateDataUpdate()
  }, 1000)
}

function handleChange(view: string) {
  store.setView(view as 'realtime' | 'history')
  if (view === 'history') {
    if (updateTimer.value) {
      clearInterval(updateTimer.value)
      updateTimer.value = null
    }
  } else if (store.isConnected && !updateTimer.value) {
    startSimulation()
  }
  ElMessage.success(view === 'history' ? '已切换到历史回放模式' : '已切换到实时监控模式')
}

onMounted(() => {
  updateTime()
  timeTimer.value = window.setInterval(updateTime, 1000)
  store.connect()
  startSimulation()
})

onUnmounted(() => {
  if (updateTimer.value) clearInterval(updateTimer.value)
  if (timeTimer.value) clearInterval(timeTimer.value)
})
</script>

<style scoped>
.app-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #0f172a;
  overflow: hidden;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  height: 56px;
  background: rgba(15, 23, 42, 0.95);
  border-bottom: 1px solid rgba(71, 85, 105, 0.5);
  flex-shrink: 0;
  gap: 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-tabs {
  flex: 1;
  display: flex;
  justify-content: center;
}

.app-title {
  font-size: 18px;
  font-weight: bold;
  background: linear-gradient(90deg, #06b6d4, #22d3ee);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.alarm-badge :deep(.el-badge__content) {
  margin-right: 0;
  margin-top: 0;
}

.time-display {
  font-size: 13px;
  color: #94a3b8;
  font-family: 'Courier New', monospace;
}

.status-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  padding: 4px 10px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  animation: pulse 2s ease-in-out infinite;
}

.status-dot.online {
  background: #4ade80;
  box-shadow: 0 0 8px rgba(74, 222, 128, 0.6);
}

.status-dot.offline {
  background: #f87171;
  box-shadow: 0 0 8px rgba(248, 113, 113, 0.6);
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.app-main {
  flex: 1;
  display: flex;
  overflow: hidden;
  padding: 16px;
  gap: 16px;
}

.left-panel {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.full-width {
  width: 100% !important;
  padding: 16px !important;
}
</style>
