package com.ediscope.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a functional group (X12 GS..GE or EDIFACT UNG..UNE), or a synthetic wrapper when absent.
 */
public class MessageGroup {
    private final String id;
    private final String releaseId;
    private final String functionalCode;
    private final boolean synthetic;
    private final RecordSegment startSegment;
    private RecordSegment endSegment;
    private final List<TransactionRecord> transactions = new ArrayList<>();
    private final TransmissionEnvelope envelopeParent;

    public MessageGroup(
            String id,
            String releaseId,
            String functionalCode,
            boolean synthetic,
            RecordSegment startSegment,
            TransmissionEnvelope envelopeParent
    ) {
        this.id = id != null ? id : "";
        this.releaseId = releaseId != null ? releaseId : "";
        this.functionalCode = functionalCode != null ? functionalCode : "";
        this.synthetic = synthetic;
        this.startSegment = startSegment;
        this.envelopeParent = envelopeParent;
    }

    public String getId() {
        return id;
    }

    public String getReleaseId() {
        return releaseId;
    }

    public String getFunctionalCode() {
        return functionalCode;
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

    public List<TransactionRecord> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public void addTransaction(TransactionRecord tx) {
        transactions.add(tx);
    }

    public TransmissionEnvelope getEnvelopeParent() {
        return envelopeParent;
    }

    public RecordSegment getFirstSegment() {
        if (startSegment != null) return startSegment;
        return transactions.isEmpty() ? null : transactions.get(0).getFirstSegment();
    }

    public RecordSegment getLastSegment() {
        if (endSegment != null) return endSegment;
        if (!transactions.isEmpty()) return transactions.get(transactions.size() - 1).getLastSegment();
        return startSegment;
    }

    public void collectLeafSegments(List<RecordSegment> target) {
        if (startSegment != null) target.add(startSegment);
        for (TransactionRecord tx : transactions) {
            tx.collectLeafSegments(target);
        }
        if (endSegment != null) target.add(endSegment);
    }

    public List<ValidationIssue> collectIssues(InterchangeDialect dialect, boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (startSegment != null) {
            issues.addAll(startSegment.collectIssues(dialect, releaseId, ignoreRequired));
        }
        for (TransactionRecord tx : transactions) {
            issues.addAll(tx.collectIssues(dialect, ignoreRequired));
        }
        if (endSegment != null) {
            issues.addAll(endSegment.collectIssues(dialect, releaseId, ignoreRequired));
            if (dialect == InterchangeDialect.X12 || dialect == InterchangeDialect.EDIFACT) {
                String declaredRaw = endSegment.getFieldValue(1);
                if (!declaredRaw.isEmpty() && declaredRaw.matches("\\d+")) {
                    int declared = Integer.parseInt(declaredRaw);
                    int actual = transactions.size();
                    if (declared != actual) {
                        FieldUnit countField = endSegment.getField(1);
                        int start = countField != null ? countField.getStartOffset() : endSegment.getStartOffset();
                        int end = countField != null ? countField.getEndOffset() : endSegment.getEndOffset();
                        issues.add(new ValidationIssue(
                                IssueCategory.CONTROL_COUNT_MISMATCH,
                                IssueSeverity.ERROR,
                                endSegment.getTag() + "01 declares " + declared + " transaction(s), found " + actual,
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
