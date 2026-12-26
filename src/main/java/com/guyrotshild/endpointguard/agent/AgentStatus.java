package com.guyrotshild.endpointguard.agent;

/**
 * ONLINE  - sent a heartbeat recently.
 * OFFLINE - missed heartbeats for longer than the configured timeout.
 * ISOLATED - cut off after a critical threat; only an admin can release it.
 */
public enum AgentStatus {
    ONLINE,
    OFFLINE,
    ISOLATED
}
