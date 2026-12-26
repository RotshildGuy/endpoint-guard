package com.guyrotshild.endpointguard.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.guyrotshild.endpointguard.event.DecisionEngine.Decision;
import com.guyrotshild.endpointguard.policy.Policy;
import com.guyrotshild.endpointguard.policy.PreventionMode;

class DecisionEngineTest {

    private final DecisionEngine engine = new DecisionEngine();

    private static Policy policy(PreventionMode mode, boolean blockUnsanctioned, String... allowedTools) {
        return new Policy("test", mode, blockUnsanctioned, Set.of(allowedTools), Instant.EPOCH);
    }

    @ParameterizedTest
    @EnumSource(value = Severity.class, names = {"HIGH", "CRITICAL"})
    void preventModeBlocksHighAndCriticalThreats(Severity severity) {
        Decision decision = engine.decide(policy(PreventionMode.PREVENT, true), EventType.RANSOMWARE_ATTEMPT,
                severity, null);

        assertThat(decision.action()).isEqualTo(EventAction.BLOCKED);
    }

    @ParameterizedTest
    @EnumSource(value = Severity.class, names = {"LOW", "MEDIUM"})
    void preventModeOnlyAlertsOnLowerSeverities(Severity severity) {
        Decision decision = engine.decide(policy(PreventionMode.PREVENT, true), EventType.SUSPICIOUS_PROCESS,
                severity, null);

        assertThat(decision.action()).isEqualTo(EventAction.ALERTED);
    }

    @Test
    void detectModeNeverBlocksThreats() {
        Decision decision = engine.decide(policy(PreventionMode.DETECT, true), EventType.RANSOMWARE_ATTEMPT,
                Severity.CRITICAL, null);

        assertThat(decision.action()).isEqualTo(EventAction.ALERTED);
        assertThat(decision.reason()).contains("detect-only");
    }

    @Test
    void sanctionedAiToolIsAllowedCaseInsensitively() {
        Decision decision = engine.decide(policy(PreventionMode.PREVENT, true, "github-copilot"),
                EventType.AI_TOOL_USAGE, Severity.LOW, "  GitHub-Copilot ");

        assertThat(decision.action()).isEqualTo(EventAction.ALERTED);
    }

    @Test
    void unsanctionedAiToolIsBlockedWhenPolicyRequiresIt() {
        Decision decision = engine.decide(policy(PreventionMode.PREVENT, true, "github-copilot"),
                EventType.AI_TOOL_USAGE, Severity.LOW, "some-unknown-llm");

        assertThat(decision.action()).isEqualTo(EventAction.BLOCKED);
        assertThat(decision.reason()).contains("some-unknown-llm");
    }

    @Test
    void unsanctionedAiToolIsOnlyAlertedWhenBlockingIsOff() {
        Decision decision = engine.decide(policy(PreventionMode.PREVENT, false),
                EventType.AI_TOOL_USAGE, Severity.LOW, "some-unknown-llm");

        assertThat(decision.action()).isEqualTo(EventAction.ALERTED);
    }
}
