package com.opcua.service;

import com.opcua.model.DataValueModel;
import com.opcua.model.HistoryDataPointModel;
import com.opcua.model.HistoryEventModel;
import com.opcua.model.NodeModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

/**
 * OPC-UA 客户端服务
 * 当前为模拟实现，生产环境中应使用 Eclipse Milo OpcUaClient 连接真实 OPC-UA 服务器
 */
@Service
public class OpcuaClientService {

    private static final Logger log = LoggerFactory.getLogger(OpcuaClientService.class);

    private final Map<String, NodeModel> nodeCache = new ConcurrentHashMap<>();
    private final Set<String> subscriptions = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    private final Random random = new Random();

    private boolean connected = false;
    private String serverUrl = "opc.tcp://localhost:4840";

    @PostConstruct
    public void init() {
        initMockNodes();
        startSimulation();
        connected = true;
        log.info("OPC-UA 客户端服务已初始化（模拟模式）");
    }

    /**
     * 初始化模拟节点树
     */
    private void initMockNodes() {
        // PLC_Area1 节点
        NodeModel plcArea1 = new NodeModel("plc_area1", "PLC_Area1", "ns=2;i=1001", "Object", null, null, null);
        plcArea1.setDescription("1号生产区域 PLC");

        NodeModel tempSensor = new NodeModel("temp_sensor", "Temperature_Sensor", "ns=2;i=1002", "Variable", "Double", 25.6, "Good");
        tempSensor.setUnit("°C");
        tempSensor.setDescription("温度传感器");

        NodeModel pressureTransmitter = new NodeModel("pressure_transmitter", "Pressure_Transmitter", "ns=2;i=1003", "Variable", "Double", 3.45, "Good");
        pressureTransmitter.setUnit("MPa");
        pressureTransmitter.setDescription("压力变送器");

        NodeModel pumpStatus = new NodeModel("pump_status", "Pump_Status", "ns=2;i=1004", "Variable", "Boolean", true, "Good");
        pumpStatus.setDescription("泵运行状态");

        plcArea1.setChildren(List.of(tempSensor, pressureTransmitter, pumpStatus));

        // PLC_Area2 节点
        NodeModel plcArea2 = new NodeModel("plc_area2", "PLC_Area2", "ns=2;i=2001", "Object", null, null, null);
        plcArea2.setDescription("2号生产区域 PLC");

        NodeModel flowMeter = new NodeModel("flow_meter", "Flow_Meter", "ns=2;i=2002", "Variable", "Double", 156.7, "Good");
        flowMeter.setUnit("L/min");
        flowMeter.setDescription("流量计");

        NodeModel valvePosition = new NodeModel("valve_position", "Valve_Position", "ns=2;i=2003", "Variable", "Double", 75.0, "Good");
        valvePosition.setUnit("%");
        valvePosition.setDescription("阀门开度");

        NodeModel motorSpeed = new NodeModel("motor_speed", "Motor_Speed", "ns=2;i=2004", "Variable", "Int32", 1480, "Good");
        motorSpeed.setUnit("RPM");
        motorSpeed.setDescription("电机转速");

        plcArea2.setChildren(List.of(flowMeter, valvePosition, motorSpeed));

        // Objects 节点
        NodeModel objects = new NodeModel("objects", "Objects", "ns=0;i=85", "Object", null, null, null);
        objects.setDescription("对象文件夹");
        objects.setChildren(List.of(plcArea1, plcArea2));

        // Server 节点
        NodeModel server = new NodeModel("server", "Server", "ns=0;i=2253", "Object", null, null, null);
        server.setDescription("OPC-UA 服务器根节点");
        server.setChildren(List.of(objects));

        // 缓存所有节点
        cacheNode(server);
        cacheNode(objects);
        cacheNode(plcArea1);
        cacheNode(plcArea2);
        cacheNode(tempSensor);
        cacheNode(pressureTransmitter);
        cacheNode(pumpStatus);
        cacheNode(flowMeter);
        cacheNode(valvePosition);
        cacheNode(motorSpeed);

        nodeCache.put("server", server);
    }

    private void cacheNode(NodeModel node) {
        nodeCache.put(node.getId(), node);
    }

