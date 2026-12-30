package com.ediscope.model;

import com.ediscope.schema.SegmentBlueprint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents either a concrete EDI segment / VDA record or a synthetic loop container node.
 */
public class RecordSegment {
    private final String tag;
    private final int startOffset;
    private final int endOffset; // Exclusive
    private final String rawText;
    private final String endingDelimiter;
    private final boolean syntheticLoop;
    private final int nestingLevel;
    private final List<FieldUnit> fields = new ArrayList<>();
    private final List<RecordSegment> children = new ArrayList<>();
    private final List<CommentToken> leadingComments = new ArrayList<>();
    private SegmentBlueprint blueprint;
    private int occurrenceIndex = 1;
    private String releaseId;
    private TransactionRecord transactionParent;
    private MessageGroup groupParent;
    private TransmissionEnvelope envelopeParent;
    private RecordSegment loopParent;

    public RecordSegment(
            String tag,
            int startOffset,
            int endOffset,
            String rawText,
            String endingDelimiter,
            boolean syntheticLoop,
            int nestingLevel
    ) {
        this.tag = tag;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.rawText = rawText != null ? rawText : "";
        this.endingDelimiter = endingDelimiter != null ? endingDelimiter : "";
        this.syntheticLoop = syntheticLoop;
        this.nestingLevel = nestingLevel;
    }

    public static RecordSegment loopContainer(String loopName, int nestingLevel) {
        return new RecordSegment(loopName, -1, -1, "", "", true, nestingLevel);
    }

    public String getTag() {
        return tag;
    }

    public int getStartOffset() {
        if (syntheticLoop && !children.isEmpty()) {
            return children.get(0).getStartOffset();
        }
        return startOffset;
    }

    public int getEndOffset() {
        if (syntheticLoop && !children.isEmpty()) {
            return children.get(children.size() - 1).getEndOffset();
        }
        return endOffset;
    }

    public int getTagEndOffset() {
        return startOffset + tag.length();
    }

    public String getRawText() {
        return rawText;
    }

    public String getEndingDelimiter() {
        return endingDelimiter;
    }

    public boolean isLoop() {
        return syntheticLoop;
    }

    public int getNestingLevel() {
        return nestingLevel;
    }

    public List<FieldUnit> getFields() {
        return Collections.unmodifiableList(fields);
    }

    public void addField(FieldUnit field) {
        fields.add(field);
    }

    public FieldUnit getField(int oneBasedIndex) {
        int idx = oneBasedIndex - 1;
        if (idx >= 0 && idx < fields.size()) {
            return fields.get(idx);
        }
        return null;
    }

    public String getFieldValue(int oneBasedIndex) {
        FieldUnit unit = getField(oneBasedIndex);
        return unit != null ? unit.getUnescapedValue().trim() : "";
    }

    public List<RecordSegment> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public void addChild(RecordSegment child) {
        children.add(child);
        child.setLoopParent(this);
    }

    public List<CommentToken> getLeadingComments() {
        return Collections.unmodifiableList(leadingComments);
    }

    public void addLeadingComment(CommentToken comment) {
        leadingComments.add(comment);
    }

    public SegmentBlueprint getBlueprint() {
        return blueprint;
    }

    public void setBlueprint(SegmentBlueprint blueprint) {
        this.blueprint = blueprint;
    }

    public String getDescription() {
        if (syntheticLoop) {
            return "Loop " + tag;
        }
        return blueprint != null ? blueprint.getDescription() : "";
    }

    public int getOccurrenceIndex() {
        return occurrenceIndex;
    }

    public void setOccurrenceIndex(int occurrenceIndex) {
        this.occurrenceIndex = occurrenceIndex;
    }

    public String getReleaseId() {
        return releaseId;
    }

    public void setReleaseId(String releaseId) {
        this.releaseId = releaseId;
    }

    public TransactionRecord getTransactionParent() {
        return transactionParent;
    }

