package com.guyrotshild.endpointguard.event;

import org.springframework.stereotype.Component;

import com.guyrotshild.endpointguard.policy.AiTools;
import com.guyrotshild.endpointguard.policy.Policy;
import com.guyrotshild.endpointguard.policy.PreventionMode;

/**
 * Decides whether reported activity is blocked or only alerted, based on the agent's policy.
 * Kept free of persistence and web code so the rules are easy to unit test.
 */
@Component
public class DecisionEngine {

    public Decision decide(Policy policy, EventType type, Severity severity, String aiTool) {
        if (type == EventType.AI_TOOL_USAGE) {
            return decideAiToolUsage(policy, aiTool);
        }
        if (policy.getMode() == PreventionMode.PREVENT && severity.isAtLeast(Severity.HIGH)) {
            return new Decision(EventAction.BLOCKED, "Prevention mode blocks " + severity + " threats");
        }
        String reason = policy.getMode() == PreventionMode.DETECT
                ? "Policy is in detect-only mode"
                : "Severity is below the blocking threshold";
        return new Decision(EventAction.ALERTED, reason);
    }

    private Decision decideAiToolUsage(Policy policy, String aiTool) {
        String tool = AiTools.normalize(aiTool);
        if (policy.allows(tool)) {
            return new Decision(EventAction.ALERTED, "AI tool '" + tool + "' is sanctioned");
        }
        if (policy.isBlockUnsanctionedAiTools()) {
            return new Decision(EventAction.BLOCKED, "AI tool '" + tool + "' is not on the allow list");
        }
        return new Decision(EventAction.ALERTED, "AI tool '" + tool + "' is unsanctioned but allowed by policy");
    }

    public record Decision(EventAction action, String reason) {
    }
}
