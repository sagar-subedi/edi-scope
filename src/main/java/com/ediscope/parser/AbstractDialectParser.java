package com.ediscope.parser;

import com.ediscope.model.*;
import com.ediscope.parser.TokenStreamScanner.CommentStreamToken;
import com.ediscope.parser.TokenStreamScanner.SegmentStreamToken;
import com.ediscope.parser.TokenStreamScanner.Slice;
import com.ediscope.parser.TokenStreamScanner.StreamToken;
import com.ediscope.schema.FieldBlueprint;
import com.ediscope.schema.LoopRule;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.schema.QualifierTable;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.schema.SegmentBlueprint;

import java.util.*;

/**
 * Shared parsing utilities for schema binding, qualifier resolution, and loop hierarchy nesting.
 */
public abstract class AbstractDialectParser {
    protected final SchemaRegistry schemaRegistry;

    protected AbstractDialectParser(SchemaRegistry schemaRegistry) {
        this.schemaRegistry = schemaRegistry != null ? schemaRegistry : SchemaRegistry.getInstance();
    }

    public abstract InterchangeDialect getDialect();

    public abstract ParsedTransmission parse(String sourceText);

    protected void parseDelimitedFields(
            RecordSegment segment,
            String segmentText,
            DelimiterSet delimiters,
            ReleaseCatalog catalog,
            String releaseId
    ) {
        String fieldSepStr = delimiters.getFieldSeparator();
        String compSepStr = delimiters.getComponentSeparator();
        String releaseStr = delimiters.getReleaseCharacter();
        if (fieldSepStr == null || fieldSepStr.isEmpty()) {
            return;
        }
        char fieldSep = fieldSepStr.charAt(0);
        Character compSep = (compSepStr != null && !compSepStr.isEmpty()) ? compSepStr.charAt(0) : null;
        Character relChar = (releaseStr != null && !releaseStr.isEmpty()) ? releaseStr.charAt(0) : null;

        String body = segmentText;
        String term = segment.getEndingDelimiter();
        if (!term.isEmpty() && body.endsWith(term)) {
            body = body.substring(0, body.length() - term.length());
        }

        List<Slice> parts = TokenStreamScanner.splitEscaped(body, fieldSep, relChar);
        SegmentBlueprint segBp = segment.getBlueprint();
        // parts[0] is the segment tag itself
        for (int idx = 1; idx < parts.size(); idx++) {
            Slice slice = parts.get(idx);
            String designator = String.format("%02d", idx);
            FieldBlueprint fieldBp = segBp != null ? segBp.getField(idx) : null;
            int absStart = segment.getStartOffset() + slice.relStart();
            int absEnd = segment.getStartOffset() + slice.relEnd();

            boolean shouldSplitComposite = compSep != null
                    && !(getDialect() == InterchangeDialect.X12 && "ISA".equals(segment.getTag()) && idx == 16)
                    && (hasUnescapedChar(slice.raw(), compSep, relChar) || (fieldBp != null && fieldBp.isComposite()));

            if (shouldSplitComposite) {
                FieldUnit composite = new FieldUnit(
                        segment,
                        FieldKind.COMPOSITE,
                        absStart,
                        absEnd,
                        designator,
                        slice.raw(),
                        slice.unescaped(),
                        String.valueOf(fieldSep)
                );
                composite.setBlueprint(fieldBp);

                List<Slice> compParts = TokenStreamScanner.splitEscaped(slice.raw(), compSep, relChar);
                for (int cIdx = 0; cIdx < compParts.size(); cIdx++) {
                    Slice compSlice = compParts.get(cIdx);
                    String compDesignator = designator + "-" + (cIdx + 1);
                    FieldUnit comp = new FieldUnit(
                            segment,
                            FieldKind.COMPONENT,
                            absStart + compSlice.relStart(),
                            absStart + compSlice.relEnd(),
                            compDesignator,
                            compSlice.raw(),
                            compSlice.unescaped(),
                            cIdx == 0 ? "" : String.valueOf(compSep)
                    );
                    if (fieldBp != null && cIdx < fieldBp.getComponents().size()) {
                        comp.setBlueprint(fieldBp.getComponents().get(cIdx));
                    }
                    bindQualifier(comp, catalog, releaseId);
                    composite.addComponent(comp);
                }
                segment.addField(composite);
            } else {
                FieldUnit unit = new FieldUnit(
                        segment,
                        FieldKind.SIMPLE,
                        absStart,
                        absEnd,
                        designator,
                        slice.raw(),
                        slice.unescaped(),
                        String.valueOf(fieldSep)
                );
                unit.setBlueprint(fieldBp);
                bindQualifier(unit, catalog, releaseId);
                segment.addField(unit);
            }
        }
    }

    protected void bindQualifier(FieldUnit field, ReleaseCatalog catalog, String releaseId) {
        FieldBlueprint bp = field.getBlueprint();
        if (bp == null) return;
        String qualId = bp.getQualifierRef() != null ? bp.getQualifierRef() : field.getQualifiedId();
        QualifierTable custom = schemaRegistry.resolveCustomQualifier(getDialect(), releaseId, qualId);
        field.resolveQualifier(catalog, custom);
    }

