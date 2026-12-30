package com.ediscope.editor;

import com.ediscope.model.*;
import com.ediscope.services.DocumentCacheService;
import com.intellij.lang.ASTNode;
import com.intellij.lang.folding.FoldingBuilderEx;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides code folding for envelopes (ISA..IEA, UNB..UNZ), functional groups (GS..GE, UNG..UNE),
 * transaction sets (ST..SE, UNH..UNT), and nested schema loops.
 */
public class EdiScopeFoldingBuilder extends FoldingBuilderEx {
    @Override
    public FoldingDescriptor @NotNull [] buildFoldRegions(@NotNull PsiElement root, @NotNull Document document, boolean quick) {
        if (!(root instanceof PsiFile file)) {
            return FoldingDescriptor.EMPTY_ARRAY;
        }
        ParsedTransmission parsed = DocumentCacheService.getParsed(document, file.getName());
        if (parsed.getDialect() == InterchangeDialect.UNKNOWN) {
            return FoldingDescriptor.EMPTY_ARRAY;
        }

        List<FoldingDescriptor> descriptors = new ArrayList<>();
        ASTNode rootNode = root.getNode();
        int docLen = document.getTextLength();

        for (TransmissionEnvelope env : parsed.getEnvelopes()) {
            if (!env.isSynthetic()) {
                addRange(descriptors, rootNode, document, docLen, env.getFirstSegment(), env.getLastSegment(),
                        "Interchange " + (env.getId().isEmpty() ? "" : "#" + env.getId()).trim());
            }
            for (MessageGroup grp : env.getGroups()) {
                if (!grp.isSynthetic()) {
                    addRange(descriptors, rootNode, document, docLen, grp.getFirstSegment(), grp.getLastSegment(),
                            "Group " + (grp.getFunctionalCode().isEmpty() ? "" : grp.getFunctionalCode() + " ")
                                    + (grp.getId().isEmpty() ? "" : "#" + grp.getId()));
                }
                for (TransactionRecord tx : grp.getTransactions()) {
                    addRange(descriptors, rootNode, document, docLen, tx.getFirstSegment(), tx.getLastSegment(),
                            tx.getDisplayLabel());
                    for (RecordSegment seg : tx.getSegments()) {
                        addLoopRanges(descriptors, rootNode, document, docLen, seg);
                    }
                }
            }
        }
        return descriptors.toArray(FoldingDescriptor.EMPTY_ARRAY);
    }

    private void addLoopRanges(
            List<FoldingDescriptor> descriptors,
            ASTNode node,
            Document doc,
            int docLen,
            RecordSegment seg
    ) {
        if (!seg.isLoop() || seg.getChildren().isEmpty()) {
            return;
        }
        int start = Math.max(0, Math.min(docLen, seg.getStartOffset()));
        int end = Math.max(start, Math.min(docLen, seg.getEndOffset()));
        if (end > start && doc.getLineNumber(start) < doc.getLineNumber(end)) {
            descriptors.add(new FoldingDescriptor(
                    node,
                    new TextRange(start, end),
                    null,
                    seg.getTag() + " (" + seg.countLeafSegments() + " segments)"
            ));
        }
        for (RecordSegment child : seg.getChildren()) {
            addLoopRanges(descriptors, node, doc, docLen, child);
        }
    }

    private void addRange(
            List<FoldingDescriptor> descriptors,
            ASTNode node,
            Document doc,
            int docLen,
            RecordSegment first,
            RecordSegment last,
            String placeholder
    ) {
        if (first == null || last == null) return;
        int start = Math.max(0, Math.min(docLen, first.getStartOffset()));
        int end = Math.max(start, Math.min(docLen, last.getEndOffset()));
        if (end <= start) return;
        if (doc.getLineNumber(start) >= doc.getLineNumber(end)) return;
        descriptors.add(new FoldingDescriptor(node, new TextRange(start, end), null, placeholder.trim()));
    }

    @Override
    public @Nullable String getPlaceholderText(@NotNull ASTNode node) {
        return "...";
    }

    @Override
    public boolean isCollapsedByDefault(@NotNull ASTNode node) {
        return false;
    }
}
