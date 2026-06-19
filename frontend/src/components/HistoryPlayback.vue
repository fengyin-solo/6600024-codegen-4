<template>
  <div class="history-playback">
    <!-- 顶部控制栏 -->
    <div class="control-header">
      <div class="header-left">
        <h3 class="section-title">
          <el-icon class="text-cyan-400"><Clock /></el-icon>
          历史数据回放
        </h3>
        <el-tag size="small" type="info">
          {{ formatTimeRange(store.historyStartTime, store.historyEndTime) }}
        </el-tag>
      </div>
      <div class="header-actions">
        <el-button
          type="primary"
          size="small"
          :loading="store.isLoadingHistory"
          @click="store.loadHistoryData()"
        >
          <el-icon><Refresh /></el-icon>
          加载数据
        </el-button>
      </div>
    </div>

    <!-- 查询参数区 -->
    <div class="query-panel">
      <div class="query-row">
        <div class="query-item">
          <label class="query-label">时间范围</label>
          <el-radio-group v-model="store.timeRangePreset" size="small" @change="handlePresetChange">
            <el-radio-button value="1h">1小时</el-radio-button>
            <el-radio-button value="6h">6小时</el-radio-button>
            <el-radio-button value="12h">12小时</el-radio-button>
            <el-radio-button value="24h">24小时</el-radio-button>
            <el-radio-button value="7d">7天</el-radio-button>
            <el-radio-button value="custom">自定义</el-radio-button>
          </el-radio-group>
        </div>

        <div class="query-item" v-if="store.timeRangePreset === 'custom'">
          <label class="query-label">起始时间</label>
          <el-date-picker
            v-model="startDate"
            type="datetime"
            size="small"
            placeholder="选择起始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="x"
            @change="handleDateChange"
          />
        </div>

        <div class="query-item" v-if="store.timeRangePreset === 'custom'">
          <label class="query-label">结束时间</label>
          <el-date-picker
            v-model="endDate"
            type="datetime"
            size="small"
            placeholder="选择结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="x"
            @change="handleDateChange"
          />
        </div>

        <div class="query-item">
          <label class="query-label">采样间隔</label>
          <el-select v-model="store.historyInterval" size="small" style="width: 120px">
            <el-option label="10秒" :value="10" />
            <el-option label="30秒" :value="30" />
            <el-option label="1分钟" :value="60" />
            <el-option label="5分钟" :value="300" />
            <el-option label="15分钟" :value="900" />
            <el-option label="1小时" :value="3600" />
          </el-select>
        </div>
      </div>

      <div class="query-row">
        <div class="query-item query-nodes">
          <label class="query-label">选择节点</label>
          <div class="node-checkboxes">
            <el-checkbox
              v-for="node in variableNodes"
              :key="node.id"
              :model-value="store.selectedHistoryNodes.includes(node.id)"
              @change="store.toggleHistoryNode(node.id)"
              size="small"
            >
              <span class="node-checkbox-label">
                <span
                  class="color-dot"
                  :style="{ background: getNodeColor(node.id) }"
                ></span>
                {{ node.name }}
              </span>
            </el-checkbox>
          </div>
        </div>

        <div class="query-item">
          <label class="query-label">事件级别</label>
          <div class="severity-checkboxes">
            <el-checkbox
              v-for="sev in severities"
              :key="sev.value"
              :model-value="store.eventSeverityFilter.includes(sev.value)"
              @change="handleSeverityChange"
              size="small"
            >
              <el-tag :type="sev.type" size="small" effect="dark">{{ sev.label }}</el-tag>
            </el-checkbox>
          </div>
        </div>
      </div>
    </div>

    <!-- 数据概览 -->
    <div v-if="store.historySummary" class="summary-cards">
      <div class="summary-card">
        <div class="summary-label">事件总数</div>
        <div class="summary-value">{{ store.historySummary.totalEvents }}</div>
      </div>
      <div class="summary-card summary-critical">
        <div class="summary-label">严重告警</div>
        <div class="summary-value">{{ store.historySummary.severityCounts.Critical || 0 }}</div>
      </div>
      <div class="summary-card summary-high">
        <div class="summary-label">高级告警</div>
        <div class="summary-value">{{ store.historySummary.severityCounts.High || 0 }}</div>
      </div>
      <div class="summary-card summary-medium">
        <div class="summary-label">中级告警</div>
        <div class="summary-value">{{ store.historySummary.severityCounts.Medium || 0 }}</div>
      </div>
      <div class="summary-card summary-info">
        <div class="summary-label">信息事件</div>
        <div class="summary-value">{{ store.historySummary.severityCounts.Info || 0 }}</div>
      </div>
      <div class="summary-card">
        <div class="summary-label">影响节点</div>
        <div class="summary-value">{{ store.historySummary.affectedNodes }}</div>
      </div>
    </div>

    <!-- 主内容区 -->
    <div class="main-content">
      <!-- 左侧：曲线图 -->
      <div class="charts-area">
        <div v-if="store.selectedHistoryNodes.length === 0" class="no-selection">
          <el-empty description="请选择要查看的节点" :image-size="80" />
        </div>

        <div v-else-if="store.historyData.size === 0 && !store.isLoadingHistory" class="no-data">
          <el-empty description="点击「加载数据」按钮查询历史数据" :image-size="80" />
        </div>

        <el-skeleton v-else-if="store.isLoadingHistory" :rows="8" animated />

        <div v-else class="history-charts">
          <div
            v-for="nodeId in store.selectedHistoryNodes"
            :key="nodeId"
            class="history-chart-card"
          >
            <div class="chart-header">
              <div class="chart-title">
                <span
                  class="color-dot"
                  :style="{ background: getNodeColor(nodeId) }"
                ></span>
                {{ getNodeName(nodeId) }}
                <span class="chart-unit">({{ getNodeUnit(nodeId) }})</span>
              </div>
              <div class="current-value" v-if="getCurrentPlaybackValue(nodeId) !== null">
                当前值:
                <span class="value-text" :style="{ color: getNodeColor(nodeId) }">
                  {{ formatValue(getCurrentPlaybackValue(nodeId)?.value) }}
                </span>
                <span class="quality-tag" :class="getQualityClass(getCurrentPlaybackValue(nodeId)?.quality)">
                  {{ getCurrentPlaybackValue(nodeId)?.quality }}
                </span>
              </div>
            </div>
            <v-chart
              :option="buildHistoryChartOption(nodeId)"
              autoresize
              class="history-chart"
            />
          </div>
        </div>
      </div>

      <!-- 右侧：事件时间轴 -->
      <div class="events-area">
        <div class="events-header">
          <h4 class="text-lg font-bold text-yellow-400">
            <el-icon><Warning /></el-icon>
            关键事件时间轴
          </h4>
          <el-tag size="small" type="info">
            {{ store.filteredHistoryEvents.length }} 条事件
          </el-tag>
        </div>

        <div class="events-timeline">
          <el-timeline v-if="store.filteredHistoryEvents.length > 0">
            <el-timeline-item
              v-for="event in store.filteredHistoryEvents.slice(0, 50)"
              :key="event.id"
              :timestamp="formatDateTime(event.timestamp)"
              :type="getEventTimelineType(event.severity)"
              :hollow="event.eventType === 'info'"
            >
              <div
                class="event-item"
                :class="{ 'event-current': isCurrentEvent(event) }"
                @click="jumpToEvent(event)"
              >
                <div class="event-header">
                  <el-tag
                    :type="getSeverityType(event.severity)"
                    size="small"
                    effect="dark"
                  >
                    {{ getSeverityLabel(event.severity) }}
                  </el-tag>
                  <span class="event-time">{{ formatTime(event.timestamp) }}</span>
                </div>
                <div class="event-body">
                  <span class="event-node">{{ event.nodeName }}</span>
                  <p class="event-message">{{ event.message }}</p>
                </div>
                <div class="event-footer">
                  <el-tag v-if="event.threshold !== undefined" size="small" type="warning">
                    阈值: {{ event.threshold }}
                  </el-tag>
                  <el-tag v-if="event.value !== undefined" size="small" type="info">
                    实际值: {{ formatValue(event.value) }}
                  </el-tag>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>

          <div v-else class="no-events">
            <el-empty description="暂无事件数据" :image-size="60" />
          </div>
        </div>
      </div>
    </div>

    <!-- 底部回放控制栏 -->
    <div class="playback-controls">
      <div class="playback-left">
        <el-button-group>
          <el-button
            size="small"
            @click="store.resetPlayback()"
            title="重置"
          >
            <el-icon><RefreshLeft /></el-icon>
          </el-button>
          <el-button
            size="small"
            :type="store.playbackState.isPlaying ? 'danger' : 'primary'"
            @click="store.togglePlayback()"
            title="播放/暂停"
          >
            <el-icon v-if="!store.playbackState.isPlaying"><VideoPlay /></el-icon>
            <el-icon v-else><VideoPause /></el-icon>
          </el-button>
          <el-button
            size="small"
            @click="stepBackward"
            title="后退"
          >
            <el-icon><DArrowLeft /></el-icon>
          </el-button>
          <el-button
            size="small"
            @click="stepForward"
            title="前进"
          >
            <el-icon><DArrowRight /></el-icon>
          </el-button>
        </el-button-group>

        <div class="speed-control">
          <span class="speed-label">速度:</span>
          <el-radio-group v-model="store.playbackState.speed" size="small" @change="handleSpeedChange">
            <el-radio-button :value="0.5">0.5x</el-radio-button>
            <el-radio-button :value="1">1x</el-radio-button>
            <el-radio-button :value="2">2x</el-radio-button>
            <el-radio-button :value="5">5x</el-radio-button>
            <el-radio-button :value="10">10x</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <div class="playback-center">
        <div class="time-display">
          <span class="time-current">{{ formatDateTime(store.playbackState.currentTime) }}</span>
          <span class="time-separator">/</span>
          <span class="time-total">{{ formatDateTime(store.playbackState.endTime) }}</span>
        </div>

        <el-slider
          v-model="store.playbackState.currentTime"
          :min="store.playbackState.startTime"
          :max="store.playbackState.endTime"
          :step="60"
          :show-tooltip="false"
          class="playback-slider"
          @change="handleSliderChange"
        >
          <template #default="{ value }">
            <div class="slider-tooltip">{{ formatDateTime(value) }}</div>
          </template>
        </el-slider>

        <div class="timeline-markers">
          <div
            v-for="event in timelineMarkers"
            :key="event.id"
            class="timeline-marker"
            :class="`marker-${event.severity.toLowerCase()}`"
            :style="{ left: getMarkerPosition(event) + '%' }"
            :title="event.message"
            @click="jumpToEvent(event)"
          ></div>
        </div>
      </div>

      <div class="playback-right">
        <div class="progress-info">
          <span>进度: {{ getProgressPercent() }}%</span>
          <span v-if="store.currentPlaybackEvents.length > 0" class="current-events-badge">
            <el-badge :value="store.currentPlaybackEvents.length" :max="99" type="warning" />
            当前事件
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, ScatterChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, TitleComponent, MarkLineComponent, MarkPointComponent } from 'echarts/components'
import { ElMessage } from 'element-plus'
import {
  Clock, Refresh, Warning, RefreshLeft,
  VideoPlay, VideoPause, DArrowLeft, DArrowRight
} from '@element-plus/icons-vue'
import { useOpcuaStore } from '../store/opcua'
import type { HistoryEvent } from '../types'

