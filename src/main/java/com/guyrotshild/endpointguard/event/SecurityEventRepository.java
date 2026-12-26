package com.guyrotshild.endpointguard.event;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    @Query(value = """
            select e from SecurityEvent e
            where (:agentId is null or e.agent.id = :agentId)
              and (:severity is null or e.severity = :severity)
            """,
            countQuery = """
            select count(e) from SecurityEvent e
            where (:agentId is null or e.agent.id = :agentId)
              and (:severity is null or e.severity = :severity)
            """)
    Page<SecurityEvent> search(@Param("agentId") Long agentId, @Param("severity") Severity severity,
                               Pageable pageable);

    long countByOccurredAtGreaterThanEqual(Instant since);

    long countByActionAndOccurredAtGreaterThanEqual(EventAction action, Instant since);

    @Query("""
            select e.severity, count(e) from SecurityEvent e
            where e.occurredAt >= :since
            group by e.severity
            """)
    List<Object[]> countBySeveritySince(@Param("since") Instant since);

    @Query("""
            select e.aiTool, count(e) from SecurityEvent e
            where e.type = :type and e.occurredAt >= :since
            group by e.aiTool
            order by count(e) desc
            """)
    List<Object[]> topAiToolsSince(@Param("type") EventType type, @Param("since") Instant since,
                                   Pageable pageable);

    @Query("""
            select e.agent.hostname, count(e) from SecurityEvent e
            where e.severity in :severities and e.occurredAt >= :since
            group by e.agent.hostname
            order by count(e) desc
            """)
    List<Object[]> riskiestAgentsSince(@Param("severities") Collection<Severity> severities,
                                       @Param("since") Instant since, Pageable pageable);
}
