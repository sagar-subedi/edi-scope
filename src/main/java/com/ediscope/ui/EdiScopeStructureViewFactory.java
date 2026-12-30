package com.ediscope.ui;

import com.ediscope.lang.EdiScopeIcons;
import com.ediscope.model.*;
import com.ediscope.services.DocumentCacheService;
import com.intellij.ide.structureView.*;
import com.intellij.ide.util.treeView.smartTree.TreeElement;
import com.intellij.lang.PsiStructureViewFactory;
import com.intellij.navigation.ItemPresentation;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides IntelliJ's native Structure View (Alt+7) for EDI documents.
 */
public class EdiScopeStructureViewFactory implements PsiStructureViewFactory {
    @Override
    public @Nullable StructureViewBuilder getStructureViewBuilder(@NotNull PsiFile psiFile) {
        return new TreeBasedStructureViewBuilder() {
            @Override
            public @NotNull StructureViewModel createStructureViewModel(@Nullable Editor editor) {
                return new StructureViewModelBase(psiFile, editor, new EdiRootNode(psiFile));
            }
        };
    }

    private abstract static class BaseNode implements StructureViewTreeElement {
        protected final PsiFile file;
        protected final int offset;

        BaseNode(PsiFile file, int offset) {
            this.file = file;
            this.offset = Math.max(0, offset);
        }

        @Override
        public Object getValue() {
            return this;
        }

        @Override
        public void navigate(boolean requestFocus) {
            VirtualFile vf = file.getVirtualFile();
            if (vf != null) {
                new OpenFileDescriptor(file.getProject(), vf, Math.min(offset, file.getTextLength())).navigate(requestFocus);
            }
        }

        @Override
        public boolean canNavigate() {
            return true;
        }

        @Override
        public boolean canNavigateToSource() {
            return true;
        }

        protected ItemPresentation presentation(String text, String location) {
            return new ItemPresentation() {
                @Override
                public @Nullable String getPresentableText() {
                    return text;
                }

                @Override
                public @Nullable String getLocationString() {
                    return location;
                }

                @Override
                public @Nullable Icon getIcon(boolean unused) {
                    return EdiScopeIcons.FILE;
                }
            };
        }
    }

    private static class EdiRootNode extends BaseNode {
        EdiRootNode(PsiFile file) {
            super(file, 0);
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            return presentation(file.getName(), "EDI Transmission");
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            ParsedTransmission parsed = DocumentCacheService.getParsed(file);
            List<TreeElement> nodes = new ArrayList<>();
            if (parsed.getAdviceSegment() != null) {
                nodes.add(new SegmentNode(file, parsed.getAdviceSegment()));
            }
            for (TransmissionEnvelope env : parsed.getEnvelopes()) {
                if (env.isSynthetic()) {
                    addGroupNodes(nodes, env);
                } else {
                    nodes.add(new EnvelopeNode(file, env));
                }
            }
            return nodes.toArray(TreeElement.EMPTY_ARRAY);
        }

        private void addGroupNodes(List<TreeElement> target, TransmissionEnvelope env) {
            for (MessageGroup grp : env.getGroups()) {
                if (grp.isSynthetic()) {
                    for (TransactionRecord tx : grp.getTransactions()) {
                        target.add(new TransactionNode(file, tx));
                    }
                } else {
                    target.add(new GroupNode(file, grp));
                }
            }
        }
    }

    private static class EnvelopeNode extends BaseNode {
        private final TransmissionEnvelope env;

