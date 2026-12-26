package com.guyrotshild.endpointguard.event;

import java.time.Clock;
import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guyrotshild.endpointguard.agent.Agent;
import com.guyrotshild.endpointguard.agent.AgentService;
import com.guyrotshild.endpointguard.common.InvalidRequestException;
import com.guyrotshild.endpointguard.common.PageResponse;
import com.guyrotshild.endpointguard.event.DecisionEngine.Decision;
import com.guyrotshild.endpointguard.event.EventDtos.EventDecisionResponse;
import com.guyrotshild.endpointguard.event.EventDtos.ReportEventRequest;
import com.guyrotshild.endpointguard.event.EventDtos.SecurityEventResponse;
import com.guyrotshild.endpointguard.policy.AiTools;

@Service
public class SecurityEventService {

    private static final int MAX_PAGE_SIZE = 100;

    private final SecurityEventRepository events;
    private final AgentService agentService;
    private final DecisionEngine decisionEngine;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public SecurityEventService(SecurityEventRepository events, AgentService agentService,
                                DecisionEngine decisionEngine, ApplicationEventPublisher publisher, Clock clock) {
        this.events = events;
        this.agentService = agentService;
        this.decisionEngine = decisionEngine;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** Stores the event, decides block/alert by policy, and notifies listeners. */
    @Transactional
    public EventDecisionResponse report(Long agentId, ReportEventRequest request) {
        Agent agent = agentService.findAgent(agentId);
        String aiTool = AiTools.normalize(request.aiTool());
        if (request.type() == EventType.AI_TOOL_USAGE && aiTool == null) {
            throw new InvalidRequestException("aiTool is required for AI_TOOL_USAGE events");
        }

        Instant now = clock.instant();
        Decision decision = decisionEngine.decide(agent.getPolicy(), request.type(), request.severity(), aiTool);
        Instant occurredAt = request.occurredAt() != null ? request.occurredAt() : now;

        SecurityEvent saved = events.save(new SecurityEvent(agent, request.type(), request.severity(),
                request.processName(), aiTool, request.details(), decision.action(), occurredAt, now));
        agent.heartbeat(now); // reporting an event also proves the agent is alive

        publisher.publishEvent(new SecurityEventRecorded(saved.getId(), agent.getId(),
                saved.getSeverity(), saved.getAction()));

        return new EventDecisionResponse(saved.getId(), decision.action(), decision.reason(), agent.getStatus());
    }

    @Transactional(readOnly = true)
    public PageResponse<SecurityEventResponse> search(Long agentId, Severity severity, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("page must be >= 0 and size between 1 and " + MAX_PAGE_SIZE);
        }
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt"));
        return PageResponse.from(events.search(agentId, severity, pageRequest).map(SecurityEventResponse::from));
    }
}
