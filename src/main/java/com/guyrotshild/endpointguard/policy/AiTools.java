package com.guyrotshild.endpointguard.policy;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** AI tool names are compared case-insensitively, so they are stored in one normalized form. */
public final class AiTools {

    private AiTools() {
    }

    public static String normalize(String tool) {
        if (tool == null || tool.isBlank()) {
            return null;
        }
        return tool.trim().toLowerCase(Locale.ROOT);
    }

    public static Set<String> normalizeAll(Collection<String> tools) {
        if (tools == null) {
            return Set.of();
        }
        return tools.stream()
                .map(AiTools::normalize)
                .filter(tool -> tool != null)
                .collect(Collectors.toSet());
    }
}
