package com.guyrotshild.endpointguard.agent;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.guyrotshild.endpointguard.policy.Policy;

/** An endpoint agent installed on a machine and reporting to the server. */
@Entity
@Table(name = "agents")
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String hostname;

    @Column(nullable = false, length = 100)
    private String os;

    @Column(nullable = false, length = 50)
    private String agentVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgentStatus status;

    @Column(nullable = false)
    private Instant lastSeen;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    protected Agent() {
    }

    public Agent(String hostname, String os, String agentVersion, Policy policy, Instant now) {
        this.hostname = hostname;
        this.os = os;
        this.agentVersion = agentVersion;
        this.policy = policy;
        this.status = AgentStatus.ONLINE;
        this.lastSeen = now;
    }

    /** An agent that restarts registers again with the same hostname. */
    public void reRegister(String os, String agentVersion, Instant now) {
        this.os = os;
        this.agentVersion = agentVersion;
        heartbeat(now);
    }

    /** A heartbeat brings an OFFLINE agent back online, but never releases an ISOLATED one. */
    public void heartbeat(Instant now) {
        this.lastSeen = now;
        if (status == AgentStatus.OFFLINE) {
            status = AgentStatus.ONLINE;
        }
    }

    public void markOffline() {
        if (status == AgentStatus.ONLINE) {
            status = AgentStatus.OFFLINE;
        }
    }

    public void isolate() {
        status = AgentStatus.ISOLATED;
    }

    /**
     * Ends isolation. The server has not heard from the machine yet, so it becomes OFFLINE and lastSeen is unchanged;
     * the next heartbeat brings it back ONLINE.
     */
    public void release() {
        if (status == AgentStatus.ISOLATED) {
            status = AgentStatus.OFFLINE;
        }
    }

    public void assignPolicy(Policy policy) {
        this.policy = policy;
    }

    public Long getId() {
        return id;
    }

    public String getHostname() {
        return hostname;
    }

    public String getOs() {
        return os;
    }

    public String getAgentVersion() {
        return agentVersion;
    }

    public AgentStatus getStatus() {
        return status;
    }

    public Instant getLastSeen() {
        return lastSeen;
    }

    public Policy getPolicy() {
        return policy;
    }
}
