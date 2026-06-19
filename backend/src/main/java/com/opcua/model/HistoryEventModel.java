package com.opcua.model;

import java.time.Instant;

public class HistoryEventModel {

    private String id;
    private String nodeId;
    private String nodeName;
    private String severity;
    private String message;
    private Instant timestamp;
    private Object value;
    private Object threshold;
    private String eventType;

    public HistoryEventModel() {
    }

    public HistoryEventModel(String id, String nodeId, String nodeName, String severity, String message, Instant timestamp, Object value, Object threshold, String eventType) {
        this.id = id;
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.severity = severity;
        this.message = message;
        this.timestamp = timestamp;
        this.value = value;
        this.threshold = threshold;
        this.eventType = eventType;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public Object getThreshold() {
        return threshold;
    }

    public void setThreshold(Object threshold) {
        this.threshold = threshold;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }
}
