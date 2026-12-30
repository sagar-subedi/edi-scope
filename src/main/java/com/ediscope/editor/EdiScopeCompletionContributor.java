package com.ediscope.editor;

import com.ediscope.lang.EdiScopeLanguage;
import com.ediscope.model.*;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.schema.QualifierTable;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.schema.SegmentBlueprint;
import com.ediscope.services.DocumentCacheService;
import com.intellij.codeInsight.completion.*;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiFile;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Autocompletes EDI segment tags and qualifier code values based on the active transaction schema.
 */
public class EdiScopeCompletionContributor extends CompletionContributor {
    public EdiScopeCompletionContributor() {
        extend(
                CompletionType.BASIC,
                PlatformPatterns.psiElement().withLanguage(EdiScopeLanguage.INSTANCE),
                new CompletionProvider<>() {
                    @Override
                    protected void addCompletions(
                            @NotNull CompletionParameters parameters,
                            @NotNull ProcessingContext context,
                            @NotNull CompletionResultSet result
                    ) {
                        PsiFile file = parameters.getOriginalFile();
                        int offset = parameters.getOffset();
                        ParsedTransmission parsed = DocumentCacheService.getParsed(file);
                        if (parsed.getDialect() == InterchangeDialect.UNKNOWN
                                || parsed.getDialect() == InterchangeDialect.VDA) {
                            return;
                        }

                        ParsedTransmission.LookupResult hit = parsed.findAtOffset(offset);
                        if (hit == null) {
                            // Offer segment tags for the document's active release
                            ReleaseCatalog cat = SchemaRegistry.getInstance().getCatalog(parsed.getDialect(), null);
                            addSegmentCompletions(cat, result);
                            return;
                        }

                        FieldUnit targetField = hit.component() != null ? hit.component() : hit.field();
                        if (targetField != null) {
                            addFieldCodeCompletions(targetField, parsed, hit.segment(), result);
                        } else {
                            String rel = hit.segment().getReleaseId();
                            ReleaseCatalog cat = SchemaRegistry.getInstance().getCatalog(parsed.getDialect(), rel);
                            addSegmentCompletions(cat, result);
                        }
                    }
                }
        );
    }

    private void addSegmentCompletions(ReleaseCatalog catalog, CompletionResultSet result) {
        if (catalog == null) return;
        for (SegmentBlueprint bp : catalog.getSegments().values()) {
            result.addElement(
                    LookupElementBuilder.create(bp.getTag())
                            .withTypeText("Segment", true)
                            .withTailText("  " + bp.getDescription(), true)
            );
        }
    }

    private void addFieldCodeCompletions(
            FieldUnit field,
            ParsedTransmission parsed,
            RecordSegment segment,
            CompletionResultSet result
    ) {
        if (field.getBlueprint() != null) {
            for (Map.Entry<String, String> entry : field.getBlueprint().getInlineCodes().entrySet()) {
                result.addElement(
                        LookupElementBuilder.create(entry.getKey())
                                .withTypeText(field.getQualifiedId(), true)
                                .withTailText("  " + entry.getValue(), true)
                );
            }
        }
        QualifierTable table = field.getResolvedQualifierTable();
        if (table == null && field.getBlueprint() != null && field.getBlueprint().getQualifierRef() != null) {
            ReleaseCatalog cat = SchemaRegistry.getInstance().getCatalog(parsed.getDialect(), segment.getReleaseId());
            if (cat != null) {
                table = cat.getQualifier(field.getBlueprint().getQualifierRef());
            }
        }
        if (table != null) {
            for (Map.Entry<String, String> entry : table.getEntries().entrySet()) {
                result.addElement(
                        LookupElementBuilder.create(entry.getKey())
                                .withTypeText(table.getId(), true)
                                .withTailText("  " + entry.getValue(), true)
                );
            }
        }
    }
}
