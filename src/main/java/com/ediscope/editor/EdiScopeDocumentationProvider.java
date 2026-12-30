package com.ediscope.editor;

import com.ediscope.model.*;
import com.ediscope.schema.FieldBlueprint;
import com.ediscope.schema.SegmentBlueprint;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.lang.documentation.AbstractDocumentationProvider;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Provides rich hover documentation for EDI segments, fields, components, and qualifier codes.
 */
public class EdiScopeDocumentationProvider extends AbstractDocumentationProvider {
    @Override
    public @Nullable PsiElement getCustomDocumentationElement(
            @NotNull Editor editor,
            @NotNull PsiFile file,
            @Nullable PsiElement contextElement,
            int targetOffset
    ) {
        if (!EdiScopeSettings.getInstance().isEnableHoverDocs()) {
            return null;
        }
        return contextElement;
    }

    @Override
    public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
        if (!EdiScopeSettings.getInstance().isEnableHoverDocs() || element == null) {
            return null;
        }
        PsiFile file = element.getContainingFile();
        if (file == null) return null;
        int offset = element.getTextOffset();
        ParsedTransmission parsed = DocumentCacheService.getParsed(file);
        if (parsed.getDialect() == InterchangeDialect.UNKNOWN) {
            return null;
        }
        ParsedTransmission.LookupResult hit = parsed.findAtOffset(offset);
        if (hit == null) return null;

        FieldUnit targetField = hit.component() != null ? hit.component() : hit.field();
        if (targetField != null) {
            return renderFieldDoc(parsed.getDialect(), hit.segment(), targetField);
        }
        return renderSegmentDoc(parsed.getDialect(), hit.segment());
    }

    @Override
    public @Nullable String getQuickNavigateInfo(PsiElement element, PsiElement originalElement) {
        return generateDoc(element, originalElement);
    }

    private String renderSegmentDoc(InterchangeDialect dialect, RecordSegment segment) {
        StringBuilder html = new StringBuilder();
        SegmentBlueprint bp = segment.getBlueprint();
        html.append("<div class='definition'><pre><b>")
                .append(esc(segment.getTag()))
                .append("</b>  (").append(dialect.getDisplayName()).append(" Segment)</pre></div>");
        html.append("<div class='content'>");
        if (bp != null) {
            if (!bp.getDescription().isEmpty()) {
                html.append("<p><b>").append(esc(bp.getDescription())).append("</b></p>");
            }
            if (!bp.getPurpose().isEmpty()) {
                html.append("<p>").append(esc(bp.getPurpose())).append("</p>");
            }
            if (bp.getMaxOccurrences() < Integer.MAX_VALUE) {
                html.append("<p><i>Max occurrences:</i> ").append(bp.getMaxOccurrences()).append("</p>");
            }
        } else {
            html.append("<p><i>No built-in definition found for segment ").append(esc(segment.getTag())).append(".</i></p>");
        }
        html.append("<pre style='margin-top:6px'>").append(esc(segment.getRawText())).append("</pre>");
        html.append("</div>");
        return html.toString();
    }

    private String renderFieldDoc(InterchangeDialect dialect, RecordSegment segment, FieldUnit field) {
        StringBuilder html = new StringBuilder();
        FieldBlueprint bp = field.getBlueprint();
        html.append("<div class='definition'><pre><b>")
                .append(esc(field.getQualifiedId()))
                .append("</b>  (").append(dialect.getDisplayName()).append(" Element)</pre></div>");
        html.append("<div class='content'>");
        if (bp != null) {
            html.append("<p><b>").append(esc(bp.getDescription())).append("</b></p>");
            html.append("<table class='sections'>");
            row(html, "Type", bp.getDataType().isEmpty() ? "—" : bp.getDataType());
            if (bp.getFixedLength() != null) {
                row(html, "Length", bp.getFixedLength() + " chars (fixed)");
            } else if (bp.getMinLength() > 0 || bp.getMaxLength() > 0) {
                row(html, "Length", bp.getMinLength() + " .. " + bp.getMaxLength());
            }
            row(html, "Required", bp.isRequired() ? "Mandatory" : "Optional");
            if (bp.getQualifierRef() != null) {
                row(html, "Qualifier Ref", bp.getQualifierRef());
            }
            html.append("</table>");
        }
        String val = field.getUnescapedValue().trim();
        html.append("<p><b>Value:</b> <code>").append(esc(val.isEmpty() ? "(empty)" : val)).append("</code></p>");
        if (field.getResolvedQualifierDescription() != null && !field.getResolvedQualifierDescription().isEmpty()) {
            html.append("<p><b>Meaning:</b> ").append(esc(field.getResolvedQualifierDescription())).append("</p>");
        }
        if (segment.getBlueprint() != null && !segment.getBlueprint().getDescription().isEmpty()) {
            html.append("<p style='opacity:0.75'>Segment: ").append(esc(segment.getTag()))
                    .append(" — ").append(esc(segment.getBlueprint().getDescription())).append("</p>");
        }
        html.append("</div>");
        return html.toString();
    }

    private void row(StringBuilder html, String label, String value) {
        html.append("<tr><td class='section'>").append(esc(label)).append(":</td><td>").append(esc(value)).append("</td></tr>");
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
