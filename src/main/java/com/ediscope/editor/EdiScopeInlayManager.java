package com.ediscope.editor;

import com.ediscope.lang.EdiScopeFileType;
import com.ediscope.model.*;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.*;
import com.intellij.openapi.editor.colors.EditorFontType;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.editor.event.DocumentEvent;
import com.intellij.openapi.editor.event.DocumentListener;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.intellij.openapi.editor.markup.HighlighterLayer;
import com.intellij.openapi.editor.markup.HighlighterTargetArea;
import com.intellij.openapi.editor.markup.RangeHighlighter;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.JBColor;
import com.intellij.util.Alarm;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages live editor visuals for EDI files:
 * <ul>
 *     <li>Inline inlay hints for segment names &amp; qualifier descriptions</li>
 *     <li>Trailing end-of-line human-readable segment/element summaries</li>
 *     <li>Loop header annotations (above loop start lines)</li>
 *     <li>Visual loop indentation (leading spacer inlays)</li>
 *     <li>VDA fixed-width field index markers</li>
 *     <li>Active segment/field range highlight under the caret</li>
 * </ul>
 */
public class EdiScopeInlayManager implements EditorFactoryListener {
    private static final Key<EditorState> STATE_KEY = Key.create("EDI_SCOPE_EDITOR_STATE");
    private static final int MAX_INLAY_SEGMENTS = 1500;
    private static final Color HINT_COLOR = new JBColor(new Color(0x6B7280), new Color(0x8B949E));
    private static final Color LOOP_COLOR = new JBColor(new Color(0x2563EB), new Color(0x60A5FA));
    private static final Color HIGHLIGHT_BG = new JBColor(new Color(0xDBEAFE), new Color(0x1E3A5F));

    private static class EditorState implements Disposable {
        final Editor editor;
        final Alarm refreshAlarm;
        final List<Inlay<?>> inlays = new ArrayList<>();
        RangeHighlighter activeHighlight;

        EditorState(Editor editor) {
            this.editor = editor;
            this.refreshAlarm = new Alarm(Alarm.ThreadToUse.SWING_THREAD, this);
        }

        void clearInlays() {
            for (Inlay<?> inlay : inlays) {
                if (inlay.isValid()) {
                    Disposer.dispose(inlay);
                }
            }
            inlays.clear();
        }

        void clearHighlight() {
            if (activeHighlight != null) {
                editor.getMarkupModel().removeHighlighter(activeHighlight);
                activeHighlight = null;
            }
        }

        @Override
        public void dispose() {
            clearInlays();
            clearHighlight();
        }
    }

    @Override
    public void editorCreated(@NotNull EditorFactoryEvent event) {
        Editor editor = event.getEditor();
        Document doc = editor.getDocument();
        VirtualFile vf = FileDocumentManager.getInstance().getFile(doc);
        if (!isEdiFile(vf)) {
            return;
        }
        EditorState state = new EditorState(editor);
        editor.putUserData(STATE_KEY, state);

        doc.addDocumentListener(new DocumentListener() {
            @Override
            public void documentChanged(@NotNull DocumentEvent event) {
                scheduleRefresh(state);
            }
        }, state);

        editor.getCaretModel().addCaretListener(new CaretListener() {
            @Override
            public void caretPositionChanged(@NotNull CaretEvent event) {
                updateActiveHighlight(state);
            }
        }, state);

        scheduleRefresh(state);
    }

    @Override
    public void editorReleased(@NotNull EditorFactoryEvent event) {
        EditorState state = event.getEditor().getUserData(STATE_KEY);
        if (state != null) {
            event.getEditor().putUserData(STATE_KEY, null);
            Disposer.dispose(state);
        }
    }

    public static void refreshAllOpenEditors() {
        ApplicationManager.getApplication().invokeLater(() -> {
            for (Editor editor : EditorFactory.getInstance().getAllEditors()) {
                EditorState state = editor.getUserData(STATE_KEY);
                if (state != null && !editor.isDisposed()) {
                    applyVisuals(state);
                }
            }
        });
    }

    private static boolean isEdiFile(VirtualFile vf) {
        return vf != null && vf.getFileType() == EdiScopeFileType.INSTANCE;
    }

    private static void scheduleRefresh(EditorState state) {
        if (state.editor.isDisposed()) return;
        state.refreshAlarm.cancelAllRequests();
        state.refreshAlarm.addRequest(() -> {
            if (!state.editor.isDisposed()) {
                applyVisuals(state);
            }
        }, 120);
    }