    /**
     * 启动数据模拟
     */
    private void startSimulation() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                simulateValue("temp_sensor", 25.6, 2.0, "Double");
                simulateValue("pressure_transmitter", 3.45, 0.3, "Double");
                simulateValue("flow_meter", 156.7, 10.0, "Double");
                simulateValue("valve_position", 75.0, 5.0, "Double");
                simulateValue("motor_speed", 1480, 30, "Int32");

                // 偶尔翻转泵状态
                if (random.nextDouble() > 0.98) {
                    NodeModel pump = nodeCache.get("pump_status");
                    if (pump != null) {
                        pump.setValue(!(Boolean) pump.getValue());
                    }
                }
            } catch (Exception e) {
                log.error("数据模拟异常", e);
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private void simulateValue(String nodeId, double baseValue, double range, String dataType) {
        NodeModel node = nodeCache.get(nodeId);
        if (node != null && "Variable".equals(node.getType())) {
            double variation = (random.nextDouble() - 0.5) * 2 * range;
            if ("Int32".equals(dataType)) {
                node.setValue((int) (baseValue + variation));
            } else {
                node.setValue(Math.round((baseValue + variation) * 100.0) / 100.0);
            }
            // 模拟质量码
            node.setQuality(random.nextDouble() > 0.97 ? "Uncertain" : "Good");
        }
    }

    /**
     * 浏览节点树
     */
    public List<NodeModel> browseNodes() {
        NodeModel root = nodeCache.get("server");
        if (root != null) {
            return List.of(root);
        }
        return Collections.emptyList();
    }

    /**
     * 读取节点值
     */
    public DataValueModel readValue(String nodeId) {
        NodeModel node = nodeCache.get(nodeId);
        if (node == null || !"Variable".equals(node.getType())) {
            return null;
        }

        DataValueModel dataValue = new DataValueModel();
        dataValue.setNodeId(node.getNodeId());
        dataValue.setValue(node.getValue());
        dataValue.setQuality(node.getQuality());
        dataValue.setTimestamp(Instant.now());
        dataValue.setSourceTimestamp(Instant.now());
        dataValue.setServerTimestamp(Instant.now());
        return dataValue;
    }

    /**
     * 订阅节点
     */
    public boolean subscribe(String nodeId, int publishingInterval, int samplingInterval) {
        if (!nodeCache.containsKey(nodeId)) {
            log.warn("订阅失败：节点 {} 不存在", nodeId);
            return false;
        }
        subscriptions.add(nodeId);
        log.info("已订阅节点: {}, 发布间隔: {}ms, 采样间隔: {}ms", nodeId, publishingInterval, samplingInterval);
        return true;
    }

    /**
     * 取消订阅
     */
    public boolean unsubscribe(String nodeId) {
        boolean removed = subscriptions.remove(nodeId);
        if (removed) {
            log.info("已取消订阅节点: {}", nodeId);
        }
        return removed;
    }

    public boolean isConnected() {
        return connected;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public List<HistoryDataPointModel> getHistoryData(String nodeId, Instant startTime, Instant endTime, int intervalSeconds) {
        List<HistoryDataPointModel> dataPoints = new ArrayList<>();
        NodeModel node = nodeCache.get(nodeId);
        if (node == null || !"Variable".equals(node.getType())) {
            return dataPoints;
        }

        double baseValue = 0;
        double range = 0;
        if (node.getValue() instanceof Number) {
            baseValue = ((Number) node.getValue()).doubleValue();
        }

        switch (nodeId) {
            case "temp_sensor":
                baseValue = 25.6;
                range = 4.0;
                break;
            case "pressure_transmitter":
                baseValue = 3.45;
                range = 1.0;
                break;
            case "flow_meter":
                baseValue = 156.7;
                range = 30.0;
                break;
            case "valve_position":
                baseValue = 75.0;
                range = 15.0;
                break;
            case "motor_speed":
                baseValue = 1480;
                range = 100;
                break;
            case "pump_status":
                baseValue = 1;
                range = 0;
                break;
            default:
                range = baseValue * 0.1;
        }

        long startEpoch = startTime.getEpochSecond();
        long endEpoch = endTime.getEpochSecond();
        long step = intervalSeconds;
        long eventCounter = 0;

        for (long t = startEpoch; t <= endEpoch; t += step) {
            Instant timestamp = Instant.ofEpochSecond(t);
            Random rand = new Random(t + nodeId.hashCode());
            Object value;
            String quality = rand.nextDouble() > 0.98 ? "Uncertain" : "Good";

            if ("pump_status".equals(nodeId)) {
                value = rand.nextDouble() > 0.95;
            } else if ("Int32".equals(node.getDataType())) {
                double variation = (rand.nextDouble() - 0.5) * 2 * range;
                value = (int) (baseValue + variation + Math.sin(t / 300.0) * range * 0.3);
            } else {
                double variation = (rand.nextDouble() - 0.5) * 2 * range;
                double trend = Math.sin(t / 600.0) * range * 0.5;
                value = Math.round((baseValue + variation + trend) * 100.0) / 100.0;
            }

            eventCounter++;
            if (eventCounter % 100 == 0 && "temp_sensor".equals(nodeId) && rand.nextDouble() > 0.7) {
                value = Math.round((30 + rand.nextDouble() * 5) * 100.0) / 100.0;
                quality = "Good";
            }
            if (eventCounter % 150 == 0 && "pressure_transmitter".equals(nodeId) && rand.nextDouble() > 0.6) {
                value = Math.round((4.5 + rand.nextDouble() * 1.5) * 100.0) / 100.0;
                quality = "Good";
            }
            if (eventCounter % 120 == 0 && "motor_speed".equals(nodeId) && rand.nextDouble() > 0.7) {
                value = (int) (1600 + rand.nextDouble() * 200);
                quality = "Good";
            }

            HistoryDataPointModel point = new HistoryDataPointModel(
                    node.getNodeId(),
                    node.getName(),
                    value,
                    node.getUnit(),
                    quality,
                    timestamp
            );
            dataPoints.add(point);
        }

        log.info("查询节点 {} 历史数据，时间范围: {} ~ {}, 共 {} 个数据点", nodeId, startTime, endTime, dataPoints.size());
        return dataPoints;
    }

    public List<HistoryEventModel> getHistoryEvents(String nodeId, Instant startTime, Instant endTime, List<String> severities) {
        List<HistoryEventModel> events = new ArrayList<>();
        Set<String> severitySet = new HashSet<>(severities == null ? List.of("Critical", "High", "Medium", "Low", "Info") : severities);

        if (nodeId == null || nodeId.isEmpty()) {
            generateEventsForNode("temp_sensor", startTime, endTime, severitySet, events);
            generateEventsForNode("pressure_transmitter", startTime, endTime, severitySet, events);
            generateEventsForNode("motor_speed", startTime, endTime, severitySet, events);
            generateEventsForNode("pump_status", startTime, endTime, severitySet, events);
        } else {
            generateEventsForNode(nodeId, startTime, endTime, severitySet, events);
        }

        events.sort(Comparator.comparing(HistoryEventModel::getTimestamp).reversed());
        log.info("查询历史事件，时间范围: {} ~ {}, 共 {} 条事件", startTime, endTime, events.size());
        return events;
    }

    private void generateEventsForNode(String nodeId, Instant startTime, Instant endTime, Set<String> severitySet, List<HistoryEventModel> events) {
        NodeModel node = nodeCache.get(nodeId);
        if (node == null) return;

        long startEpoch = startTime.getEpochSecond();
        long endEpoch = endTime.getEpochSecond();
        Random rand = new Random(nodeId.hashCode() + 42);

        switch (nodeId) {
            case "temp_sensor":
                generateTemperatureEvents(node, startEpoch, endEpoch, rand, severitySet, events);
                break;
            case "pressure_transmitter":
                generatePressureEvents(node, startEpoch, endEpoch, rand, severitySet, events);
                break;
            case "motor_speed":
                generateMotorEvents(node, startEpoch, endEpoch, rand, severitySet, events);
                break;
            case "pump_status":
                generatePumpEvents(node, startEpoch, endEpoch, rand, severitySet, events);
                break;
        }
    }

    private void generateTemperatureEvents(NodeModel node, long start, long end, Random rand, Set<String> severitySet, List<HistoryEventModel> events) {
        long interval = 3600;
        int eventId = 0;
        for (long t = start; t < end; t += interval) {
            if (rand.nextDouble() > 0.7) {
                if (rand.nextDouble() > 0.85 && severitySet.contains("Critical")) {
                    double value = 35 + rand.nextDouble() * 5;
                    events.add(createEvent(node, "Critical", "温度严重过高", value, 35, "threshold_exceeded", t + rand.nextInt(3600), eventId++));
                } else if (rand.nextDouble() > 0.7 && severitySet.contains("High")) {
                    double value = 30 + rand.nextDouble() * 5;
                    events.add(createEvent(node, "High", "温度过高", value, 28, "threshold_exceeded", t + rand.nextInt(3600), eventId++));
                } else if (severitySet.contains("Medium")) {
                    double value = 28 + rand.nextDouble() * 2;
                    events.add(createEvent(node, "Medium", "温度偏高", value, 28, "warning", t + rand.nextInt(3600), eventId++));
                }
            }
        }
    }

    private void generatePressureEvents(NodeModel node, long start, long end, Random rand, Set<String> severitySet, List<HistoryEventModel> events) {
        long interval = 5400;
        int eventId = 0;
        for (long t = start; t < end; t += interval) {
            if (rand.nextDouble() > 0.75) {
                if (rand.nextDouble() > 0.8 && severitySet.contains("Critical")) {
                    double value = 6.0 + rand.nextDouble() * 2;
                    events.add(createEvent(node, "Critical", "压力严重超限", value, 5.0, "threshold_exceeded", t + rand.nextInt(5400), eventId++));
                } else if (severitySet.contains("High")) {
                    double value = 4.5 + rand.nextDouble() * 1.5;
                    events.add(createEvent(node, "High", "压力超限", value, 4.0, "threshold_exceeded", t + rand.nextInt(5400), eventId++));
                }
            }
        }
    }

    private void generateMotorEvents(NodeModel node, long start, long end, Random rand, Set<String> severitySet, List<HistoryEventModel> events) {
        long interval = 4800;
        int eventId = 0;
        for (long t = start; t < end; t += interval) {
            if (rand.nextDouble() > 0.7) {
                if (severitySet.contains("Medium")) {
                    int value = 1550 + rand.nextInt(150);
                    events.add(createEvent(node, "Medium", "电机转速偏高", value, 1550, "warning", t + rand.nextInt(4800), eventId++));
                }
                if (rand.nextDouble() > 0.85 && severitySet.contains("High")) {
                    int value = 1700 + rand.nextInt(100);
                    events.add(createEvent(node, "High", "电机转速过高", value, 1650, "threshold_exceeded", t + rand.nextInt(4800), eventId++));
                }
            }
        }
    }

    private void generatePumpEvents(NodeModel node, long start, long end, Random rand, Set<String> severitySet, List<HistoryEventModel> events) {
        long interval = 7200;
        int eventId = 0;
        for (long t = start; t < end; t += interval) {
            if (rand.nextDouble() > 0.85 && severitySet.contains("Info")) {
                boolean value = rand.nextDouble() > 0.5;
                events.add(createEvent(node, "Info", value ? "泵启动" : "泵停止", value, null, "state_change", t + rand.nextInt(7200), eventId++));
            }
        }
    }

    private HistoryEventModel createEvent(NodeModel node, String severity, String message, Object value, Object threshold, String eventType, long timestamp, int eventId) {
        HistoryEventModel event = new HistoryEventModel();
        event.setId("hist_" + node.getId() + "_" + timestamp + "_" + eventId);
        event.setNodeId(node.getNodeId());
        event.setNodeName(node.getName());
        event.setSeverity(severity);
        event.setMessage(message + (value != null ? ": " + value + (node.getUnit() != null ? node.getUnit() : "") : ""));
        event.setTimestamp(Instant.ofEpochSecond(timestamp));
        event.setValue(value);
        event.setThreshold(threshold);
        event.setEventType(eventType);
        return event;
    }

    public Map<String, Object> getHistorySummary(Instant startTime, Instant endTime) {
        List<HistoryEventModel> allEvents = getHistoryEvents(null, startTime, endTime, null);
        Map<String, Integer> severityCounts = new HashMap<>();
        severityCounts.put("Critical", 0);
        severityCounts.put("High", 0);
        severityCounts.put("Medium", 0);
        severityCounts.put("Low", 0);
        severityCounts.put("Info", 0);

        Set<String> affectedNodes = new HashSet<>();
        for (HistoryEventModel event : allEvents) {
            severityCounts.merge(event.getSeverity(), 1, Integer::sum);
            affectedNodes.add(event.getNodeName());
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("startTime", startTime.toString());
        summary.put("endTime", endTime.toString());
        summary.put("totalEvents", allEvents.size());
        summary.put("severityCounts", severityCounts);
        summary.put("affectedNodes", affectedNodes.size());
        summary.put("nodeList", affectedNodes);

        return summary;
    }
}
