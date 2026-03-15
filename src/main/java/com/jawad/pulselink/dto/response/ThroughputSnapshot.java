package com.jawad.pulselink.dto.response;

public class ThroughputSnapshot {
    private long eventsPerHour;
    private double avgAlertLatencyMs;
    private double p99AlertLatencyMs;
    private long totalEventsProcessed;
    private long failedEvents;
    private long deadLetterEvents;
    private double uptimePercent;
    private int activeKafkaPartitions;
    private int activeConsumerGroups;
    private int schedulerLastRunMs;

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final ThroughputSnapshot s = new ThroughputSnapshot();
        public Builder eventsPerHour(long v)          { s.eventsPerHour = v; return this; }
        public Builder avgAlertLatencyMs(double v)    { s.avgAlertLatencyMs = v; return this; }
        public Builder p99AlertLatencyMs(double v)    { s.p99AlertLatencyMs = v; return this; }
        public Builder totalEventsProcessed(long v)   { s.totalEventsProcessed = v; return this; }
        public Builder failedEvents(long v)           { s.failedEvents = v; return this; }
        public Builder deadLetterEvents(long v)       { s.deadLetterEvents = v; return this; }
        public Builder uptimePercent(double v)        { s.uptimePercent = v; return this; }
        public Builder activeKafkaPartitions(int v)   { s.activeKafkaPartitions = v; return this; }
        public Builder activeConsumerGroups(int v)    { s.activeConsumerGroups = v; return this; }
        public Builder schedulerLastRunMs(int v)      { s.schedulerLastRunMs = v; return this; }
        public ThroughputSnapshot build()             { return s; }
    }

    public long getEventsPerHour() { return eventsPerHour; }
    public double getAvgAlertLatencyMs() { return avgAlertLatencyMs; }
    public double getP99AlertLatencyMs() { return p99AlertLatencyMs; }
    public long getTotalEventsProcessed() { return totalEventsProcessed; }
    public long getFailedEvents() { return failedEvents; }
    public long getDeadLetterEvents() { return deadLetterEvents; }
    public double getUptimePercent() { return uptimePercent; }
    public int getActiveKafkaPartitions() { return activeKafkaPartitions; }
    public int getActiveConsumerGroups() { return activeConsumerGroups; }
    public int getSchedulerLastRunMs() { return schedulerLastRunMs; }
}
