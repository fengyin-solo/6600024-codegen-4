// OPC-UA 节点类型定义
export interface OPCUANode {
  id: string
  name: string
  nodeId: string
  type: 'Object' | 'Variable' | 'Method' | 'DataType'
  dataType?: string
  value?: any
  unit?: string
  quality?: 'Good' | 'Bad' | 'Uncertain'
  children?: OPCUANode[]
  description?: string
  browseName?: string
}

// 数据值模型
export interface DataValue {
  nodeId: string
  value: number | boolean | string
  quality: 'Good' | 'Bad' | 'Uncertain'
  timestamp: number
  sourceTimestamp?: number
  serverTimestamp?: number
}

// 报警事件
export interface AlarmEvent {
  id: string
  nodeId: string
  nodeName: string
  severity: 'Critical' | 'High' | 'Medium' | 'Low' | 'Info'
  message: string
  timestamp: number
  acknowledged: boolean
  value?: number | boolean | string
  threshold?: number
}

// 订阅配置
export interface SubscriptionConfig {
  nodeId: string
  publishingInterval: number
  samplingInterval: number
  queueSize: number
  discardOldest: boolean
  enabled: boolean
}

// 历史数据点
export interface HistoryDataPoint {
  timestamp: number
  value: number
  quality: 'Good' | 'Bad' | 'Uncertain'
}

// 节点详情
export interface NodeDetail {
  node: OPCUANode
  currentValue?: DataValue
  history?: HistoryDataPoint[]
  subscriptions?: SubscriptionConfig[]
}

// 历史数据点
export interface HistoryDataPoint {
  nodeId: string
  nodeName: string
  value: number | boolean | string
  unit?: string
  quality: 'Good' | 'Bad' | 'Uncertain'
  timestamp: number
}

// 历史事件
export interface HistoryEvent {
  id: string
  nodeId: string
  nodeName: string
  severity: 'Critical' | 'High' | 'Medium' | 'Low' | 'Info'
  message: string
  timestamp: number
  value?: number | boolean | string
  threshold?: number
  eventType: 'threshold_exceeded' | 'warning' | 'state_change' | 'info'
}

// 历史查询参数
export interface HistoryQueryParams {
  nodeIds: string[]
  startTime: number
  endTime: number
  intervalSeconds?: number
  severities?: string[]
}

// 历史概览
export interface HistorySummary {
  startTime: string
  endTime: string
  totalEvents: number
  severityCounts: Record<string, number>
  affectedNodes: number
  nodeList: string[]
}

// 回放控制状态
export interface PlaybackState {
  isPlaying: boolean
  currentTime: number
  startTime: number
  endTime: number
  speed: number
  selectedNodeIds: string[]
  showEvents: boolean
  showDataPoints: boolean
}

// 时间范围预设
export type TimeRangePreset = '1h' | '6h' | '12h' | '24h' | '7d' | 'custom'
