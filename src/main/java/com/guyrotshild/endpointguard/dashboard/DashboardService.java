package com.guyrotshild.endpointguard.dashboard;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guyrotshild.endpointguard.agent.AgentRepository;
import com.guyrotshild.endpointguard.agent.AgentStatus;
import com.guyrotshild.endpointguard.common.InvalidRequestException;
import com.guyrotshild.endpointguard.dashboard.ExposureSummary.CountItem;
import com.guyrotshild.endpointguard.event.EventAction;
import com.guyrotshild.endpointguard.event.EventType;
import com.guyrotshild.endpointguard.event.SecurityEventRepository;
import com.guyrotshild.endpointguard.event.Severity;

@Service
public class DashboardService {

    private static final int TOP_N = 5;
    private static final int MAX_WINDOW_HOURS = 24 * 30;

    private final SecurityEventRepository events;
    private final AgentRepository agents;
    private final Clock clock;

    public DashboardService(SecurityEventRepository events, AgentRepository agents, Clock clock) {
        this.events = events;
        this.agents = agents;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ExposureSummary exposure(int windowHours) {
        if (windowHours < 1 || windowHours > MAX_WINDOW_HOURS) {
            throw new InvalidRequestException("hours must be between 1 and " + MAX_WINDOW_HOURS);
        }
        Instant since = clock.instant().minus(Duration.ofHours(windowHours));

        Map<Severity, Long> bySeverity = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            bySeverity.put(severity, 0L);
        }
        for (Object[] row : events.countBySeveritySince(since)) {
            bySeverity.put((Severity) row[0], (Long) row[1]);
        }

        Map<AgentStatus, Long> byStatus = new EnumMap<>(AgentStatus.class);
        for (AgentStatus status : AgentStatus.values()) {
            byStatus.put(status, agents.countByStatus(status));
        }

        List<CountItem> topAiTools = toCountItems(
                events.topAiToolsSince(EventType.AI_TOOL_USAGE, since, PageRequest.of(0, TOP_N)));
        List<CountItem> riskiestAgents = toCountItems(
                events.riskiestAgentsSince(EnumSet.of(Severity.HIGH, Severity.CRITICAL), since,
                        PageRequest.of(0, TOP_N)));

        return new ExposureSummary(windowHours,
                events.countByOccurredAtGreaterThanEqual(since),
                events.countByActionAndOccurredAtGreaterThanEqual(EventAction.BLOCKED, since),
                bySeverity, topAiTools, riskiestAgents, byStatus);
    }

    private static List<CountItem> toCountItems(List<Object[]> rows) {
        return rows.stream().map(row -> new CountItem((String) row[0], (Long) row[1])).toList();
    }
}
