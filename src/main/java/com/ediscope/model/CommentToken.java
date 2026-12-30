package com.ediscope.model;

/**
 * Represents a single-line comment token (e.g., {@code // note}).
 */
public record CommentToken(int startOffset, int endOffset, String rawText) {
    public String bodyText() {
        String trimmed = rawText.stripLeading();
        if (trimmed.startsWith("//")) {
            return trimmed.substring(2).strip();
        }
        return trimmed.strip();
    }
}