        EnvelopeNode(PsiFile file, TransmissionEnvelope env) {
            super(file, env.getFirstSegment() != null ? env.getFirstSegment().getStartOffset() : 0);
            this.env = env;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            String title = "Interchange" + (env.getId().isEmpty() ? "" : " #" + env.getId());
            String loc = (!env.getSenderId().isEmpty() || !env.getReceiverId().isEmpty())
                    ? env.getSenderId() + " → " + env.getReceiverId() : "";
            return presentation(title, loc);
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            List<TreeElement> list = new ArrayList<>();
            if (env.getStartSegment() != null) list.add(new SegmentNode(file, env.getStartSegment()));
            for (MessageGroup grp : env.getGroups()) {
                if (grp.isSynthetic()) {
                    for (TransactionRecord tx : grp.getTransactions()) list.add(new TransactionNode(file, tx));
                } else {
                    list.add(new GroupNode(file, grp));
                }
            }
            if (env.getEndSegment() != null) list.add(new SegmentNode(file, env.getEndSegment()));
            return list.toArray(TreeElement.EMPTY_ARRAY);
        }
    }

    private static class GroupNode extends BaseNode {
        private final MessageGroup group;

        GroupNode(PsiFile file, MessageGroup group) {
            super(file, group.getFirstSegment() != null ? group.getFirstSegment().getStartOffset() : 0);
            this.group = group;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            String title = "Group " + group.getFunctionalCode() + (group.getId().isEmpty() ? "" : " #" + group.getId());
            return presentation(title.trim(), group.getReleaseId());
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            List<TreeElement> list = new ArrayList<>();
            if (group.getStartSegment() != null) list.add(new SegmentNode(file, group.getStartSegment()));
            for (TransactionRecord tx : group.getTransactions()) list.add(new TransactionNode(file, tx));
            if (group.getEndSegment() != null) list.add(new SegmentNode(file, group.getEndSegment()));
            return list.toArray(TreeElement.EMPTY_ARRAY);
        }
    }

    private static class TransactionNode extends BaseNode {
        private final TransactionRecord tx;

        TransactionNode(PsiFile file, TransactionRecord tx) {
            super(file, tx.getStartOffset());
            this.tx = tx;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            return presentation(tx.getDisplayLabel(), tx.countLeafSegments() + " segments");
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            List<TreeElement> list = new ArrayList<>();
            if (tx.getStartSegment() != null) list.add(new SegmentNode(file, tx.getStartSegment()));
            for (RecordSegment seg : tx.getSegments()) list.add(new SegmentNode(file, seg));
            if (tx.getEndSegment() != null) list.add(new SegmentNode(file, tx.getEndSegment()));
            return list.toArray(TreeElement.EMPTY_ARRAY);
        }
    }

    private static class SegmentNode extends BaseNode {
        private final RecordSegment seg;

        SegmentNode(PsiFile file, RecordSegment seg) {
            super(file, seg.getStartOffset());
            this.seg = seg;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            return presentation(seg.getTag(), seg.getDescription());
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            List<TreeElement> list = new ArrayList<>();
            if (seg.isLoop()) {
                for (RecordSegment child : seg.getChildren()) list.add(new SegmentNode(file, child));
            } else {
                for (FieldUnit field : seg.getFields()) list.add(new FieldNode(file, field));
            }
            return list.toArray(TreeElement.EMPTY_ARRAY);
        }
    }

    private static class FieldNode extends BaseNode {
        private final FieldUnit field;

        FieldNode(PsiFile file, FieldUnit field) {
            super(file, field.getStartOffset());
            this.field = field;
        }

        @Override
        public @NotNull ItemPresentation getPresentation() {
            String val = field.getUnescapedValue().trim();
            String desc = field.getResolvedQualifierDescription() != null
                    ? field.getResolvedQualifierDescription()
                    : (field.getBlueprint() != null ? field.getBlueprint().getDescription() : "");
            return presentation(field.getQualifiedId() + (val.isEmpty() ? "" : " = " + val), desc);
        }

        @Override
        public TreeElement @NotNull [] getChildren() {
            if (!field.isComposite()) return TreeElement.EMPTY_ARRAY;
            List<TreeElement> list = new ArrayList<>();
            for (FieldUnit comp : field.getComponents()) list.add(new FieldNode(file, comp));
            return list.toArray(TreeElement.EMPTY_ARRAY);
        }
    }
}