use([CanvasRenderer, LineChart, ScatterChart, GridComponent, TooltipComponent, TitleComponent, MarkLineComponent, MarkPointComponent])

const store = useOpcuaStore()

const startDate = ref<number>(store.historyStartTime * 1000)
const endDate = ref<number>(store.historyEndTime * 1000)

const nodeColors: Record<string, string> = {
  temp_sensor: '#67c23a',
  pressure_transmitter: '#06b6d4',
  flow_meter: '#60a5fa',
  valve_position: '#a78bfa',
  motor_speed: '#34d399',
  pump_status: '#f59e0b'
}

const severities = [
  { value: 'Critical', label: '严重', type: 'danger' },
  { value: 'High', label: '高', type: 'danger' },
  { value: 'Medium', label: '中', type: 'warning' },
  { value: 'Low', label: '低', type: 'info' },
  { value: 'Info', label: '信息', type: 'info' }
]

const variableNodes = computed(() => {
  try {
    if (!store || typeof store.getAllVariableNodes !== 'function') return []
    return store.getAllVariableNodes() || []
  } catch (e) {
    console.warn('getAllVariableNodes error:', e)
    return []
  }
})

const timelineMarkers = computed(() => {
  try {
    const events = store.filteredHistoryEvents || []
    return events.filter(e =>
      e && (e.severity === 'Critical' || e.severity === 'High')
    )
  } catch (e) {
    return []
  }
})

