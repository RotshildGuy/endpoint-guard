package com.guyrotshild.endpointguard.dashboard;

import java.util.List;
import java.util.Map;

import com.guyrotshild.endpointguard.agent.AgentStatus;
import com.guyrotshild.endpointguard.event.Severity;

/** What a security team sees first: how exposed the organization is right now. */
public record ExposureSummary(
        int windowHours,
        long totalEvents,
        long blockedEvents,
        Map<Severity, Long> eventsBySeverity,
        List<CountItem> topAiTools,
        List<CountItem> riskiestAgents,
        Map<AgentStatus, Long> agentsByStatus) {

    public record CountItem(String name, long count) {
    }
}
