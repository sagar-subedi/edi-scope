package com.ediscope.parser;

import com.ediscope.model.*;
import com.ediscope.parser.TokenStreamScanner.CommentStreamToken;
import com.ediscope.parser.TokenStreamScanner.SegmentStreamToken;
import com.ediscope.parser.TokenStreamScanner.StreamToken;
import com.ediscope.schema.FieldBlueprint;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.schema.MessageDescriptor;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.schema.SegmentBlueprint;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser for fixed-width 128-character VDA automotive records (4905, 4913, etc.).
 */
public class VdaDialectParser extends AbstractDialectParser {
    public static final int RECORD_LENGTH = 128;

    public VdaDialectParser(SchemaRegistry schemaRegistry) {
        super(schemaRegistry);
    }

    @Override
    public InterchangeDialect getDialect() {
        return InterchangeDialect.VDA;
    }

    @Override
    public ParsedTransmission parse(String sourceText) {
        String source = sourceText != null ? sourceText : "";
        String lineEnding = source.contains("\r\n") ? "\r\n" : "\n";
        DelimiterSet delimiters = DelimiterSet.vdaDefaults(lineEnding);
        ParsedTransmission transmission = new ParsedTransmission(InterchangeDialect.VDA, delimiters, null);
        transmission.setSourceText(source);

        ReleaseCatalog catalog = schemaRegistry.getCatalog(InterchangeDialect.VDA, SchemaRegistry.defaultReleaseFor(InterchangeDialect.VDA));
        List<StreamToken> tokens = TokenStreamScanner.scanFixedWidth(source, RECORD_LENGTH);

        TransmissionEnvelope env = null;
        MessageGroup group = null;
        TransactionRecord tx = null;
        List<CommentToken> pendingComments = new ArrayList<>();

        for (StreamToken token : tokens) {
            if (token instanceof CommentStreamToken ct) {
                pendingComments.add(ct.comment());
                continue;
            }
            SegmentStreamToken st = (SegmentStreamToken) token;
            String raw = st.rawText();
            String tag = raw.length() >= 3 ? raw.substring(0, 3) : raw;
            SegmentBlueprint segBp = catalog != null ? catalog.getSegment(tag) : null;

            RecordSegment seg = new RecordSegment(tag, st.startOffset(), st.endOffset(), raw, st.endingDelimiter(), false, 0);
            seg.setBlueprint(segBp);
            seg.setReleaseId(SchemaRegistry.defaultReleaseFor(InterchangeDialect.VDA));
            for (CommentToken c : pendingComments) seg.addLeadingComment(c);
            pendingComments.clear();

            if (raw.length() != RECORD_LENGTH) {
                transmission.addParserIssue(new ValidationIssue(
                        IssueCategory.INVALID_FORMAT,
                        IssueSeverity.WARNING,
                        "VDA record '" + tag + "' has length " + raw.length() + " (expected " + RECORD_LENGTH + " bytes)",
                        st.startOffset(),
                        Math.max(st.startOffset() + 1, st.endOffset()),
                        seg,
                        null,
                        null
                ));
            }

            if (segBp != null) {
                int cursor = 3;
                int fieldIdx = 1;
                for (FieldBlueprint fieldBp : segBp.getFields()) {
                    int length = fieldBp.getFixedLength() != null ? fieldBp.getFixedLength() : 0;
                    int endRel = Math.min(raw.length(), cursor + length);
                    String val = cursor < raw.length() ? raw.substring(cursor, endRel) : "";
                    FieldUnit unit = new FieldUnit(
                            seg,
                            FieldKind.SIMPLE,
                            st.startOffset() + cursor,
                            st.startOffset() + endRel,
                            String.format("%02d", fieldIdx),
                            val,
                            val,
                            ""
                    );
                    unit.setBlueprint(fieldBp);
                    seg.addField(unit);
                    cursor += length;
                    fieldIdx++;
                }
            }

            if ("511".equals(tag) || "711".equals(tag)) {
                String msgCode = "511".equals(tag) ? "4905" : "4913";
                MessageDescriptor desc = schemaRegistry.getMessageDescriptor(InterchangeDialect.VDA, "02", msgCode);
                env = new TransmissionEnvelope(seg.getFieldValue(5), seg.getFieldValue(3), seg.getFieldValue(2), seg.getFieldValue(6), "", false, seg);
                group = new MessageGroup("", "02", msgCode, true, null, env);
                tx = new TransactionRecord(seg.getFieldValue(5), msgCode, "02", desc, null, group);
                env.addGroup(group);
                group.addTransaction(tx);
                transmission.addEnvelope(env);
                seg.setEnvelopeParent(env);
                seg.setGroupParent(group);
                seg.setTransactionParent(tx);
            } else if ("519".equals(tag) || "719".equals(tag)) {
                if (env != null) {
                    env.setEndSegment(seg);
                    seg.setEnvelopeParent(env);
                    seg.setGroupParent(group);
                    seg.setTransactionParent(tx);
                } else {
                    env = new TransmissionEnvelope("", "", "", "", "", true, null);
                    group = new MessageGroup("", "02", "", true, null, env);
                    tx = new TransactionRecord("", "", "02", null, null, group);
                    tx.addSegment(seg);
                    env.addGroup(group);
                    group.addTransaction(tx);
                    transmission.addEnvelope(env);
                }
                tx = null;
                group = null;
                env = null;
            } else {
                if (env == null) {
                    env = new TransmissionEnvelope("", "", "", "", "", true, null);
                    group = new MessageGroup("", "02", "", true, null, env);
                    tx = new TransactionRecord("", "", "02", null, null, group);
                    env.addGroup(group);
                    group.addTransaction(tx);
                    transmission.addEnvelope(env);
                }
                seg.setEnvelopeParent(env);
                seg.setGroupParent(group);
                seg.setTransactionParent(tx);
                tx.addSegment(seg);
            }
        }

        for (CommentToken c : pendingComments) {
            transmission.addTrailingComment(c);
        }
        transmission.rebuildSegmentIndex();
        return transmission;
    }
}