function getNodeColor(nodeId: string): string {
  return nodeColors[nodeId] || '#888'
}

function getNodeName(nodeId: string): string {
  try {
    const node = store.findNodeById && store.findNodeById(nodeId)
    return node?.name || nodeId
  } catch (e) {
    return nodeId
  }
}

function getNodeUnit(nodeId: string): string {
  try {
    const node = store.findNodeById && store.findNodeById(nodeId)
    return node?.unit || ''
  } catch (e) {
    return ''
  }
}

function getCurrentPlaybackValue(nodeId: string) {
  try {
    return store.currentPlaybackData && store.currentPlaybackData.get(nodeId)
  } catch (e) {
    return null
  }
}

function formatValue(value: any): string {
  if (value === null || value === undefined) return '-'
  if (typeof value === 'number') {
    if (isNaN(value)) return '-'
    return value.toFixed(2)
  }
  if (typeof value === 'boolean') {
    return value ? 'True' : 'False'
  }
  return String(value)
}

function formatTime(timestamp: number): string {
  if (!timestamp || isNaN(timestamp)) return '--:--:--'
  try {
    return new Date(timestamp * 1000).toLocaleTimeString('zh-CN', { hour12: false })
  } catch (e) {
    return '--:--:--'
  }
}

function formatDateTime(timestamp: number): string {
  if (!timestamp || isNaN(timestamp)) return '----/--/-- --:--:--'
  try {
    return new Date(timestamp * 1000).toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false
    })
  } catch (e) {
    return '----/--/-- --:--:--'
  }
}

