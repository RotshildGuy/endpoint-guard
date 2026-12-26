package com.guyrotshild.endpointguard.event;

/**
 * Published after an event is stored. Listeners react to it without the reporting code knowing about them.
 * In production this is the message that would go to a Kafka topic.
 */
public record SecurityEventRecorded(Long eventId, Long agentId, Severity severity, EventAction action) {
}
