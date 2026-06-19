package com.opcua.controller;

import com.opcua.model.DataValueModel;
import com.opcua.model.HistoryDataPointModel;
import com.opcua.model.HistoryEventModel;
import com.opcua.model.NodeModel;
import com.opcua.service.OpcuaClientService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class NodeController {

    private final OpcuaClientService opcuaClientService;

    public NodeController(OpcuaClientService opcuaClientService) {
        this.opcuaClientService = opcuaClientService;
    }

    /**
     * 获取所有 OPC-UA 节点（树形结构）
     */
    @GetMapping("/nodes")
    public ResponseEntity<List<NodeModel>> getAllNodes() {
        List<NodeModel> nodes = opcuaClientService.browseNodes();
        return ResponseEntity.ok(nodes);
    }

    /**
     * 获取指定节点的当前值
     */
    @GetMapping("/nodes/{id}/value")
    public ResponseEntity<DataValueModel> getNodeValue(@PathVariable String id) {
        DataValueModel value = opcuaClientService.readValue(id);
        if (value != null) {
            return ResponseEntity.ok(value);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * 订阅节点数据变更
     */
    @PostMapping("/subscribe")
    public ResponseEntity<Map<String, Object>> subscribe(@RequestBody Map<String, Object> request) {
        String nodeId = (String) request.get("nodeId");
        Integer publishingInterval = (Integer) request.getOrDefault("publishingInterval", 1000);
        Integer samplingInterval = (Integer) request.getOrDefault("samplingInterval", 500);

        boolean success = opcuaClientService.subscribe(nodeId, publishingInterval, samplingInterval);

        return ResponseEntity.ok(Map.of(
                "success", success,
                "nodeId", nodeId,
                "publishingInterval", publishingInterval,
                "samplingInterval", samplingInterval
        ));
    }

    /**
     * 取消订阅
     */
    @DeleteMapping("/subscribe/{nodeId}")
    public ResponseEntity<Map<String, Object>> unsubscribe(@PathVariable String nodeId) {
        boolean success = opcuaClientService.unsubscribe(nodeId);
        return ResponseEntity.ok(Map.of(
                "success", success,
                "nodeId", nodeId
        ));
    }

    /**
     * 获取连接状态
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(Map.of(
                "connected", opcuaClientService.isConnected(),
                "serverUrl", opcuaClientService.getServerUrl()
        ));
    }

    /**
     * 查询节点历史数据
     */
    @GetMapping("/history/data")
    public ResponseEntity<List<HistoryDataPointModel>> getHistoryData(
            @RequestParam String nodeId,
            @RequestParam long startTime,
            @RequestParam long endTime,
            @RequestParam(defaultValue = "60") int intervalSeconds
    ) {
        Instant start = Instant.ofEpochSecond(startTime);
        Instant end = Instant.ofEpochSecond(endTime);
        if (intervalSeconds < 1) intervalSeconds = 1;
        if (intervalSeconds > 3600) intervalSeconds = 3600;
        List<HistoryDataPointModel> data = opcuaClientService.getHistoryData(nodeId, start, end, intervalSeconds);
        return ResponseEntity.ok(data);
    }

    /**
     * 批量查询多个节点历史数据
     */
    @PostMapping("/history/data/batch")
    public ResponseEntity<Map<String, List<HistoryDataPointModel>>> getHistoryDataBatch(
            @RequestBody Map<String, Object> request
    ) {
        List<String> nodeIds = (List<String>) request.get("nodeIds");
        long startTime = ((Number) request.get("startTime")).longValue();
        long endTime = ((Number) request.get("endTime")).longValue();
        int intervalSeconds = (Integer) request.getOrDefault("intervalSeconds", 60);

        Instant start = Instant.ofEpochSecond(startTime);
        Instant end = Instant.ofEpochSecond(endTime);
        if (intervalSeconds < 1) intervalSeconds = 1;

        Map<String, List<HistoryDataPointModel>> result = new java.util.HashMap<>();
        for (String nodeId : nodeIds) {
            result.put(nodeId, opcuaClientService.getHistoryData(nodeId, start, end, intervalSeconds));
        }
        return ResponseEntity.ok(result);
    }

    /**
     * 查询历史事件
     */
    @GetMapping("/history/events")
    public ResponseEntity<List<HistoryEventModel>> getHistoryEvents(
            @RequestParam(required = false) String nodeId,
            @RequestParam long startTime,
            @RequestParam long endTime,
            @RequestParam(required = false) List<String> severities
    ) {
        Instant start = Instant.ofEpochSecond(startTime);
        Instant end = Instant.ofEpochSecond(endTime);
        List<HistoryEventModel> events = opcuaClientService.getHistoryEvents(nodeId, start, end, severities);
        return ResponseEntity.ok(events);
    }

    /**
     * 获取历史数据概览
     */
    @GetMapping("/history/summary")
    public ResponseEntity<Map<String, Object>> getHistorySummary(
            @RequestParam long startTime,
            @RequestParam long endTime
    ) {
        Instant start = Instant.ofEpochSecond(startTime);
        Instant end = Instant.ofEpochSecond(endTime);
        Map<String, Object> summary = opcuaClientService.getHistorySummary(start, end);
        return ResponseEntity.ok(summary);
    }
}
