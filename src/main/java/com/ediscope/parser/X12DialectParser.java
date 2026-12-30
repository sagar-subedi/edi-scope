package com.ediscope.parser;

import com.ediscope.model.*;
import com.ediscope.parser.TokenStreamScanner.CommentStreamToken;
import com.ediscope.parser.TokenStreamScanner.SegmentStreamToken;
import com.ediscope.parser.TokenStreamScanner.StreamToken;
import com.ediscope.schema.LoopRule;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.schema.MessageDescriptor;
import com.ediscope.schema.SchemaRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Parser for ANSI X12 and HIPAA EDI documents.
 */
public class X12DialectParser extends AbstractDialectParser {
    public X12DialectParser(SchemaRegistry schemaRegistry) {
        super(schemaRegistry);
    }

    @Override
    public InterchangeDialect getDialect() {
        return InterchangeDialect.X12;
    }

    @Override
    public ParsedTransmission parse(String sourceText) {
        String source = sourceText != null ? sourceText : "";
        DelimiterSet delimiters = detectDelimiters(source);
        ParsedTransmission transmission = new ParsedTransmission(InterchangeDialect.X12, delimiters, null);
        transmission.setSourceText(source);

        char term = delimiters.getSegmentTerminator().charAt(0);
        List<StreamToken> tokens = TokenStreamScanner.scanDelimited(source, term, null);

        List<CommentToken> pendingComments = new ArrayList<>();
        TransmissionEnvelope currentEnv = null;
        MessageGroup currentGroup = null;
        TransactionRecord currentTx = null;
        List<RecordSegment> currentTxBody = new ArrayList<>();
        Map<String, Integer> txTagCounts = new HashMap<>();
        String currentRelease = SchemaRegistry.defaultReleaseFor(InterchangeDialect.X12);

        for (StreamToken token : tokens) {
            if (token instanceof CommentStreamToken ct) {
                pendingComments.add(ct.comment());
                continue;
            }
            SegmentStreamToken st = (SegmentStreamToken) token;
            String tag = extractTag(st.rawText(), delimiters);
            ReleaseCatalog catalog = schemaRegistry.getCatalog(InterchangeDialect.X12, currentRelease);
            RecordSegment seg = new RecordSegment(
                    tag,
                    st.startOffset(),
                    st.endOffset(),
                    st.rawText(),
                    st.endingDelimiter(),
                    false,
                    0
            );
            seg.setReleaseId(currentRelease);
            if (catalog != null) {
                seg.setBlueprint(catalog.getSegment(tag));
            }
            for (CommentToken c : pendingComments) seg.addLeadingComment(c);
            pendingComments.clear();

            parseDelimitedFields(seg, st.rawText(), delimiters, catalog, currentRelease);

            switch (tag) {
                case "ISA" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    currentGroup = null;

                    // Refresh delimiter metadata if a later ISA switches separators
                    String controlNum = seg.getFieldValue(13);
                    String sender = seg.getFieldValue(6);
                    String receiver = seg.getFieldValue(8);
                    String date = seg.getFieldValue(9);
                    String time = seg.getFieldValue(10);
                    currentEnv = new TransmissionEnvelope(controlNum, sender, receiver, date, time, false, seg);
                    seg.setEnvelopeParent(currentEnv);
                    transmission.addEnvelope(currentEnv);
                }
                case "GS" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    if (currentEnv == null) {
                        currentEnv = new TransmissionEnvelope("", "", "", "", "", true, null);
                        transmission.addEnvelope(currentEnv);
                    }
                    String rel = seg.getFieldValue(8);
                    if (!rel.isEmpty()) {
                        currentRelease = rel.length() >= 5 ? rel.substring(0, 5) : rel;
                        seg.setReleaseId(currentRelease);
                    }
                    currentGroup = new MessageGroup(seg.getFieldValue(6), currentRelease, seg.getFieldValue(1), false, seg, currentEnv);
                    seg.setGroupParent(currentGroup);
                    seg.setEnvelopeParent(currentEnv);
                    currentEnv.addGroup(currentGroup);
                }
                case "ST" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTxBody.clear();
                    txTagCounts.clear();
                    if (currentEnv == null) {
                        currentEnv = new TransmissionEnvelope("", "", "", "", "", true, null);
                        transmission.addEnvelope(currentEnv);
                    }
                    if (currentGroup == null) {
                        currentGroup = new MessageGroup("", currentRelease, "", true, null, currentEnv);
                        currentEnv.addGroup(currentGroup);
                    }
                    String msgCode = seg.getFieldValue(1);
                    String txId = seg.getFieldValue(2);
                    MessageDescriptor msgDesc = schemaRegistry.getMessageDescriptor(InterchangeDialect.X12, currentRelease, msgCode);
                    currentTx = new TransactionRecord(txId, msgCode, currentRelease, msgDesc, seg, currentGroup);
                    seg.setTransactionParent(currentTx);
                    seg.setGroupParent(currentGroup);
                    seg.setEnvelopeParent(currentEnv);
                    currentGroup.addTransaction(currentTx);
                }
                case "SE" -> {
                    if (currentTx != null) {
                        flushTransaction(currentTx, currentTxBody, catalog);
                        currentTxBody.clear();
                        currentTx.setEndSegment(seg);
                        seg.setTransactionParent(currentTx);
                        seg.setGroupParent(currentGroup);
                        seg.setEnvelopeParent(currentEnv);
                        currentTx = null;
                    } else {
                        ensureOrphanHost(transmission, currentEnv, currentGroup).addSegment(seg);
                    }
                }
                case "GE" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    if (currentGroup != null && !currentGroup.isSynthetic()) {
                        currentGroup.setEndSegment(seg);
                        seg.setGroupParent(currentGroup);
                        seg.setEnvelopeParent(currentEnv);
                        currentGroup = null;
                    }
                }
                case "IEA" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    currentGroup = null;
                    if (currentEnv != null && !currentEnv.isSynthetic()) {
                        currentEnv.setEndSegment(seg);
                        seg.setEnvelopeParent(currentEnv);
                        currentEnv = null;
                    }
                }
                default -> {
                    int count = txTagCounts.merge(tag, 1, Integer::sum);
                    seg.setOccurrenceIndex(count);
                    if (currentTx != null) {
                        seg.setTransactionParent(currentTx);
                        seg.setGroupParent(currentGroup);
                        seg.setEnvelopeParent(currentEnv);
                        currentTxBody.add(seg);
                    } else {
                        if (currentEnv == null) {
                            currentEnv = new TransmissionEnvelope("", "", "", "", "", true, null);
                            transmission.addEnvelope(currentEnv);
                        }
                        if (currentGroup == null) {
                            currentGroup = new MessageGroup("", currentRelease, "", true, null, currentEnv);
                            currentEnv.addGroup(currentGroup);
                        }
                        TransactionRecord synthetic = new TransactionRecord("", "", currentRelease, null, null, currentGroup);
                        synthetic.addSegment(seg);
                        seg.setTransactionParent(synthetic);
                        currentGroup.addTransaction(synthetic);
                        currentTx = synthetic;
                    }
                }
            }
        }

        ReleaseCatalog finalCatalog = schemaRegistry.getCatalog(InterchangeDialect.X12, currentRelease);
        flushTransaction(currentTx, currentTxBody, finalCatalog);
        for (CommentToken c : pendingComments) {
            transmission.addTrailingComment(c);
        }
        transmission.rebuildSegmentIndex();
        return transmission;
    }

    private void flushTransaction(TransactionRecord tx, List<RecordSegment> body, ReleaseCatalog catalog) {
        if (tx == null || body.isEmpty()) {
            return;
        }
        List<LoopRule> rules = catalog != null ? catalog.getLoops(tx.getMessageCode()) : List.of();
        List<RecordSegment> nested = nestLoops(body, rules);
        assignScopedOccurrences(nested);
        for (RecordSegment seg : nested) {
            tx.addSegment(seg);
        }
    }

    private TransactionRecord ensureOrphanHost(
            ParsedTransmission transmission,
            TransmissionEnvelope currentEnv,
            MessageGroup currentGroup
    ) {
        TransmissionEnvelope env = currentEnv != null ? currentEnv : new TransmissionEnvelope("", "", "", "", "", true, null);
        if (currentEnv == null) transmission.addEnvelope(env);
        MessageGroup grp = currentGroup != null ? currentGroup : new MessageGroup("", "", "", true, null, env);
        if (currentGroup == null) env.addGroup(grp);
        TransactionRecord tx = new TransactionRecord("", "", "", null, null, grp);
        grp.addTransaction(tx);
        return tx;
    }

    private String extractTag(String raw, DelimiterSet delimiters) {
        char fieldSep = delimiters.getFieldSeparator().charAt(0);
        String term = delimiters.getSegmentTerminator();
        String trimmed = raw.endsWith(term) ? raw.substring(0, raw.length() - term.length()) : raw;
        int sepIdx = trimmed.indexOf(fieldSep);
        return (sepIdx >= 0 ? trimmed.substring(0, sepIdx) : trimmed).trim();
    }

    public static DelimiterSet detectDelimiters(String source) {
        String sample = DialectDetector.skipLeadingCommentsAndWhitespace(source);
        if (sample.startsWith("ISA") && sample.length() >= 106) {
            char fieldSep = sample.charAt(3);
            // Walk 16 field separators to locate ISA16 and segment terminator accurately
            int count = 0;
            int idx = 3;
            while (idx < sample.length() && count < 16) {
                if (sample.charAt(idx) == fieldSep) {
                    count++;
                }
                if (count < 16) idx++;
            }
            if (count == 16 && idx + 2 < sample.length()) {
                String compSep = String.valueOf(sample.charAt(idx + 1));
                String segTerm = String.valueOf(sample.charAt(idx + 2));
                // Check ISA11 for repetition separator on 00402+
                String[] frags = sample.substring(0, idx + 1).split("\\Q" + fieldSep + "\\E", -1);
                String repSep = (frags.length > 12 && frags[11].length() == 1 && !frags[11].equals("U")) ? frags[11] : "^";
                return new DelimiterSet(segTerm, String.valueOf(fieldSep), compSep, repSep, null);
            }
        }
        return DelimiterSet.x12Defaults();
    }
}
