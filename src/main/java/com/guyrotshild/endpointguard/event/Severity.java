package com.guyrotshild.endpointguard.event;

/** Declared from lowest to highest, so the enum order is the severity order. */
public enum Severity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public boolean isAtLeast(Severity other) {
        return compareTo(other) >= 0;
    }
}
