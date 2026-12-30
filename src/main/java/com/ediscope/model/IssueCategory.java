package com.ediscope.model;

/**
 * Distinct validation issue categories reported by EDI Scope.
 */
public enum IssueCategory {
    INVALID_FORMAT("EDI Scope: Invalid field format"),
    EXCEEDS_MAX_LENGTH("EDI Scope: Value exceeds maximum length"),
    BELOW_MIN_LENGTH("EDI Scope: Value below minimum length"),
    MISSING_REQUIRED("EDI Scope: Required value is missing"),
    UNKNOWN_QUALIFIER("EDI Scope: Unknown qualifier code"),
    UNRECOGNIZED_SEGMENT("EDI Scope: Unrecognized segment tag"),
    REPEAT_LIMIT_EXCEEDED("EDI Scope: Segment occurrence limit exceeded"),
    CONTROL_COUNT_MISMATCH("EDI Scope: Control count mismatch"),
    MALFORMED_ENVELOPE("EDI Scope: Malformed envelope structure");

    private final String label;

    IssueCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
