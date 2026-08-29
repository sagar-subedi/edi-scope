package com.edilens.model;

/**
 * Distinct validation issue categories reported by EDI Lens.
 */
public enum IssueCategory {
    INVALID_FORMAT("EDI Lens: Invalid field format"),
    EXCEEDS_MAX_LENGTH("EDI Lens: Value exceeds maximum length"),
    BELOW_MIN_LENGTH("EDI Lens: Value below minimum length"),
    MISSING_REQUIRED("EDI Lens: Required value is missing"),
    UNKNOWN_QUALIFIER("EDI Lens: Unknown qualifier code"),
    UNRECOGNIZED_SEGMENT("EDI Lens: Unrecognized segment tag"),
    REPEAT_LIMIT_EXCEEDED("EDI Lens: Segment occurrence limit exceeded"),
    CONTROL_COUNT_MISMATCH("EDI Lens: Control count mismatch"),
    MALFORMED_ENVELOPE("EDI Lens: Malformed envelope structure");

    private final String label;

    IssueCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
