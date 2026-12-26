package com.guyrotshild.endpointguard.agent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Optional<Agent> findByHostname(String hostname);

    List<Agent> findByStatus(AgentStatus status);

    List<Agent> findByStatusAndLastSeenBefore(AgentStatus status, Instant cutoff);

    long countByStatus(AgentStatus status);
}