function formatTimeRange(start: number, end: number): string {
  if (!start || !end) return '未知范围'
  const hours = Math.round((end - start) / 3600)
  if (isNaN(hours)) return '未知范围'
  if (hours < 0) return '未知范围'
  if (hours < 24) return `${hours}小时`
  return `${Math.round(hours / 24)}天`
}

function getQualityClass(quality?: string): string {
  if (!quality) return 'quality-uncertain'
  if (quality === 'Good') return 'quality-good'
  if (quality === 'Bad') return 'quality-bad'
  return 'quality-uncertain'
}

function getSeverityType(severity: string): string {
  if (!severity) return 'info'
  switch (severity) {
    case 'Critical': return 'danger'
    case 'High': return 'danger'
    case 'Medium': return 'warning'
    case 'Low': return 'info'
    case 'Info': return 'info'
    default: return 'info'
  }
}

function getSeverityLabel(severity: string): string {
  if (!severity) return '未知'
  switch (severity) {
    case 'Critical': return '严重'
    case 'High': return '高'
    case 'Medium': return '中'
    case 'Low': return '低'
    case 'Info': return '信息'
    default: return severity
  }
}

function getEventTimelineType(severity: string): string {
  if (!severity) return 'primary'
  switch (severity) {
    case 'Critical': return 'danger'
    case 'High': return 'danger'
    case 'Medium': return 'warning'
    case 'Low': return 'primary'
    case 'Info': return 'success'
    default: return 'primary'
  }
}

function isCurrentEvent(event: HistoryEvent): boolean {
  try {
    if (!event || !event.timestamp || !store.playbackState) return false
    return Math.abs(event.timestamp - store.playbackState.currentTime) < 120
  } catch (e) {
    return false
  }
}

function handlePresetChange(preset: string) {
  if (store.setTimeRangePreset) {
    store.setTimeRangePreset(preset as any)
  }
}

