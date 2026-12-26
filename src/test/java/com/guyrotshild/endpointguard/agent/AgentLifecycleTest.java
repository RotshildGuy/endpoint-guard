package com.guyrotshild.endpointguard.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.guyrotshild.endpointguard.policy.Policy;
import com.guyrotshild.endpointguard.policy.PreventionMode;

class AgentLifecycleTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private final Policy policy = new Policy("test", PreventionMode.PREVENT, true, Set.of(), T0);

    @Test
    void newAgentStartsOnline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.ONLINE);
        assertThat(agent.getLastSeen()).isEqualTo(T0);
    }

    @Test
    void heartbeatBringsOfflineAgentBackOnline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.markOffline();

        agent.heartbeat(T0.plusSeconds(600));

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.ONLINE);
        assertThat(agent.getLastSeen()).isEqualTo(T0.plusSeconds(600));
    }

    @Test
    void heartbeatDoesNotReleaseIsolatedAgent() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.isolate();

        agent.heartbeat(T0.plusSeconds(60));

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.ISOLATED);
    }

    @Test
    void isolatedAgentIsNotMarkedOffline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.isolate();

        agent.markOffline();

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.ISOLATED);
    }

    @Test
    void releaseReturnsIsolatedAgentToOffline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.isolate();

        agent.release();

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.OFFLINE);
    }

    @Test
    void releaseDoesNotChangeLastSeen() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.isolate();

        agent.release();

        assertThat(agent.getLastSeen()).isEqualTo(T0);
    }

    @Test
    void releaseKeepsOnlineAgentOnline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);

        agent.release();

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.ONLINE);
    }

    @Test
    void releaseKeepsOfflineAgentOffline() {
        Agent agent = new Agent("host-1", "Windows 11", "1.0.0", policy, T0);
        agent.markOffline();

        agent.release();

        assertThat(agent.getStatus()).isEqualTo(AgentStatus.OFFLINE);
    }
}
