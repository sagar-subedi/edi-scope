package com.ediscope.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Root AST for a parsed EDI document containing envelopes, separators, comments, and lookup helpers.
 */
public class ParsedTransmission {
    private final InterchangeDialect dialect;
    private final DelimiterSet delimiters;
    private final RecordSegment adviceSegment; // e.g., EDIFACT UNA
    private final List<TransmissionEnvelope> envelopes = new ArrayList<>();
    private final List<CommentToken> trailingComments = new ArrayList<>();
    private final List<RecordSegment> allLeafSegments = new ArrayList<>();
    private final List<ValidationIssue> parserIssues = new ArrayList<>();
    private String sourceText = "";

    public ParsedTransmission(InterchangeDialect dialect, DelimiterSet delimiters, RecordSegment adviceSegment) {
        this.dialect = dialect;
        this.delimiters = delimiters != null ? delimiters : new DelimiterSet();
        this.adviceSegment = adviceSegment;
    }

    public InterchangeDialect getDialect() {
        return dialect;
    }

    public DelimiterSet getDelimiters() {
        return delimiters;
    }

    public RecordSegment getAdviceSegment() {
        return adviceSegment;
    }

    public List<TransmissionEnvelope> getEnvelopes() {
        return Collections.unmodifiableList(envelopes);
    }

    public void addEnvelope(TransmissionEnvelope envelope) {
        envelopes.add(envelope);
    }

    public List<CommentToken> getTrailingComments() {
        return Collections.unmodifiableList(trailingComments);
    }

    public void addTrailingComment(CommentToken comment) {
        trailingComments.add(comment);
    }

    public void addParserIssue(ValidationIssue issue) {
        parserIssues.add(issue);
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText != null ? sourceText : "";
    }

    public void rebuildSegmentIndex() {
        allLeafSegments.clear();
        if (adviceSegment != null) {
            allLeafSegments.add(adviceSegment);
        }
        for (TransmissionEnvelope env : envelopes) {
            env.collectLeafSegments(allLeafSegments);
        }
    }

    public List<RecordSegment> getLeafSegments() {
        if (allLeafSegments.isEmpty() && (adviceSegment != null || !envelopes.isEmpty())) {
            rebuildSegmentIndex();
        }
        return Collections.unmodifiableList(allLeafSegments);
    }

    public record LookupResult(RecordSegment segment, FieldUnit field, FieldUnit component) {
    }

    public LookupResult findAtOffset(int offset) {
        for (RecordSegment seg : getLeafSegments()) {
            if (offset >= seg.getStartOffset() && offset <= seg.getEndOffset()) {
                for (FieldUnit field : seg.getFields()) {
                    if (offset >= field.getStartOffset() && offset <= field.getEndOffset()) {
                        if (field.isComposite()) {
                            for (FieldUnit comp : field.getComponents()) {
                                if (offset >= comp.getStartOffset() && offset <= comp.getEndOffset()) {
                                    return new LookupResult(seg, field, comp);
                                }
                            }
                        }
                        return new LookupResult(seg, field, null);
                    }
                }
                return new LookupResult(seg, null, null);
            }
        }
        return null;
    }

    public List<ValidationIssue> getAllIssues(boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>(parserIssues);
        if (adviceSegment != null) {
            issues.addAll(adviceSegment.collectIssues(dialect, null, ignoreRequired));
        }
        for (TransmissionEnvelope env : envelopes) {
            issues.addAll(env.collectIssues(dialect, ignoreRequired));
        }
        return issues;
    }

    public List<ValidationIssue> getAllIssues() {
        return getAllIssues(dialect == InterchangeDialect.VDA);
    }

    public TransmissionSummary buildSummary() {
        int groupCount = 0;
        int txCount = 0;
        String sender = "";
        String receiver = "";
        String controlNum = "";
        String release = "";
        String title = dialect.getDisplayName() + " Transmission";
        boolean titleSet = false;

        for (TransmissionEnvelope env : envelopes) {
            if (sender.isEmpty() && !env.getSenderId().isEmpty()) sender = env.getSenderId();
            if (receiver.isEmpty() && !env.getReceiverId().isEmpty()) receiver = env.getReceiverId();
            if (controlNum.isEmpty() && !env.getId().isEmpty()) controlNum = env.getId();
            for (MessageGroup grp : env.getGroups()) {
                if (!grp.isSynthetic()) groupCount++;
                if (release.isEmpty() && !grp.getReleaseId().isEmpty()) release = grp.getReleaseId();
                for (TransactionRecord tx : grp.getTransactions()) {
                    txCount++;
                    if (release.isEmpty() && !tx.getReleaseId().isEmpty()) release = tx.getReleaseId();
                    if (!titleSet) {
                        if (tx.getMessageDescriptor() != null && !tx.getMessageDescriptor().name().isEmpty()) {
                            title = tx.getMessageCode() + " — " + tx.getMessageDescriptor().name();
                            titleSet = true;
                        } else if (!tx.getMessageCode().isEmpty()) {
                            title = "Transaction " + tx.getMessageCode();
                            titleSet = true;
                        }
                    }
                }
            }
        }

        List<RecordSegment> leaves = getLeafSegments();
        int fieldCount = 0;
        for (RecordSegment seg : leaves) {
            fieldCount += seg.getFields().size();
        }
        int issueCount = getAllIssues().size();
        return new TransmissionSummary(
                title,
                dialect,
                release,
                sender,
                receiver,
                controlNum,
                envelopes.size(),
                groupCount,
                txCount,
                leaves.size(),
                fieldCount,
                issueCount
        );
    }
}