function handleDateChange() {
  if (startDate.value && endDate.value && store.setCustomTimeRange) {
    store.setCustomTimeRange(startDate.value / 1000, endDate.value / 1000)
  }
}

function handleSeverityChange() {
  const checked = severities
    .filter(s => (store.eventSeverityFilter || []).includes(s.value))
    .map(s => s.value)
  if (store.setEventSeverityFilter) {
    store.setEventSeverityFilter(checked)
  }
}

function handleSpeedChange(speed: number) {
  if (store.setPlaybackSpeed) {
    store.setPlaybackSpeed(speed)
  }
}

function handleSliderChange(value: number) {
  if (store.seekPlayback) {
    store.seekPlayback(value)
  }
}

function stepForward() {
  if (store.seekPlayback && store.playbackState) {
    store.seekPlayback(store.playbackState.currentTime + 300)
  }
}

function stepBackward() {
  if (store.seekPlayback && store.playbackState) {
    store.seekPlayback(store.playbackState.currentTime - 300)
  }
}

function jumpToEvent(event: HistoryEvent) {
  try {
    if (!event || !event.timestamp) return
    if (store.seekPlayback) {
      store.seekPlayback(event.timestamp)
    }
    if (store.playbackState && !store.playbackState.isPlaying && store.startPlayback) {
      store.startPlayback()
    }
  } catch (e) {
    console.warn('jumpToEvent error:', e)
  }
}

function getMarkerPosition(event: HistoryEvent): number {
  try {
    if (!event || !event.timestamp || !store.playbackState) return 0
    const range = store.playbackState.endTime - store.playbackState.startTime
    if (range === 0 || isNaN(range)) return 0
    const pos = ((event.timestamp - store.playbackState.startTime) / range) * 100
    return Math.max(0, Math.min(100, isNaN(pos) ? 0 : pos))
  } catch (e) {
    return 0
  }
}

function getProgressPercent(): number {
  try {
    if (!store.playbackState) return 0
    const range = store.playbackState.endTime - store.playbackState.startTime
    if (range === 0 || isNaN(range)) return 0
    const pct = Math.round(
      ((store.playbackState.currentTime - store.playbackState.startTime) / range) * 100
    )
    return Math.max(0, Math.min(100, isNaN(pct) ? 0 : pct))
  } catch (e) {
    return 0
  }
}

