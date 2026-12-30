package com.ediscope.editor;

import com.ediscope.lang.EdiScopeFile;
import com.ediscope.lang.EdiScopeSyntaxHighlighter;
import com.ediscope.model.*;
import com.ediscope.services.DocumentCacheService;
import com.intellij.lang.annotation.AnnotationBuilder;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.ExternalAnnotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Applies semantic value-type coloring and real-time validation diagnostics (with quick fixes)
 * in a single background pass per document edit.
 */
public class EdiScopeAnnotator extends ExternalAnnotator<ParsedTransmission, ParsedTransmission> {
    @Override
    public @Nullable ParsedTransmission collectInformation(@NotNull PsiFile file) {
        if (!(file instanceof EdiScopeFile)) {
            return null;
        }
        return DocumentCacheService.getParsed(file);
    }

    @Override
    public @Nullable ParsedTransmission doAnnotate(ParsedTransmission parsed) {
        return parsed;
    }

    @Override
    public void apply(@NotNull PsiFile file, ParsedTransmission parsed, @NotNull AnnotationHolder holder) {
        if (parsed == null || parsed.getDialect() == InterchangeDialect.UNKNOWN) {
            return;
        }
        int docLen = file.getTextLength();

        // 1. Semantic coloring based on schema data types
        for (RecordSegment seg : parsed.getLeafSegments()) {
            for (FieldUnit field : seg.getFields()) {
                applyFieldColoring(field, docLen, holder);
            }
        }

        // 2. Diagnostics with quick fixes
        List<ValidationIssue> issues = parsed.getAllIssues();
        for (ValidationIssue issue : issues) {
            int start = Math.max(0, Math.min(docLen, issue.getStartOffset()));
            int end = Math.max(start, Math.min(docLen, issue.getEndOffset()));
            if (end <= start && docLen > 0) {
                end = Math.min(docLen, start + 1);
            }
            if (end <= start) continue;

            HighlightSeverity severity = switch (issue.getSeverity()) {
                case ERROR -> HighlightSeverity.ERROR;
                case WARNING -> HighlightSeverity.WARNING;
                case INFO -> HighlightSeverity.INFORMATION;
            };
            AnnotationBuilder builder = holder.newAnnotation(severity, issue.getMessage())
                    .range(new TextRange(start, end))
                    .tooltip(issue.getCategory().getLabel() + ": " + issue.getMessage());
            if (issue.getCategory() == IssueCategory.UNKNOWN_QUALIFIER && issue.getQualifierContext() != null) {
                builder = builder.withFix(new AddQualifierCodeIntention(issue.getQualifierContext()));
            }
            builder.create();
        }
    }

    private void applyFieldColoring(FieldUnit field, int docLen, AnnotationHolder holder) {
        if (field.isComposite()) {
            for (FieldUnit comp : field.getComponents()) {
                applyFieldColoring(comp, docLen, holder);
            }
            return;
        }
        if (field.getRawValue().isEmpty()) {
            return;
        }
        int start = Math.max(0, Math.min(docLen, field.getStartOffset()));
        int end = Math.max(start, Math.min(docLen, field.getEndOffset()));
        if (end <= start) return;

        switch (field.getSemanticKind()) {
            case "QUALIFIER" -> holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .range(new TextRange(start, end))
                    .textAttributes(EdiScopeSyntaxHighlighter.QUALIFIER)
                    .create();
            case "DATETIME" -> holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .range(new TextRange(start, end))
                    .textAttributes(EdiScopeSyntaxHighlighter.DATETIME)
                    .create();
            case "NUMBER" -> holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .range(new TextRange(start, end))
                    .textAttributes(EdiScopeSyntaxHighlighter.NUMBER)
                    .create();
            default -> {
            }
        }
    }
}
