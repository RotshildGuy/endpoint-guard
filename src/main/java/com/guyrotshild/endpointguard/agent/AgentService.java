package com.guyrotshild.endpointguard.agent;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guyrotshild.endpointguard.agent.AgentDtos.AgentResponse;
import com.guyrotshild.endpointguard.agent.AgentDtos.HeartbeatResponse;
import com.guyrotshild.endpointguard.agent.AgentDtos.RegisterAgentRequest;
import com.guyrotshild.endpointguard.agent.AgentDtos.RegistrationResult;
import com.guyrotshild.endpointguard.common.NotFoundException;
import com.guyrotshild.endpointguard.policy.Policy;
import com.guyrotshild.endpointguard.policy.PolicyDtos.PolicyResponse;
import com.guyrotshild.endpointguard.policy.PolicyService;

@Service
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final AgentRepository agents;
    private final PolicyService policyService;
    private final Clock clock;
    private final Duration agentTimeout;

    public AgentService(AgentRepository agents, PolicyService policyService, Clock clock,
                        @Value("${endpointguard.agent-timeout:5m}") Duration agentTimeout) {
        this.agents = agents;
        this.policyService = policyService;
        this.clock = clock;
        this.agentTimeout = agentTimeout;
    }

    /** Registration is idempotent per hostname: a restarted agent updates its existing record. */
    @Transactional
    public RegistrationResult register(RegisterAgentRequest request) {
        Instant now = clock.instant();
        Policy requestedPolicy = request.policyId() == null ? null : policyService.findPolicy(request.policyId());

        return agents.findByHostname(request.hostname())
                .map(existing -> {
                    existing.reRegister(request.os(), request.agentVersion(), now);
                    if (requestedPolicy != null) {
                        existing.assignPolicy(requestedPolicy);
                    }
                    return new RegistrationResult(AgentResponse.from(existing), false);
                })
                .orElseGet(() -> {
                    Policy policy = requestedPolicy != null ? requestedPolicy : policyService.defaultPolicy();
                    Agent agent = agents.save(new Agent(request.hostname(), request.os(), request.agentVersion(),
                            policy, now));
                    log.info("Registered agent {} ({})", agent.getId(), agent.getHostname());
                    return new RegistrationResult(AgentResponse.from(agent), true);
                });
    }

    @Transactional
    public HeartbeatResponse heartbeat(Long agentId) {
        Agent agent = findAgent(agentId);
        agent.heartbeat(clock.instant());
        return new HeartbeatResponse(agent.getStatus(), agent.getPolicy().getId(), agent.getPolicy().getVersion());
    }

    @Transactional(readOnly = true)
    public List<AgentResponse> list(AgentStatus status) {
        List<Agent> result = status == null ? agents.findAll() : agents.findByStatus(status);
        return result.stream().map(AgentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AgentResponse get(Long agentId) {
        return AgentResponse.from(findAgent(agentId));
    }

    @Transactional(readOnly = true)
    public PolicyResponse policyFor(Long agentId) {
        return PolicyResponse.from(findAgent(agentId).getPolicy());
    }

    @Transactional
    public AgentResponse assignPolicy(Long agentId, Long policyId) {
        Agent agent = findAgent(agentId);
        agent.assignPolicy(policyService.findPolicy(policyId));
        return AgentResponse.from(agent);
    }

    @Transactional
    public AgentResponse release(Long agentId) {
        Agent agent = findAgent(agentId);
        agent.release(clock.instant());
        log.info("Agent {} released from isolation", agentId);
        return AgentResponse.from(agent);
    }

    /** Marks agents that stopped sending heartbeats as OFFLINE. */
    @Scheduled(fixedDelayString = "${endpointguard.offline-check-interval-ms:60000}")
    @Transactional
    public void markStaleAgentsOffline() {
        Instant cutoff = clock.instant().minus(agentTimeout);
        List<Agent> stale = agents.findByStatusAndLastSeenBefore(AgentStatus.ONLINE, cutoff);
        stale.forEach(Agent::markOffline);
        if (!stale.isEmpty()) {
            log.info("Marked {} agent(s) offline", stale.size());
        }
    }

    @Transactional(readOnly = true)
    public Agent findAgent(Long agentId) {
        return agents.findById(agentId).orElseThrow(() -> NotFoundException.of("Agent", agentId));
    }
}