function buildHistoryChartOption(nodeId: string) {
  try {
    const rawData = store.historyData.get(nodeId) || []
    const chartData = rawData
      .filter((p: any) => p && p.timestamp && p.value !== undefined && p.value !== null)
      .map((p: any) => {
        const v = typeof p.value === 'boolean' ? (p.value ? 1 : 0) : Number(p.value)
        return [p.timestamp * 1000, isNaN(v) ? 0 : v]
      })
    const color = getNodeColor(nodeId)
    const unit = getNodeUnit(nodeId)
    const nodeName = getNodeName(nodeId)

    const events = (store.filteredHistoryEvents || []).filter((e: any) => e && e.nodeId === nodeId)
    const markPoints: any[] = []
    events.slice(0, 10).forEach((e: any) => {
      if (e && e.timestamp && e.value !== undefined) {
        try {
          markPoints.push({
            name: e.message || 'event',
            coord: [e.timestamp * 1000, Number(e.value) || 0],
            value: e.severity === 'Critical' ? '!!' : '!',
            itemStyle: {
              color: e.severity === 'Critical' ? '#ef4444' : e.severity === 'High' ? '#f97316' : '#eab308'
            }
          })
        } catch (_) { /* skip invalid point */ }
      }
    })

    const pb = store.playbackState || { startTime: 0, endTime: 0, currentTime: 0 }
    const currentTime = pb.currentTime * 1000
    let currentPoint: any = null
    if (rawData.length > 0) {
      currentPoint = rawData.reduce((prev: any, curr: any) =>
        Math.abs(curr.timestamp - pb.currentTime) < Math.abs(prev.timestamp - pb.currentTime) ? curr : prev
      )
    }

    const scatterSeries: any = currentPoint && currentPoint.value !== undefined ? {
      type: 'scatter',
      data: [[currentTime, typeof currentPoint.value === 'boolean' ? (currentPoint.value ? 1 : 0) : Number(currentPoint.value)]],
      symbolSize: 12,
      itemStyle: { color: '#fff', borderColor: color, borderWidth: 3 }
    } : { type: 'scatter', data: [] }

    return {
      tooltip: {
        trigger: 'axis' as const,
        formatter: (params: any) => {
          if (!params || !params.length || !params[0] || !params[0].value) return ''
          const p = params[0]
          const time = new Date(p.value[0])
          return `<div style="font-size:12px;">
            <div>${time.toLocaleString('zh-CN', { hour12: false })}</div>
            <div style="color: ${color}; font-weight: bold; margin-top:4px;">
              ${nodeName}: ${p.value[1]} ${unit}
            </div>
          </div>`
        }
      },
      grid: { left: 50, right: 20, top: 10, bottom: 30 },
      xAxis: {
        type: 'time' as const,
        axisLabel: { color: '#999', formatter: '{HH}:{mm}' },
        axisLine: { lineStyle: { color: '#444' } },
        min: pb.startTime * 1000,
        max: pb.endTime * 1000
      },
      yAxis: {
        type: 'value' as const,
        axisLabel: { color: '#999' },
        splitLine: { lineStyle: { color: '#333' } }
      },
      series: [
        {
          type: 'line',
          data: chartData,
          smooth: true,
          lineStyle: { color, width: 2 },
          areaStyle: {
            color: {
              type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: color + '40' },
                { offset: 1, color: color + '05' }
              ]
            }
          },
          symbol: 'none',
          markLine: {
            silent: true,
            symbol: 'none',
            lineStyle: { color: '#ffffff', width: 2, type: 'dashed' as const },
            data: [{ xAxis: currentTime }],
            label: {
              formatter: '当前',
              color: '#fff',
              backgroundColor: '#333',
              padding: [2, 6],
              borderRadius: 4
            }
          },
          markPoint: {
            symbol: 'pin',
            symbolSize: 30,
            data: markPoints
          }
        },
        scatterSeries
      ]
    }
  } catch (e) {
    console.error('buildHistoryChartOption error:', e)
    return {
      grid: { left: 50, right: 20, top: 10, bottom: 30 },
      xAxis: { type: 'time' as const, data: [] },
      yAxis: { type: 'value' as const },
      series: [{ type: 'line', data: [] }]
    }
  }
}

watch(
  () => store.playbackState?.currentTime,
  () => {},
  { deep: false }
)
</script>

<style scoped>
.history-playback {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 12px;
  gap: 12px;
  background: #0f172a;
}

