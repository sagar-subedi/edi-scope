package com.ediscope.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a top-level interchange envelope (X12 ISA..IEA or EDIFACT UNB..UNZ), or a synthetic wrapper.
 */
public class TransmissionEnvelope {
    private final String id;
    private final String senderId;
    private final String receiverId;
    private final String date;
    private final String time;
    private final boolean synthetic;
    private final RecordSegment startSegment;
    private RecordSegment endSegment;
    private final List<MessageGroup> groups = new ArrayList<>();

    public TransmissionEnvelope(
            String id,
            String senderId,
            String receiverId,
            String date,
            String time,
            boolean synthetic,
            RecordSegment startSegment
    ) {
        this.id = id != null ? id : "";
        this.senderId = senderId != null ? senderId.trim() : "";
        this.receiverId = receiverId != null ? receiverId.trim() : "";
        this.date = date != null ? date.trim() : "";
        this.time = time != null ? time.trim() : "";
        this.synthetic = synthetic;
        this.startSegment = startSegment;
    }

    public String getId() {
        return id;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public boolean isSynthetic() {
        return synthetic;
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

    public List<MessageGroup> getGroups() {
        return Collections.unmodifiableList(groups);
    }

    public void addGroup(MessageGroup group) {
        groups.add(group);
    }

    public RecordSegment getFirstSegment() {
        if (startSegment != null) return startSegment;
        return groups.isEmpty() ? null : groups.get(0).getFirstSegment();
    }

    public RecordSegment getLastSegment() {
        if (endSegment != null) return endSegment;
        if (!groups.isEmpty()) return groups.get(groups.size() - 1).getLastSegment();
        return startSegment;
    }

    public void collectLeafSegments(List<RecordSegment> target) {
        if (startSegment != null) target.add(startSegment);
        for (MessageGroup group : groups) {
            group.collectLeafSegments(target);
        }
        if (endSegment != null) target.add(endSegment);
    }

    public List<ValidationIssue> collectIssues(InterchangeDialect dialect, boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (startSegment != null) {
            issues.addAll(startSegment.collectIssues(dialect, null, ignoreRequired));
        }
        for (MessageGroup group : groups) {
            issues.addAll(group.collectIssues(dialect, ignoreRequired));
        }
        if (endSegment != null) {
            issues.addAll(endSegment.collectIssues(dialect, null, ignoreRequired));
            if (dialect == InterchangeDialect.X12 || dialect == InterchangeDialect.EDIFACT) {
                String declaredRaw = endSegment.getFieldValue(1);
                if (!declaredRaw.isEmpty() && declaredRaw.matches("\\d+")) {
                    int declared = Integer.parseInt(declaredRaw);
                    int actual = dialect == InterchangeDialect.X12
                            ? (int) groups.stream().filter(g -> !g.isSynthetic()).count()
                            : groups.stream().mapToInt(g -> g.isSynthetic() ? g.getTransactions().size() : 1).sum();
                    if (declared != actual && actual > 0) {
                        FieldUnit countField = endSegment.getField(1);
                        int start = countField != null ? countField.getStartOffset() : endSegment.getStartOffset();
                        int end = countField != null ? countField.getEndOffset() : endSegment.getEndOffset();
                        issues.add(new ValidationIssue(
                                IssueCategory.CONTROL_COUNT_MISMATCH,
                                IssueSeverity.ERROR,
                                endSegment.getTag() + "01 declares " + declared + " group(s)/message(s), found " + actual,
                                start,
                                Math.max(start + 1, end),
                                endSegment,
                                countField,
                                null
                        ));
                    }
                }
            }
        }
        return issues;
    }
}
