package com.ediscope.model;

/**
 * A single validation finding tied to a segment or field offset range.
 */
public class ValidationIssue {
    private final IssueCategory category;
    private final IssueSeverity severity;
    private final String message;
    private final int startOffset;
    private final int endOffset;
    private final RecordSegment segment;
    private final FieldUnit field;
    private final QualifierContext qualifierContext;

    public record QualifierContext(
            InterchangeDialect dialect,
            String release,
            String qualifierId,
            String codeValue
    ) {
    }

    public ValidationIssue(
            IssueCategory category,
            IssueSeverity severity,
            String message,
            int startOffset,
            int endOffset,
            RecordSegment segment,
            FieldUnit field,
            QualifierContext qualifierContext
    ) {
        this.category = category;
        this.severity = severity;
        this.message = message;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.segment = segment;
        this.field = field;
        this.qualifierContext = qualifierContext;
    }

    public IssueCategory getCategory() {
        return category;
    }

    public IssueSeverity getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    public int getStartOffset() {
        return startOffset;
    }

    public int getEndOffset() {
        return endOffset;
    }

    public RecordSegment getSegment() {
        return segment;
    }

    public FieldUnit getField() {
        return field;
    }

    public QualifierContext getQualifierContext() {
        return qualifierContext;
    }
}
