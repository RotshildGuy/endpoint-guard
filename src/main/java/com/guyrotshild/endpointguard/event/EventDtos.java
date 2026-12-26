package com.guyrotshild.endpointguard.event;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.guyrotshild.endpointguard.agent.AgentStatus;

public final class EventDtos {

    private EventDtos() {
    }

    /** aiTool is required only for AI_TOOL_USAGE. occurredAt defaults to the time the server received it. */
    public record ReportEventRequest(
            @NotNull EventType type,
            @NotNull Severity severity,
            @NotBlank @Size(max = 255) String processName,
            @Size(max = 100) String aiTool,
            @Size(max = 1000) String details,
            Instant occurredAt) {
    }

    public record EventDecisionResponse(Long eventId, EventAction action, String reason, AgentStatus agentStatus) {
    }

    public record SecurityEventResponse(
            Long id,
            Long agentId,
            String hostname,
            EventType type,
            Severity severity,
            String processName,
            String aiTool,
            EventAction action,
            Instant occurredAt) {

        public static SecurityEventResponse from(SecurityEvent event) {
            return new SecurityEventResponse(event.getId(), event.getAgent().getId(), event.getAgent().getHostname(),
                    event.getType(), event.getSeverity(), event.getProcessName(), event.getAiTool(),
                    event.getAction(), event.getOccurredAt());
        }
    }
}
