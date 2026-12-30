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
 * Parser for UN/EDIFACT interchange documents (including optional UNA advice header and {@code ?} escaping).
 */
public class EdifactDialectParser extends AbstractDialectParser {
    public EdifactDialectParser(SchemaRegistry schemaRegistry) {
        super(schemaRegistry);
    }

    @Override
    public InterchangeDialect getDialect() {
        return InterchangeDialect.EDIFACT;
    }

    @Override
    public ParsedTransmission parse(String sourceText) {
        String source = sourceText != null ? sourceText : "";
        DelimiterSet delimiters = detectDelimiters(source);
        char term = delimiters.getSegmentTerminator().charAt(0);
        Character releaseChar = (delimiters.getReleaseCharacter() != null && !delimiters.getReleaseCharacter().isEmpty())
                ? delimiters.getReleaseCharacter().charAt(0) : null;

        List<StreamToken> tokens = TokenStreamScanner.scanDelimited(source, term, releaseChar);
        RecordSegment adviceSegment = null;
        int startIndex = 0;

        // Parse leading comments and optional UNA header before creating ParsedTransmission
        List<CommentToken> pendingComments = new ArrayList<>();
        if (!tokens.isEmpty()) {
            while (startIndex < tokens.size() && tokens.get(startIndex) instanceof CommentStreamToken ct) {
                pendingComments.add(ct.comment());
                startIndex++;
            }
            if (startIndex < tokens.size() && tokens.get(startIndex) instanceof SegmentStreamToken st
                    && st.rawText().startsWith("UNA") && st.rawText().length() == 9) {
                adviceSegment = buildUnaSegment(st, pendingComments);
                pendingComments.clear();
                startIndex++;
            }
        }

        ParsedTransmission transmission = new ParsedTransmission(InterchangeDialect.EDIFACT, delimiters, adviceSegment);
        transmission.setSourceText(source);

        TransmissionEnvelope currentEnv = null;
        MessageGroup currentGroup = null;
        TransactionRecord currentTx = null;
        List<RecordSegment> currentTxBody = new ArrayList<>();
        Map<String, Integer> txTagCounts = new HashMap<>();
        String currentRelease = SchemaRegistry.defaultReleaseFor(InterchangeDialect.EDIFACT);

        for (int i = startIndex; i < tokens.size(); i++) {
            StreamToken token = tokens.get(i);
            if (token instanceof CommentStreamToken ct) {
                pendingComments.add(ct.comment());
                continue;
            }
            SegmentStreamToken st = (SegmentStreamToken) token;
            String tag = extractTag(st.rawText(), delimiters);
            boolean isService = isServiceSegment(tag);
            String effectiveScope = isService ? SchemaRegistry.EDIFACT_SERVICE_SCOPE : currentRelease;
            ReleaseCatalog catalog = schemaRegistry.getCatalog(InterchangeDialect.EDIFACT, currentRelease);

            RecordSegment seg = new RecordSegment(
                    tag,
                    st.startOffset(),
                    st.endOffset(),
                    st.rawText(),
                    st.endingDelimiter(),
                    false,
                    0
            );
            seg.setReleaseId(effectiveScope);
            if (catalog != null) {
                seg.setBlueprint(catalog.getSegment(tag));
            }
            for (CommentToken c : pendingComments) seg.addLeadingComment(c);
            pendingComments.clear();

            parseDelimitedFields(seg, st.rawText(), delimiters, catalog, effectiveScope);

            switch (tag) {
                case "UNB" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    currentGroup = null;
                    String controlRef = seg.getFieldValue(5);
                    String sender = firstComponentOrValue(seg.getField(2));
                    String receiver = firstComponentOrValue(seg.getField(3));
                    String date = firstComponentOrValue(seg.getField(4));
                    currentEnv = new TransmissionEnvelope(controlRef, sender, receiver, date, "", false, seg);
                    seg.setEnvelopeParent(currentEnv);
                    transmission.addEnvelope(currentEnv);
                }
                case "UNG" -> {
                    flushTransaction(currentTx, currentTxBody, catalog);
                    currentTx = null;
                    currentTxBody.clear();
                    if (currentEnv == null) {
                        currentEnv = new TransmissionEnvelope("", "", "", "", "", true, null);
                        transmission.addEnvelope(currentEnv);
                    }
                    currentGroup = new MessageGroup(seg.getFieldValue(5), currentRelease, seg.getFieldValue(1), false, seg, currentEnv);
                    seg.setGroupParent(currentGroup);
                    seg.setEnvelopeParent(currentEnv);
                    currentEnv.addGroup(currentGroup);
                }
                case "UNH" -> {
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
                    String txRef = seg.getFieldValue(1);
                    String msgCode = "";
                    FieldUnit msgIdent = seg.getField(2);
                    if (msgIdent != null && msgIdent.isComposite()) {
                        if (msgIdent.getComponents().size() >= 1) {
                            msgCode = msgIdent.getComponents().get(0).getUnescapedValue().trim();
                        }
                        if (msgIdent.getComponents().size() >= 3) {
                            String v = msgIdent.getComponents().get(1).getUnescapedValue().trim();
                            String r = msgIdent.getComponents().get(2).getUnescapedValue().trim();
                            if (!v.isEmpty() && !r.isEmpty()) {
                                currentRelease = v + r;
                            }
                        }
                    } else if (msgIdent != null) {
                        msgCode = msgIdent.getUnescapedValue().trim();
                    }
                    MessageDescriptor msgDesc = schemaRegistry.getMessageDescriptor(InterchangeDialect.EDIFACT, currentRelease, msgCode);
                    currentTx = new TransactionRecord(txRef, msgCode, currentRelease, msgDesc, seg, currentGroup);
                    seg.setTransactionParent(currentTx);
                    seg.setGroupParent(currentGroup);
                    seg.setEnvelopeParent(currentEnv);
                    currentGroup.addTransaction(currentTx);
                }
                case "UNT" -> {
                    if (currentTx != null) {
                        flushTransaction(currentTx, currentTxBody, catalog);
                        currentTxBody.clear();
                        currentTx.setEndSegment(seg);
                        seg.setTransactionParent(currentTx);
                        seg.setGroupParent(currentGroup);
                        seg.setEnvelopeParent(currentEnv);
                        currentTx = null;
                    }
                }
                case "UNE" -> {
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
                case "UNZ" -> {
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
                        currentGroup.addTransaction(synthetic);
                        currentTx = synthetic;
                    }
                }
            }
        }

