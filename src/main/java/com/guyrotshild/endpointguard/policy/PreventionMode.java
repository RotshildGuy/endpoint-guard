package com.guyrotshild.endpointguard.policy;

/** DETECT only raises alerts; PREVENT also blocks high-severity threats. */
public enum PreventionMode {
    DETECT,
    PREVENT
}