    private static void applyVisuals(EditorState state) {
        Editor editor = state.editor;
        Document doc = editor.getDocument();
        state.clearInlays();

        EdiScopeSettings settings = EdiScopeSettings.getInstance();
        ParsedTransmission parsed = DocumentCacheService.getParsed(doc);
        if (parsed.getDialect() == InterchangeDialect.UNKNOWN) {
            return;
        }
        // Guard EDT responsiveness on very large multi-megabyte EDI payloads
        if (parsed.getLeafSegments().size() > MAX_INLAY_SEGMENTS) {
            updateActiveHighlight(state);
            return;
        }

        int docLen = doc.getTextLength();
        InlayModel inlayModel = editor.getInlayModel();

        // 1. Loop header annotations (above loop start segments)
        if (settings.isEnableLoopAnnotations() && parsed.getDialect() != InterchangeDialect.VDA) {
            for (TransmissionEnvelope env : parsed.getEnvelopes()) {
                for (MessageGroup grp : env.getGroups()) {
                    for (TransactionRecord tx : grp.getTransactions()) {
                        addLoopAnnotations(tx.getSegments(), inlayModel, doc, docLen, state);
                    }
                }
            }
        }

        // 2. Per-segment visual decorations
        for (RecordSegment seg : parsed.getLeafSegments()) {
            int start = Math.max(0, Math.min(docLen, seg.getStartOffset()));
            if (start >= docLen) continue;
            int line = doc.getLineNumber(start);
            boolean soleOnLine = isSoleSegmentOnLine(doc, seg);

            // Visual loop indentation (spacer before line start)
            if (settings.isIndentSegmentsInLoop()
                    && parsed.getDialect() != InterchangeDialect.VDA
                    && soleOnLine
                    && seg.getNestingLevel() > 0) {
                int lineStart = doc.getLineStartOffset(line);
                // Only add virtual spacer if line doesn't already have leading whitespace matching level
                String lineText = doc.getText(new com.intellij.openapi.util.TextRange(lineStart, start));
                if (lineText.isEmpty()) {
                    String spaces = " ".repeat(seg.getNestingLevel() * settings.getIndentSpaces());
                    Inlay<?> spacer = inlayModel.addInlineElement(lineStart, true, new TextInlayRenderer(spaces, HINT_COLOR, false));
                    if (spacer != null) state.inlays.add(spacer);
                }
            }

            // Inline segment name inlay hint (right after tag)
            if (settings.isInlaySegmentNames() && seg.getBlueprint() != null && !seg.getBlueprint().getDescription().isEmpty()) {
                int tagEnd = Math.min(docLen, seg.getTagEndOffset());
                Inlay<?> segHint = inlayModel.addInlineElement(
                        tagEnd,
                        true,
                        new TextInlayRenderer(" ‹" + seg.getBlueprint().getDescription() + "› ", HINT_COLOR, true)
                );
                if (segHint != null) state.inlays.add(segHint);
            }

            // Inline qualifier code inlay hints & VDA element index annotations
            if (parsed.getDialect() == InterchangeDialect.VDA && settings.isVdaElementIndexAnnotations()) {
                for (FieldUnit field : seg.getFields()) {
                    int fStart = Math.max(0, Math.min(docLen, field.getStartOffset()));
                    Inlay<?> idxHint = inlayModel.addInlineElement(
                            fStart,
                            true,
                            new TextInlayRenderer("[" + field.getDesignator() + "]", LOOP_COLOR, true)
                    );
                    if (idxHint != null) state.inlays.add(idxHint);
                }
            } else if (settings.isInlayQualifierCodes()) {
                addQualifierHints(seg.getFields(), inlayModel, docLen, state);
            }

            // Trailing end-of-line human-readable summary
            if (settings.isEnableTrailingAnnotations() && soleOnLine) {
                String summary = seg.getInlineSummary();
                if (!summary.isEmpty()) {
                    Inlay<?> trailing = inlayModel.addAfterLineEndElement(
                            Math.min(docLen, doc.getLineEndOffset(line)),
                            true,
                            new TextInlayRenderer("    // " + summary, HINT_COLOR, false)
                    );
                    if (trailing != null) state.inlays.add(trailing);
                }
            }
        }

        updateActiveHighlight(state);
    }

    private static void addLoopAnnotations(
            List<RecordSegment> segments,
            InlayModel inlayModel,
            Document doc,
            int docLen,
            EditorState state
    ) {
        for (RecordSegment seg : segments) {
            if (seg.isLoop() && !seg.getChildren().isEmpty()) {
                int start = Math.max(0, Math.min(docLen, seg.getStartOffset()));
                int line = doc.getLineNumber(start);
                int lineStart = doc.getLineStartOffset(line);
                String indent = "  ".repeat(Math.max(0, seg.getNestingLevel()));
                String label = indent + "▾ " + seg.getTag() + " (" + seg.countLeafSegments() + " segments)";
                Inlay<?> block = inlayModel.addBlockElement(lineStart, false, true, 0, new TextInlayRenderer(label, LOOP_COLOR, false));
                if (block != null) state.inlays.add(block);
                addLoopAnnotations(seg.getChildren(), inlayModel, doc, docLen, state);
            }
        }
    }

