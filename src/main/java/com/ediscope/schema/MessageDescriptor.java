package com.ediscope.schema;

/**
 * Human-readable metadata for a transaction set / message type (e.g., X12 850 or EDIFACT ORDERS).
 */
public record MessageDescriptor(String code, String name, String description) {
}
