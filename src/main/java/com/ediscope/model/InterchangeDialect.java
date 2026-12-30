package com.ediscope.model;

/**
 * Supported Electronic Data Interchange dialects.
 */
public enum InterchangeDialect {
    X12("X12", "x12"),
    EDIFACT("EDIFACT", "edifact"),
    VDA("VDA", "vda"),
    UNKNOWN("EDI", "edi");

    private final String displayName;
    private final String key;

    InterchangeDialect(String displayName, String key) {
        this.displayName = displayName;
        this.key = key;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getKey() {
        return key;
    }
}