        ReleaseCatalog finalCatalog = schemaRegistry.getCatalog(InterchangeDialect.EDIFACT, currentRelease);
        flushTransaction(currentTx, currentTxBody, finalCatalog);
        for (CommentToken c : pendingComments) {
            transmission.addTrailingComment(c);
        }
        transmission.rebuildSegmentIndex();
        return transmission;
    }

    private RecordSegment buildUnaSegment(SegmentStreamToken st, List<CommentToken> comments) {
        RecordSegment una = new RecordSegment("UNA", st.startOffset(), st.endOffset(), st.rawText(), st.endingDelimiter(), false, 0);
        ReleaseCatalog catalog = schemaRegistry.getCatalog(InterchangeDialect.EDIFACT, SchemaRegistry.EDIFACT_SERVICE_SCOPE);
        if (catalog != null) {
            una.setBlueprint(catalog.getSegment("UNA"));
        }
        una.setReleaseId(SchemaRegistry.EDIFACT_SERVICE_SCOPE);
        for (CommentToken c : comments) una.addLeadingComment(c);
        String raw = st.rawText();
        for (int i = 0; i < 6 && 3 + i < raw.length(); i++) {
            String ch = String.valueOf(raw.charAt(3 + i));
            FieldUnit field = new FieldUnit(una, FieldKind.SIMPLE, st.startOffset() + 3 + i, st.startOffset() + 4 + i, String.format("%02d", i + 1), ch, ch, "");
            if (una.getBlueprint() != null) {
                field.setBlueprint(una.getBlueprint().getField(i + 1));
            }
            una.addField(field);
        }
        return una;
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

    private boolean isServiceSegment(String tag) {
        return "UNA".equals(tag) || "UNB".equals(tag) || "UNG".equals(tag) || "UNE".equals(tag) || "UNZ".equals(tag);
    }

    private String firstComponentOrValue(FieldUnit field) {
        if (field == null) return "";
        if (field.isComposite()) {
            return field.getComponents().get(0).getUnescapedValue().trim();
        }
        return field.getUnescapedValue().trim();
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
        if (sample.startsWith("UNA") && sample.length() >= 9) {
            return new DelimiterSet(
                    String.valueOf(sample.charAt(8)),
                    String.valueOf(sample.charAt(4)),
                    String.valueOf(sample.charAt(3)),
                    "*",
                    String.valueOf(sample.charAt(6))
            );
        }
        return DelimiterSet.edifactDefaults();
    }
}