    private static void addQualifierHints(List<FieldUnit> fields, InlayModel inlayModel, int docLen, EditorState state) {
        for (FieldUnit field : fields) {
            if (field.isComposite()) {
                addQualifierHints(field.getComponents(), inlayModel, docLen, state);
                continue;
            }
            String desc = field.getResolvedQualifierDescription();
            if (desc != null && !desc.isEmpty() && !field.getRawValue().isEmpty()) {
                int fEnd = Math.max(0, Math.min(docLen, field.getEndOffset()));
                Inlay<?> qHint = inlayModel.addInlineElement(
                        fEnd,
                        true,
                        new TextInlayRenderer(" (" + desc + ")", HINT_COLOR, true)
                );
                if (qHint != null) state.inlays.add(qHint);
            }
        }
    }

    private static boolean isSoleSegmentOnLine(Document doc, RecordSegment seg) {
        int docLen = doc.getTextLength();
        int start = Math.max(0, Math.min(docLen, seg.getStartOffset()));
        int end = Math.max(start, Math.min(docLen, seg.getEndOffset()));
        if (doc.getLineNumber(start) != doc.getLineNumber(end) && end > start && doc.getCharsSequence().charAt(end - 1) != '\n') {
            return false;
        }
        int line = doc.getLineNumber(start);
        int lineStart = doc.getLineStartOffset(line);
        int lineEnd = doc.getLineEndOffset(line);
        String prefix = doc.getCharsSequence().subSequence(lineStart, start).toString();
        String suffix = end < lineEnd ? doc.getCharsSequence().subSequence(end, lineEnd).toString() : "";
        return prefix.isBlank() && suffix.isBlank();
    }

    private static void updateActiveHighlight(EditorState state) {
        state.clearHighlight();
        Editor editor = state.editor;
        if (editor.isDisposed()) return;
        Document doc = editor.getDocument();
        ParsedTransmission parsed = DocumentCacheService.getParsed(doc);
        if (parsed.getDialect() == InterchangeDialect.UNKNOWN) return;

        int offset = editor.getCaretModel().getOffset();
        ParsedTransmission.LookupResult hit = parsed.findAtOffset(offset);
        if (hit == null) return;

        int start;
        int end;
        FieldUnit active = hit.component() != null ? hit.component() : hit.field();
        if (active != null) {
            start = active.getStartOffset();
            end = active.getEndOffset();
        } else {
            start = hit.segment().getStartOffset();
            end = hit.segment().getTagEndOffset();
        }
        int docLen = doc.getTextLength();
        start = Math.max(0, Math.min(docLen, start));
        end = Math.max(start, Math.min(docLen, end));
        if (end <= start) return;

        TextAttributes attrs = new TextAttributes();
        attrs.setBackgroundColor(HIGHLIGHT_BG);
        state.activeHighlight = editor.getMarkupModel().addRangeHighlighter(
                start,
                end,
                HighlighterLayer.SELECTION - 1,
                attrs,
                HighlighterTargetArea.EXACT_RANGE
        );
    }

    private static class TextInlayRenderer implements EditorCustomElementRenderer {
        private final String text;
        private final Color color;
        private final boolean badge;

        TextInlayRenderer(String text, Color color, boolean badge) {
            this.text = text;
            this.color = color;
            this.badge = badge;
        }

        @Override
        public int calcWidthInPixels(@NotNull Inlay inlay) {
            Editor editor = inlay.getEditor();
            Font font = getFont(editor);
            FontMetrics fm = editor.getContentComponent().getFontMetrics(font);
            return Math.max(4, fm.stringWidth(text) + (badge ? 4 : 0));
        }

        @Override
        public void paint(@NotNull Inlay inlay, @NotNull Graphics g, @NotNull Rectangle targetRegion, @NotNull TextAttributes textAttributes) {
            Editor editor = inlay.getEditor();
            Font font = getFont(editor);
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics(font);
            if (badge) {
                g.setColor(new JBColor(new Color(0, 0, 0, 14), new Color(255, 255, 255, 18)));
                g.fillRoundRect(targetRegion.x, targetRegion.y + 1, targetRegion.width, Math.max(10, targetRegion.height - 2), 6, 6);
            }
            g.setColor(color);
            int baseline = targetRegion.y + fm.getAscent() + Math.max(0, (targetRegion.height - fm.getHeight()) / 2);
            g.drawString(text, targetRegion.x + (badge ? 2 : 0), baseline);
        }

        private Font getFont(Editor editor) {
            Font base = editor.getColorsScheme().getFont(EditorFontType.PLAIN);
            if (badge) {
                return base.deriveFont(Math.max(10f, base.getSize2D() - 1.5f));
            }
            return base.deriveFont(Font.ITALIC);
        }
    }
}