    protected boolean hasUnescapedChar(String text, char target, Character releaseChar) {
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (releaseChar != null && c == releaseChar) {
                escaped = true;
                continue;
            }
            if (c == target) {
                return true;
            }
        }
        return false;
    }

    /**
     * Groups a flat list of transaction body segments into nested {@link RecordSegment#loopContainer}
     * nodes using the dialect's {@link LoopRule} definitions.
     */
    protected List<RecordSegment> nestLoops(List<RecordSegment> flatSegments, List<LoopRule> rules) {
        if (rules == null || rules.isEmpty()) {
            return flatSegments;
        }
        List<RecordSegment> root = new ArrayList<>();
        Deque<LoopFrame> stack = new ArrayDeque<>();

        for (RecordSegment seg : flatSegments) {
            String tag = seg.getTag();
            // First check if this segment triggers a child loop of the current top frame
            if (!stack.isEmpty()) {
                LoopRule childTrigger = findTrigger(stack.peek().rule.getChildLoops(), tag);
                if (childTrigger != null) {
                    int containerLevel = stack.peek().container.getNestingLevel() + 1;
                    RecordSegment container = RecordSegment.loopContainer(childTrigger.getName(), containerLevel);
                    stack.peek().container.addChild(container);
                    stack.push(new LoopFrame(childTrigger, container));
                    RecordSegment positioned = copyWithLevel(seg, containerLevel);
                    container.addChild(positioned);
                    continue;
                }
            }

            // Pop frames until we find an active loop that accepts this segment as a member (not a new trigger of same loop)
            while (!stack.isEmpty()) {
                LoopFrame top = stack.peek();
                if (top.rule.getTriggerTag().equals(tag)) {
                    // Start a new sibling iteration of this loop
                    stack.pop();
                    break;
                }
                if (top.rule.getMemberTags().contains(tag)) {
                    break;
                }
                // Check if tag belongs to an outer sibling/top-level loop trigger
                stack.pop();
            }

            LoopRule topTrigger = findTrigger(rules, tag);
            if (topTrigger != null && (stack.isEmpty() || !stack.peek().rule.getMemberTags().contains(tag))) {
                int containerLevel = stack.isEmpty() ? 0 : stack.peek().container.getNestingLevel() + 1;
                RecordSegment container = RecordSegment.loopContainer(topTrigger.getName(), containerLevel);
                if (stack.isEmpty()) {
                    root.add(container);
                } else {
                    stack.peek().container.addChild(container);
                }
                stack.push(new LoopFrame(topTrigger, container));
                RecordSegment positioned = copyWithLevel(seg, containerLevel);
                container.addChild(positioned);
                continue;
            }

            if (stack.isEmpty()) {
                root.add(seg);
            } else {
                int memberLevel = stack.peek().container.getNestingLevel() + 1;
                RecordSegment positioned = copyWithLevel(seg, memberLevel);
                stack.peek().container.addChild(positioned);
            }
        }

        return root;
    }

    /**
     * Recomputes {@code occurrenceIndex} scoped per container (transaction body or individual loop iteration)
     * so segments like {@code N4} (max 1 per {@code N1} loop) are never falsely flagged across sibling loops.
     */
    protected void assignScopedOccurrences(List<RecordSegment> nodes) {
        Map<String, Integer> counts = new HashMap<>();
        for (RecordSegment seg : nodes) {
            if (seg.isLoop()) {
                assignScopedOccurrences(seg.getChildren());
            } else {
                seg.setOccurrenceIndex(counts.merge(seg.getTag(), 1, Integer::sum));
            }
        }
    }

    private LoopRule findTrigger(List<LoopRule> rules, String tag) {
        for (LoopRule rule : rules) {
            if (rule.getTriggerTag().equals(tag)) {
                return rule;
            }
        }
        return null;
    }

    private RecordSegment copyWithLevel(RecordSegment seg, int newLevel) {
        RecordSegment copy = new RecordSegment(
                seg.getTag(),
                seg.getStartOffset(),
                seg.getEndOffset(),
                seg.getRawText(),
                seg.getEndingDelimiter(),
                seg.isLoop(),
                newLevel
        );
        copy.setBlueprint(seg.getBlueprint());
        copy.setOccurrenceIndex(seg.getOccurrenceIndex());
        copy.setReleaseId(seg.getReleaseId());
        copy.setTransactionParent(seg.getTransactionParent());
        copy.setGroupParent(seg.getGroupParent());
        copy.setEnvelopeParent(seg.getEnvelopeParent());
        for (CommentToken c : seg.getLeadingComments()) copy.addLeadingComment(c);
        for (FieldUnit f : seg.getFields()) copy.addField(f);
        return copy;
    }

    private record LoopFrame(LoopRule rule, RecordSegment container) {
    }

    protected void collectStream(
            List<StreamToken> tokens,
            List<CommentToken> pendingComments,
            SegmentStreamToken segToken
    ) {
        // helper placeholder kept for subclasses
    }
}
