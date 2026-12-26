package com.guyrotshild.endpointguard.policy;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class PolicyDtos {

    private PolicyDtos() {
    }

    public record PolicyRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull PreventionMode mode,
            boolean blockUnsanctionedAiTools,
            Set<@NotBlank @Size(max = 100) String> allowedAiTools) {
    }

    public record PolicyResponse(
            Long id,
            String name,
            PreventionMode mode,
            boolean blockUnsanctionedAiTools,
            Set<String> allowedAiTools,
            long version,
            Instant updatedAt) {

        public static PolicyResponse from(Policy policy) {
            return new PolicyResponse(policy.getId(), policy.getName(), policy.getMode(),
                    policy.isBlockUnsanctionedAiTools(), new TreeSet<>(policy.getAllowedAiTools()),
                    policy.getVersion(), policy.getUpdatedAt());
        }
    }
}