    public void setTransactionParent(TransactionRecord transactionParent) {
        this.transactionParent = transactionParent;
    }

    public MessageGroup getGroupParent() {
        return groupParent;
    }

    public void setGroupParent(MessageGroup groupParent) {
        this.groupParent = groupParent;
    }

    public TransmissionEnvelope getEnvelopeParent() {
        return envelopeParent;
    }

    public void setEnvelopeParent(TransmissionEnvelope envelopeParent) {
        this.envelopeParent = envelopeParent;
    }

    public RecordSegment getLoopParent() {
        return loopParent;
    }

    public void setLoopParent(RecordSegment loopParent) {
        this.loopParent = loopParent;
    }

    public void collectLeafSegments(List<RecordSegment> target) {
        if (syntheticLoop) {
            for (RecordSegment child : children) {
                child.collectLeafSegments(target);
            }
        } else {
            target.add(this);
        }
    }

    public boolean containsOffset(int offset) {
        return offset >= getStartOffset() && offset <= getEndOffset();
    }

    public List<ValidationIssue> collectIssues(InterchangeDialect dialect, String effectiveRelease, boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (syntheticLoop) {
            for (RecordSegment child : children) {
                issues.addAll(child.collectIssues(dialect, effectiveRelease, ignoreRequired));
            }
            return issues;
        }
        String release = releaseId != null ? releaseId : effectiveRelease;
        if (blueprint == null) {
            issues.add(new ValidationIssue(
                    IssueCategory.UNRECOGNIZED_SEGMENT,
                    IssueSeverity.INFO,
                    "Segment '" + tag + "' is not in the active schema (" + (release != null ? release : dialect.getDisplayName()) + ")",
                    startOffset,
                    Math.min(endOffset, startOffset + tag.length()),
                    this,
                    null,
                    null
            ));
        } else if (occurrenceIndex > blueprint.getMaxOccurrences()) {
            issues.add(new ValidationIssue(
                    IssueCategory.REPEAT_LIMIT_EXCEEDED,
                    IssueSeverity.ERROR,
                    "Segment '" + tag + "' exceeds maximum occurrences (" + blueprint.getMaxOccurrences() + ")",
                    startOffset,
                    Math.min(endOffset, startOffset + tag.length()),
                    this,
                    null,
                    null
            ));
        }
        for (FieldUnit field : fields) {
            issues.addAll(field.collectIssues(dialect, release, ignoreRequired));
        }
        return issues;
    }

    public String getInlineSummary() {
        if (syntheticLoop) {
            return tag + " (" + countLeafSegments() + " segments)";
        }
        StringBuilder sb = new StringBuilder();
        if (blueprint != null && !blueprint.getDescription().isEmpty()) {
            sb.append(blueprint.getDescription());
        }
        List<String> highlights = new ArrayList<>();
        for (FieldUnit field : fields) {
            if (field.getResolvedQualifierDescription() != null && !field.getResolvedQualifierDescription().isEmpty()) {
                highlights.add(field.getUnescapedValue().trim() + "=" + field.getResolvedQualifierDescription());
            } else if (field.isComposite()) {
                for (FieldUnit comp : field.getComponents()) {
                    if (comp.getResolvedQualifierDescription() != null && !comp.getResolvedQualifierDescription().isEmpty()) {
                        highlights.add(comp.getUnescapedValue().trim() + "=" + comp.getResolvedQualifierDescription());
                    }
                }
            }
            if (highlights.size() >= 3) break;
        }
        if (!highlights.isEmpty()) {
            if (!sb.isEmpty()) sb.append(" — ");
            sb.append(String.join(", ", highlights));
        }
        return sb.toString();
    }

    public int countLeafSegments() {
        if (!syntheticLoop) return 1;
        int count = 0;
        for (RecordSegment child : children) {
            count += child.countLeafSegments();
        }
        return count;
    }
}
