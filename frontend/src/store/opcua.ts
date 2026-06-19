import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type {
  OPCUANode,
  DataValue,
  AlarmEvent,
  SubscriptionConfig,
  HistoryDataPoint,
  HistoryEvent,
  HistorySummary,
  PlaybackState,
  TimeRangePreset
} from '../types'

export const useOpcuaStore = defineStore('opcua', () => {
  // 状态
  const nodeTree = ref<OPCUANode[]>([])
  const selectedNode = ref<OPCUANode | null>(null)
  const subscriptions = ref<Map<string, SubscriptionConfig>>(new Map())
  const alarms = ref<AlarmEvent[]>([])
  const realTimeData = ref<Map<string, DataValue>>(new Map())
  const isConnected = ref(false)
  const dataHistory = ref<Map<string, Array<{ timestamp: number; value: number }>>>(new Map())

  // 历史数据回放状态
  const historyData = ref<Map<string, HistoryDataPoint[]>>(new Map())
  const historyEvents = ref<HistoryEvent[]>([])
  const historySummary = ref<HistorySummary | null>(null)
  const isLoadingHistory = ref(false)
  const currentView = ref<'realtime' | 'history'>('realtime')
  const timeRangePreset = ref<TimeRangePreset>('24h')
  const historyStartTime = ref<number>(Date.now() / 1000 - 24 * 3600)
  const historyEndTime = ref<number>(Date.now() / 1000)
  const historyInterval = ref<number>(60)
  const selectedHistoryNodes = ref<string[]>(['temp_sensor', 'pressure_transmitter'])
  const eventSeverityFilter = ref<string[]>(['Critical', 'High', 'Medium', 'Low', 'Info'])

  // 回放控制状态
  const playbackState = ref<PlaybackState>({
    isPlaying: false,
    currentTime: Date.now() / 1000 - 24 * 3600,
    startTime: Date.now() / 1000 - 24 * 3600,
    endTime: Date.now() / 1000,
    speed: 1,
    selectedNodeIds: ['temp_sensor', 'pressure_transmitter'],
    showEvents: true,
    showDataPoints: true
  })

  const playbackTimer = ref<number | null>(null)

  // 初始化模拟节点树
  function initNodeTree() {
    nodeTree.value = [
      {
        id: 'server',
        name: 'Server',
        nodeId: 'ns=0;i=2253',
        type: 'Object',
        description: 'OPC-UA 服务器根节点',
        children: [
          {
            id: 'objects',
            name: 'Objects',
            nodeId: 'ns=0;i=85',
            type: 'Object',
            description: '对象文件夹',
            children: [
              {
                id: 'plc_area1',
                name: 'PLC_Area1',
                nodeId: 'ns=2;i=1001',
                type: 'Object',
                description: '1号生产区域 PLC',
                children: [
                  {
                    id: 'temp_sensor',
                    name: 'Temperature_Sensor',
                    nodeId: 'ns=2;i=1002',
                    type: 'Variable',
                    dataType: 'Double',
                    value: 25.6,
                    unit: '°C',
                    quality: 'Good',
                    description: '温度传感器'
                  },
                  {
                    id: 'pressure_transmitter',
                    name: 'Pressure_Transmitter',
                    nodeId: 'ns=2;i=1003',
                    type: 'Variable',
                    dataType: 'Double',
                    value: 3.45,
                    unit: 'MPa',
                    quality: 'Good',
                    description: '压力变送器'
                  },
                  {
                    id: 'pump_status',
                    name: 'Pump_Status',
                    nodeId: 'ns=2;i=1004',
                    type: 'Variable',
                    dataType: 'Boolean',
                    value: true,
                    quality: 'Good',
                    description: '泵运行状态'
                  }
                ]
              },
              {
                id: 'plc_area2',
                name: 'PLC_Area2',
                nodeId: 'ns=2;i=2001',
                type: 'Object',
                description: '2号生产区域 PLC',
                children: [
                  {
                    id: 'flow_meter',
                    name: 'Flow_Meter',
                    nodeId: 'ns=2;i=2002',
                    type: 'Variable',
                    dataType: 'Double',
                    value: 156.7,
                    unit: 'L/min',
                    quality: 'Good',
                    description: '流量计'
                  },
                  {
                    id: 'valve_position',
                    name: 'Valve_Position',
                    nodeId: 'ns=2;i=2003',
                    type: 'Variable',
                    dataType: 'Double',
                    value: 75,
                    unit: '%',
                    quality: 'Good',
                    description: '阀门开度'
                  },
                  {
                    id: 'motor_speed',
                    name: 'Motor_Speed',
                    nodeId: 'ns=2;i=2004',
                    type: 'Variable',
                    dataType: 'Int32',
                    value: 1480,
                    unit: 'RPM',
                    quality: 'Good',
                    description: '电机转速'
                  }
                ]
              }
            ]
          }
        ]
      }
    ]
  }

  // 模拟实时数据更新
  function simulateDataUpdate() {
    const nodes = getAllVariableNodes()
    nodes.forEach(node => {
      const currentValue = realTimeData.value.get(node.id)?.value ?? node.value
      
      let newValue: number | boolean | string
      if (node.dataType === 'Double') {
        const numVal = typeof currentValue === 'number' ? currentValue : parseFloat(String(currentValue))
        const variation = (Math.random() - 0.5) * 2
        newValue = Math.round((numVal + variation) * 100) / 100
      } else if (node.dataType === 'Int32') {
        const numVal = typeof currentValue === 'number' ? currentValue : parseInt(String(currentValue))
        const variation = Math.floor((Math.random() - 0.5) * 10)
        newValue = numVal + variation
      } else if (node.dataType === 'Boolean') {
        newValue = Math.random() > 0.95 ? !currentValue : currentValue
      } else {
        newValue = currentValue
      }

      const dataValue: DataValue = {
        nodeId: node.nodeId,
        value: newValue,
        quality: Math.random() > 0.98 ? 'Uncertain' : 'Good',
        timestamp: Date.now(),
        sourceTimestamp: Date.now(),
        serverTimestamp: Date.now()
      }

      realTimeData.value.set(node.id, dataValue)
      node.value = newValue
      node.quality = dataValue.quality

      // 记录历史数据
      const history = dataHistory.value.get(node.id) || []
      history.push({ timestamp: Date.now(), value: typeof newValue === 'number' ? newValue : 0 })
      if (history.length > 100) history.shift()
      dataHistory.value.set(node.id, history)

      // 检查报警条件
      checkAlarms(node, newValue)
    })
  }

  // 检查报警
  function checkAlarms(node: OPCUANode, value: number | boolean | string) {
    if (node.id === 'temp_sensor' && typeof value === 'number' && value > 28) {
      addAlarm({
        nodeId: node.nodeId,
        nodeName: node.name,
        severity: 'High',
        message: `温度过高: ${value}°C (阈值: 28°C)`,
        value,
        threshold: 28
      })
    }
    if (node.id === 'pressure_transmitter' && typeof value === 'number' && value > 4.0) {
      addAlarm({
        nodeId: node.nodeId,
        nodeName: node.name,
        severity: 'Critical',
        message: `压力超限: ${value} MPa (阈值: 4.0 MPa)`,
        value,
        threshold: 4.0
      })
    }
    if (node.id === 'motor_speed' && typeof value === 'number' && value > 1550) {
      addAlarm({
        nodeId: node.nodeId,
        nodeName: node.name,
        severity: 'Medium',
        message: `电机转速偏高: ${value} RPM (阈值: 1550 RPM)`,
        value,
        threshold: 1550
      })
    }
  }

  // 添加报警
  function addAlarm(alarm: Omit<AlarmEvent, 'id' | 'timestamp' | 'acknowledged'>) {
    const newAlarm: AlarmEvent = {
      ...alarm,
      id: `alarm_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
      timestamp: Date.now(),
      acknowledged: false
    }
    alarms.value.unshift(newAlarm)
    if (alarms.value.length > 50) alarms.value.pop()
  }

  // 获取所有变量节点
  function getAllVariableNodes(): OPCUANode[] {
    const variables: OPCUANode[] = []
    function traverse(nodes: OPCUANode[]) {
      nodes.forEach(node => {
        if (node.type === 'Variable') {
          variables.push(node)
        }
        if (node.children) {
          traverse(node.children)
        }
      })
    }
    traverse(nodeTree.value)
    return variables
  }

  // 根据ID查找节点
  function findNodeById(id: string): OPCUANode | null {
    function search(nodes: OPCUANode[]): OPCUANode | null {
      for (const node of nodes) {
        if (node.id === id) return node
        if (node.children) {
          const found = search(node.children)
          if (found) return found
        }
      }
      return null
    }
    return search(nodeTree.value)
  }

  // 选择节点
  function selectNode(node: OPCUANode) {
    selectedNode.value = node
  }

  // 添加订阅
  function addSubscription(nodeId: string, config: Partial<SubscriptionConfig> = {}) {
    const subscription: SubscriptionConfig = {
      nodeId,
      publishingInterval: config.publishingInterval || 1000,
      samplingInterval: config.samplingInterval || 500,
      queueSize: config.queueSize || 10,
      discardOldest: config.discardOldest ?? true,
      enabled: true
    }
    subscriptions.value.set(nodeId, subscription)
  }

  // 移除订阅
  function removeSubscription(nodeId: string) {
    subscriptions.value.delete(nodeId)
  }

  // 确认报警
  function acknowledgeAlarm(alarmId: string) {
    const alarm = alarms.value.find(a => a.id === alarmId)
    if (alarm) {
      alarm.acknowledged = true
    }
  }

  // 清空报警
  function clearAlarms() {
    alarms.value = []
  }

  // 连接模拟
  function connect() {
    isConnected.value = true
    initNodeTree()
  }

  // 断开连接
  function disconnect() {
    isConnected.value = false
  }

  // 切换视图
  function setView(view: 'realtime' | 'history') {
    currentView.value = view
    if (view === 'realtime') {
      stopPlayback()
    } else {
      if (historyData.value.size === 0 && selectedHistoryNodes.value.length > 0) {
        if (nodeTree.value.length === 0) {
          initNodeTree()
        }
        setTimeout(() => {
          loadMockHistoryData()
        }, 100)
      }
    }
  }

  // 设置时间范围预设
  function setTimeRangePreset(preset: TimeRangePreset) {
    timeRangePreset.value = preset
    const now = Date.now() / 1000
    let start = now
    switch (preset) {
      case '1h': start = now - 3600; break
      case '6h': start = now - 6 * 3600; break
      case '12h': start = now - 12 * 3600; break
      case '24h': start = now - 24 * 3600; break
      case '7d': start = now - 7 * 24 * 3600; break
    }
    historyStartTime.value = start
    historyEndTime.value = now
    updatePlaybackTimeRange()
  }

  // 设置自定义时间范围
  function setCustomTimeRange(start: number, end: number) {
    timeRangePreset.value = 'custom'
    historyStartTime.value = start
    historyEndTime.value = end
    updatePlaybackTimeRange()
  }

  // 更新回放时间范围
  function updatePlaybackTimeRange() {
    playbackState.value.startTime = historyStartTime.value
    playbackState.value.endTime = historyEndTime.value
    playbackState.value.currentTime = historyStartTime.value
  }

  // 切换历史节点选择
  function toggleHistoryNode(nodeId: string) {
    const index = selectedHistoryNodes.value.indexOf(nodeId)
    if (index > -1) {
      selectedHistoryNodes.value.splice(index, 1)
    } else {
      selectedHistoryNodes.value.push(nodeId)
    }
    playbackState.value.selectedNodeIds = [...selectedHistoryNodes.value]
  }

  // 设置事件级别过滤
  function setEventSeverityFilter(severities: string[]) {
    eventSeverityFilter.value = severities
  }

  // 加载历史数据
  async function loadHistoryData() {
    if (selectedHistoryNodes.value.length === 0) return
    isLoadingHistory.value = true
    try {
      const params = new URLSearchParams({
        startTime: String(Math.floor(historyStartTime.value)),
        endTime: String(Math.floor(historyEndTime.value)),
        intervalSeconds: String(historyInterval.value)
      })

      const results = new Map<string, HistoryDataPoint[]>()
      for (const nodeId of selectedHistoryNodes.value) {
        const response = await fetch(`/api/history/data?nodeId=${nodeId}&${params.toString()}`)
        if (response.ok) {
          const data = await response.json()
          results.set(nodeId, data.map((p: any) => ({
            ...p,
            timestamp: new Date(p.timestamp).getTime() / 1000
          })))
        }
      }
      historyData.value = results
      await loadHistoryEvents()
      await loadHistorySummary()
    } catch (error) {
      console.error('加载历史数据失败:', error)
      loadMockHistoryData()
    } finally {
      isLoadingHistory.value = false
    }
  }

  // 加载模拟历史数据（后端不可用时）
  function loadMockHistoryData() {
    const mockData = new Map<string, HistoryDataPoint[]>()
    const start = historyStartTime.value
    const end = historyEndTime.value
    const step = historyInterval.value

    for (const nodeId of selectedHistoryNodes.value) {
      const node = findNodeById(nodeId)
      const points: HistoryDataPoint[] = []
      const baseValue = node?.value ?? 50
      let range = 10

      switch (nodeId) {
        case 'temp_sensor': range = 4; break
        case 'pressure_transmitter': range = 1; break
        case 'flow_meter': range = 30; break
        case 'valve_position': range = 15; break
        case 'motor_speed': range = 100; break
      }

      for (let t = start; t <= end; t += step) {
        const rand = Math.sin(t / 600) * range * 0.5 + (Math.random() - 0.5) * range
        let value = typeof baseValue === 'number' ? baseValue + rand : baseValue
        if (typeof value === 'number' && node?.dataType !== 'Int32') {
          value = Math.round(value * 100) / 100
        }
        if (node?.dataType === 'Int32') {
          value = Math.round(value as number)
        }
        points.push({
          nodeId: node?.nodeId || '',
          nodeName: node?.name || nodeId,
          value,
          unit: node?.unit,
          quality: Math.random() > 0.98 ? 'Uncertain' : 'Good',
          timestamp: t
        })
      }
      mockData.set(nodeId, points)
    }
    historyData.value = mockData
    loadMockHistoryEvents()
    loadMockHistorySummary()
  }

  // 加载历史事件
  async function loadHistoryEvents() {
    try {
      const params = new URLSearchParams({
        startTime: String(Math.floor(historyStartTime.value)),
        endTime: String(Math.floor(historyEndTime.value))
      })
      eventSeverityFilter.value.forEach(s => params.append('severities', s))
      const response = await fetch(`/api/history/events?${params.toString()}`)
      if (response.ok) {
        const data = await response.json()
        historyEvents.value = data.map((e: any) => ({
          ...e,
          timestamp: new Date(e.timestamp).getTime() / 1000
        }))
      }
    } catch (error) {
      console.error('加载历史事件失败:', error)
    }
  }

  // 加载模拟历史事件
  function loadMockHistoryEvents() {
    const events: HistoryEvent[] = []
    const start = historyStartTime.value
    const end = historyEndTime.value
    const nodeConfigs = [
      { id: 'temp_sensor', name: 'Temperature_Sensor', threshold: 28, unit: '°C' },
      { id: 'pressure_transmitter', name: 'Pressure_Transmitter', threshold: 4.0, unit: 'MPa' },
      { id: 'motor_speed', name: 'Motor_Speed', threshold: 1550, unit: 'RPM' }
    ]

    nodeConfigs.forEach((config, idx) => {
      const interval = 3600 * (idx + 1)
      for (let t = start; t < end; t += interval) {
        if (Math.random() > 0.6) {
          const severity = Math.random() > 0.8 ? 'Critical' : Math.random() > 0.5 ? 'High' : 'Medium'
          const value = config.threshold + Math.random() * (idx + 1) * 2
          events.push({
            id: `mock_${config.id}_${t}`,
            nodeId: config.id,
            nodeName: config.name,
            severity,
            message: `${config.name} 异常: ${value.toFixed(2)}${config.unit}`,
            timestamp: t + Math.random() * 1800,
            value,
            threshold: config.threshold,
            eventType: severity === 'Critical' || severity === 'High' ? 'threshold_exceeded' : 'warning'
          })
        }
      }
    })

    events.sort((a, b) => b.timestamp - a.timestamp)
    historyEvents.value = events
  }

  // 加载历史概览
  async function loadHistorySummary() {
    try {
      const params = new URLSearchParams({
        startTime: String(Math.floor(historyStartTime.value)),
        endTime: String(Math.floor(historyEndTime.value))
      })
      const response = await fetch(`/api/history/summary?${params.toString()}`)
      if (response.ok) {
        historySummary.value = await response.json()
      }
    } catch (error) {
      console.error('加载历史概览失败:', error)
    }
  }

  // 加载模拟历史概览
  function loadMockHistorySummary() {
    const severityCounts: Record<string, number> = {
      Critical: Math.floor(Math.random() * 5),
      High: Math.floor(Math.random() * 10),
      Medium: Math.floor(Math.random() * 15),
      Low: Math.floor(Math.random() * 8),
      Info: Math.floor(Math.random() * 20)
    }
    historySummary.value = {
      startTime: new Date(historyStartTime.value * 1000).toISOString(),
      endTime: new Date(historyEndTime.value * 1000).toISOString(),
      totalEvents: Object.values(severityCounts).reduce((a, b) => a + b, 0),
      severityCounts,
      affectedNodes: 3,
      nodeList: ['Temperature_Sensor', 'Pressure_Transmitter', 'Motor_Speed']
    }
  }

  // 回放控制
  function startPlayback() {
    if (playbackTimer.value) return
    playbackState.value.isPlaying = true
    const step = 60 * playbackState.value.speed
    playbackTimer.value = window.setInterval(() => {
      if (playbackState.value.currentTime + step >= playbackState.value.endTime) {
        playbackState.value.currentTime = playbackState.value.endTime
        stopPlayback()
      } else {
        playbackState.value.currentTime += step
      }
    }, 1000)
  }

  function stopPlayback() {
    playbackState.value.isPlaying = false
    if (playbackTimer.value) {
      clearInterval(playbackTimer.value)
      playbackTimer.value = null
    }
  }

  function togglePlayback() {
    if (playbackState.value.isPlaying) {
      stopPlayback()
    } else {
      if (playbackState.value.currentTime >= playbackState.value.endTime) {
        playbackState.value.currentTime = playbackState.value.startTime
      }
      startPlayback()
    }
  }

  function setPlaybackSpeed(speed: number) {
    playbackState.value.speed = speed
    if (playbackState.value.isPlaying) {
      stopPlayback()
      startPlayback()
    }
  }

  function seekPlayback(time: number) {
    playbackState.value.currentTime = Math.max(
      playbackState.value.startTime,
      Math.min(playbackState.value.endTime, time)
    )
  }

  function resetPlayback() {
    stopPlayback()
    playbackState.value.currentTime = playbackState.value.startTime
  }

  // 计算属性
  const activeAlarmsCount = computed(() => alarms.value.filter(a => !a.acknowledged).length)
  const criticalAlarmsCount = computed(() => alarms.value.filter(a => a.severity === 'Critical' && !a.acknowledged).length)

  // 历史数据计算属性
  const filteredHistoryEvents = computed(() => {
    return historyEvents.value.filter(e => eventSeverityFilter.value.includes(e.severity))
  })

  const currentPlaybackData = computed(() => {
    const result = new Map<string, HistoryDataPoint | null>()
    for (const nodeId of playbackState.value.selectedNodeIds) {
      const data = historyData.value.get(nodeId)
      if (data && data.length > 0) {
        const target = playbackState.value.currentTime
        let closest = data[0]
        let minDiff = Math.abs(data[0].timestamp - target)
        for (const point of data) {
          const diff = Math.abs(point.timestamp - target)
          if (diff < minDiff) {
            minDiff = diff
            closest = point
          }
        }
        result.set(nodeId, closest)
      } else {
        result.set(nodeId, null)
      }
    }
    return result
  })

  const currentPlaybackEvents = computed(() => {
    return filteredHistoryEvents.value.filter(
      e => Math.abs(e.timestamp - playbackState.value.currentTime) < 120
    )
  })

  return {
    // 状态
    nodeTree,
    selectedNode,
    subscriptions,
    alarms,
    realTimeData,
    isConnected,
    dataHistory,
    // 历史数据状态
    historyData,
    historyEvents,
    historySummary,
    isLoadingHistory,
    currentView,
    timeRangePreset,
    historyStartTime,
    historyEndTime,
    historyInterval,
    selectedHistoryNodes,
    eventSeverityFilter,
    playbackState,
    playbackTimer,
    // 方法
    initNodeTree,
    simulateDataUpdate,
    selectNode,
    addSubscription,
    removeSubscription,
    acknowledgeAlarm,
    clearAlarms,
    connect,
    disconnect,
    getAllVariableNodes,
    // 历史数据方法
    setView,
    setTimeRangePreset,
    setCustomTimeRange,
    updatePlaybackTimeRange,
    toggleHistoryNode,
    setEventSeverityFilter,
    loadHistoryData,
    loadMockHistoryData,
    loadHistoryEvents,
    loadHistorySummary,
    startPlayback,
    stopPlayback,
    togglePlayback,
    setPlaybackSpeed,
    seekPlayback,
    resetPlayback,
    findNodeById,
    // 计算属性
    activeAlarmsCount,
    criticalAlarmsCount,
    filteredHistoryEvents,
    currentPlaybackData,
    currentPlaybackEvents
  }
})
