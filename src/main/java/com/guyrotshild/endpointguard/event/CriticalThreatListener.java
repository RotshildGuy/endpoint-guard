package com.guyrotshild.endpointguard.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.guyrotshild.endpointguard.agent.AgentRepository;

/** Isolates an agent as soon as it reports a critical threat. */
@Component
public class CriticalThreatListener {

    private static final Logger log = LoggerFactory.getLogger(CriticalThreatListener.class);

    private final AgentRepository agents;

    public CriticalThreatListener(AgentRepository agents) {
        this.agents = agents;
    }

    /** Runs synchronously inside the reporting transaction, so the event and the isolation commit together. */
    @EventListener
    public void onEventRecorded(SecurityEventRecorded event) {
        if (event.severity() != Severity.CRITICAL) {
            return;
        }
        agents.findById(event.agentId()).ifPresent(agent -> {
            agent.isolate();
            log.warn("Agent {} isolated after critical event {}", agent.getId(), event.eventId());
        });
    }
}
