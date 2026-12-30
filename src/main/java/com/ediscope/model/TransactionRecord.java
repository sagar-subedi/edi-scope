package com.ediscope.model;

import com.ediscope.schema.MessageDescriptor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a transaction set (X12 ST..SE), message (EDIFACT UNH..UNT), or VDA record group.
 */
public class TransactionRecord {
    private final String id;
    private final String messageCode;
    private final String releaseId;
    private final MessageDescriptor messageDescriptor;
    private final RecordSegment startSegment;
    private RecordSegment endSegment;
    private final List<RecordSegment> segments = new ArrayList<>();
    private final MessageGroup groupParent;

    public TransactionRecord(
            String id,
            String messageCode,
            String releaseId,
            MessageDescriptor messageDescriptor,
            RecordSegment startSegment,
            MessageGroup groupParent
    ) {
        this.id = id != null ? id : "";
        this.messageCode = messageCode != null ? messageCode : "";
        this.releaseId = releaseId != null ? releaseId : "";
        this.messageDescriptor = messageDescriptor;
        this.startSegment = startSegment;
        this.groupParent = groupParent;
    }

    public String getId() {
        return id;
    }

    public String getMessageCode() {
        return messageCode;
    }

    public String getReleaseId() {
        return releaseId;
    }

    public MessageDescriptor getMessageDescriptor() {
        return messageDescriptor;
    }

    public RecordSegment getStartSegment() {
        return startSegment;
    }

    public RecordSegment getEndSegment() {
        return endSegment;
    }

    public void setEndSegment(RecordSegment endSegment) {
        this.endSegment = endSegment;
    }

    public List<RecordSegment> getSegments() {
        return Collections.unmodifiableList(segments);
    }

    public void addSegment(RecordSegment segment) {
        segments.add(segment);
    }

    public MessageGroup getGroupParent() {
        return groupParent;
    }

    public RecordSegment getFirstSegment() {
        if (startSegment != null) return startSegment;
        return segments.isEmpty() ? null : segments.get(0);
    }

    public RecordSegment getLastSegment() {
        if (endSegment != null) return endSegment;
        return segments.isEmpty() ? startSegment : segments.get(segments.size() - 1);
    }

    public int getStartOffset() {
        RecordSegment first = getFirstSegment();
        return first != null ? first.getStartOffset() : 0;
    }

    public int getEndOffset() {
        RecordSegment last = getLastSegment();
        return last != null ? last.getEndOffset() : 0;
    }

    public void collectLeafSegments(List<RecordSegment> target) {
        if (startSegment != null) target.add(startSegment);
        for (RecordSegment seg : segments) {
            seg.collectLeafSegments(target);
        }
        if (endSegment != null) target.add(endSegment);
    }

    public int countLeafSegments() {
        int count = (startSegment != null ? 1 : 0) + (endSegment != null ? 1 : 0);
        for (RecordSegment seg : segments) {
            count += seg.countLeafSegments();
        }
        return count;
    }

    public String getDisplayLabel() {
        String name = messageDescriptor != null ? messageDescriptor.name() : "";
        if (!messageCode.isEmpty() && !name.isEmpty()) {
            return messageCode + " — " + name + (!id.isEmpty() ? " (#" + id + ")" : "");
        }
        if (!messageCode.isEmpty()) {
            return "Transaction " + messageCode + (!id.isEmpty() ? " (#" + id + ")" : "");
        }
        return !id.isEmpty() ? "Transaction #" + id : "Transaction";
    }

    public List<ValidationIssue> collectIssues(InterchangeDialect dialect, boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (startSegment != null) {
            issues.addAll(startSegment.collectIssues(dialect, releaseId, ignoreRequired));
        }
        for (RecordSegment seg : segments) {
            issues.addAll(seg.collectIssues(dialect, releaseId, ignoreRequired));
        }
        if (endSegment != null) {
            issues.addAll(endSegment.collectIssues(dialect, releaseId, ignoreRequired));
            // Verify segment count in SE01 (X12) or UNT01 (EDIFACT)
            if (dialect == InterchangeDialect.X12 || dialect == InterchangeDialect.EDIFACT) {
                String declaredRaw = endSegment.getFieldValue(1);
                if (!declaredRaw.isEmpty() && declaredRaw.matches("\\d+")) {
                    int declared = Integer.parseInt(declaredRaw);
                    int actual = countLeafSegments();
                    if (declared != actual) {
                        FieldUnit countField = endSegment.getField(1);
                        int start = countField != null ? countField.getStartOffset() : endSegment.getStartOffset();
                        int end = countField != null ? countField.getEndOffset() : endSegment.getEndOffset();
                        issues.add(new ValidationIssue(
                                IssueCategory.CONTROL_COUNT_MISMATCH,
                                IssueSeverity.ERROR,
                                endSegment.getTag() + "01 declares " + declared + " segments, but transaction contains " + actual,
                                start,
                                Math.max(start + 1, end),
                                endSegment,
                                countField,
                                null
                        ));
                    }
                }
            }
            // Verify matching control numbers
            if (startSegment != null && (dialect == InterchangeDialect.X12 || dialect == InterchangeDialect.EDIFACT)) {
                String startControl = startSegment.getFieldValue(dialect == InterchangeDialect.X12 ? 2 : 1);
                String endControl = endSegment.getFieldValue(2);
                if (!startControl.isEmpty() && !endControl.isEmpty() && !startControl.equals(endControl)) {
                    issues.add(new ValidationIssue(
                            IssueCategory.MALFORMED_ENVELOPE,
                            IssueSeverity.ERROR,
                            "Control number mismatch: " + startSegment.getTag() + " has '" + startControl + "', "
                                    + endSegment.getTag() + " has '" + endControl + "'",
                            endSegment.getStartOffset(),
                            endSegment.getEndOffset(),
                            endSegment,
                            endSegment.getField(2),
                            null
                    ));
                }
            }
        }
        return issues;
    }
}
