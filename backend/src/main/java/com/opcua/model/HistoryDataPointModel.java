package com.opcua.model;

import java.time.Instant;

public class HistoryDataPointModel {

    private String nodeId;
    private String nodeName;
    private Object value;
    private String unit;
    private String quality;
    private Instant timestamp;

    public HistoryDataPointModel() {
    }

    public HistoryDataPointModel(String nodeId, String nodeName, Object value, String unit, String quality, Instant timestamp) {
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.value = value;
        this.unit = unit;
        this.quality = quality;
        this.timestamp = timestamp;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getQuality() {
        return quality;
    }

    public void setQuality(String quality) {
        this.quality = quality;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