.control-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: rgba(30, 41, 59, 0.8);
  border-radius: 8px;
  border: 1px solid rgba(71, 85, 105, 0.5);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #22d3ee;
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.query-panel {
  background: rgba(30, 41, 59, 0.8);
  border-radius: 8px;
  border: 1px solid rgba(71, 85, 105, 0.5);
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.query-row {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  align-items: center;
}

.query-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.query-label {
  font-size: 13px;
  color: #94a3b8;
  white-space: nowrap;
}

.query-nodes {
  flex: 1;
  min-width: 300px;
}

.node-checkboxes {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.node-checkbox-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.color-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}

.severity-checkboxes {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.summary-cards {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
}

.summary-card {
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(71, 85, 105, 0.5);
  border-radius: 8px;
  padding: 12px;
  text-align: center;
}

.summary-critical { border-left: 3px solid #ef4444; }
.summary-high { border-left: 3px solid #f97316; }
.summary-medium { border-left: 3px solid #eab308; }
.summary-info { border-left: 3px solid #3b82f6; }

.summary-label {
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 4px;
}

.summary-value {
  font-size: 24px;
  font-weight: bold;
  color: #e2e8f0;
  font-family: 'Courier New', monospace;
}

.main-content {
  flex: 1;
  display: flex;
  gap: 12px;
  min-height: 0;
}

.charts-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;
  min-width: 0;
}

.history-charts {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.history-chart-card {
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(71, 85, 105, 0.5);
  border-radius: 8px;
  padding: 12px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.chart-unit {
  color: #64748b;
  font-weight: normal;
  font-size: 12px;
}

.current-value {
  font-size: 12px;
  color: #94a3b8;
  display: flex;
  align-items: center;
  gap: 8px;
}

.value-text {
  font-size: 16px;
  font-weight: bold;
  font-family: 'Courier New', monospace;
}

.quality-tag {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  color: #fff;
}

.quality-good { background: #67c23a; }
.quality-bad { background: #f56c6c; }
.quality-uncertain { background: #e6a23c; }

.history-chart {
  height: 180px;
  width: 100%;
}

.events-area {
  width: 340px;
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(71, 85, 105, 0.5);
  border-radius: 8px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.events-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.events-header h4 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
}

.events-timeline {
  flex: 1;
  overflow-y: auto;
  padding-right: 8px;
}

.event-item {
  background: rgba(15, 23, 42, 0.6);
  border-radius: 6px;
  padding: 8px 10px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.event-item:hover {
  background: rgba(6, 182, 212, 0.1);
  border-color: rgba(6, 182, 212, 0.3);
}

.event-current {
  border-color: #eab308;
  background: rgba(234, 179, 8, 0.1);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(234, 179, 8, 0.4); }
  50% { box-shadow: 0 0 0 4px rgba(234, 179, 8, 0); }
}

.event-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.event-time {
  font-size: 11px;
  color: #64748b;
  font-family: monospace;
}

.event-body {
  margin-bottom: 6px;
}

.event-node {
  font-size: 11px;
  color: #94a3b8;
  font-weight: 500;
}

.event-message {
  font-size: 12px;
  color: #cbd5e1;
  margin: 2px 0 0 0;
  line-height: 1.4;
}

.event-footer {
  display: flex;
  gap: 6px;
}

.no-selection,
.no-data,
.no-events {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.playback-controls {
  background: rgba(30, 41, 59, 0.95);
  border: 1px solid rgba(71, 85, 105, 0.5);
  border-radius: 8px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  gap: 20px;
}

.playback-left {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-shrink: 0;
}

.speed-control {
  display: flex;
  align-items: center;
  gap: 8px;
}

.speed-label {
  font-size: 12px;
  color: #94a3b8;
}

.playback-center {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.time-display {
  text-align: center;
  font-size: 13px;
  color: #e2e8f0;
  font-family: 'Courier New', monospace;
  margin-bottom: 4px;
}

.time-current {
  color: #22d3ee;
  font-weight: bold;
}

.time-separator {
  margin: 0 8px;
  color: #64748b;
}

.time-total {
  color: #64748b;
}

.playback-slider {
  margin: 0;
}

.slider-tooltip {
  background: #1e293b;
  color: #e2e8f0;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-family: monospace;
  white-space: nowrap;
}

.timeline-markers {
  position: relative;
  height: 6px;
  margin-top: -2px;
}

.timeline-marker {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  top: -1px;
  cursor: pointer;
  transform: translateX(-50%);
  z-index: 10;
}

.marker-critical { background: #ef4444; box-shadow: 0 0 4px #ef4444; }
.marker-high { background: #f97316; box-shadow: 0 0 4px #f97316; }
.marker-medium { background: #eab308; }
.marker-low { background: #3b82f6; }
.marker-info { background: #22c55e; }

.playback-right {
  flex-shrink: 0;
}

.progress-info {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #94a3b8;
}

.current-events-badge {
  display: flex;
  align-items: center;
  gap: 6px;
}

:deep(.el-timeline-item__timestamp) {
  color: #64748b !important;
  font-size: 11px !important;
}

:deep(.el-slider__runway) {
  background-color: #334155 !important;
}

:deep(.el-slider__bar) {
  background-color: #06b6d4 !important;
}

:deep(.el-slider__button) {
  border-color: #06b6d4 !important;
  width: 14px !important;
  height: 14px !important;
}

@media (max-width: 1400px) {
  .summary-cards {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 1024px) {
  .main-content {
    flex-direction: column;
  }
  .events-area {
    width: 100%;
    max-height: 300px;
  }
  .playback-controls {
    flex-direction: column;
    gap: 12px;
  }
  .playback-left,
  .playback-center,
  .playback-right {
    width: 100%;
  }
}
</style>
