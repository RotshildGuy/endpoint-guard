package com.guyrotshild.endpointguard.policy;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A protection policy that agents pull from the server.
 * The JPA version doubles as the policy version agents compare against on heartbeat.
 */
@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PreventionMode mode;

    @Column(nullable = false)
    private boolean blockUnsanctionedAiTools;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "policy_allowed_ai_tools", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "tool", nullable = false, length = 100)
    private Set<String> allowedAiTools = new HashSet<>();

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Policy() {
    }

    public Policy(String name, PreventionMode mode, boolean blockUnsanctionedAiTools,
                  Set<String> allowedAiTools, Instant now) {
        this.name = name;
        this.mode = mode;
        this.blockUnsanctionedAiTools = blockUnsanctionedAiTools;
        this.allowedAiTools = new HashSet<>(AiTools.normalizeAll(allowedAiTools));
        this.updatedAt = now;
    }

    public void update(String name, PreventionMode mode, boolean blockUnsanctionedAiTools,
                       Set<String> allowedAiTools, Instant now) {
        this.name = name;
        this.mode = mode;
        this.blockUnsanctionedAiTools = blockUnsanctionedAiTools;
        this.allowedAiTools.clear();
        this.allowedAiTools.addAll(AiTools.normalizeAll(allowedAiTools));
        this.updatedAt = now;
    }

    public boolean allows(String aiTool) {
        String normalized = AiTools.normalize(aiTool);
        return normalized != null && allowedAiTools.contains(normalized);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public PreventionMode getMode() {
        return mode;
    }

    public boolean isBlockUnsanctionedAiTools() {
        return blockUnsanctionedAiTools;
    }

    public Set<String> getAllowedAiTools() {
        return Set.copyOf(allowedAiTools);
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version == null ? 0 : version;
    }
}
