package com.guyrotshild.endpointguard.agent;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AgentDtos {

    private AgentDtos() {
    }

    /** policyId is optional: without it the agent gets the default policy. */
    public record RegisterAgentRequest(
            @NotBlank @Size(max = 255) String hostname,
            @NotBlank @Size(max = 100) String os,
            @NotBlank @Size(max = 50) String agentVersion,
            Long policyId) {
    }

    public record AssignPolicyRequest(@NotNull Long policyId) {
    }

    public record AgentResponse(
            Long id,
            String hostname,
            String os,
            String agentVersion,
            AgentStatus status,
            Instant lastSeen,
            Long policyId,
            String policyName) {

        public static AgentResponse from(Agent agent) {
            return new AgentResponse(agent.getId(), agent.getHostname(), agent.getOs(), agent.getAgentVersion(),
                    agent.getStatus(), agent.getLastSeen(), agent.getPolicy().getId(), agent.getPolicy().getName());
        }
    }

    /** Returned on heartbeat, so the agent knows whether it must pull a newer policy. */
    public record HeartbeatResponse(AgentStatus status, Long policyId, long policyVersion) {
    }

    public record RegistrationResult(AgentResponse agent, boolean created) {
    }
}
