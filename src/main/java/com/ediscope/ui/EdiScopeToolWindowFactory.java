package com.ediscope.ui;

import com.ediscope.editor.EdiScopeInlayManager;
import com.ediscope.lang.EdiScopeFileType;
import com.ediscope.model.*;
import com.ediscope.parser.TransmissionFormatter;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.ScrollType;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorManagerEvent;
import com.intellij.openapi.fileEditor.FileEditorManagerListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.treeStructure.Tree;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;

/**
 * Persistent EDI Scope Explorer tool window with search filtering, toolbar actions,
 * and click-to-navigate from any envelope, group, transaction, loop, segment, or field node.
 */
public class EdiScopeToolWindowFactory implements ToolWindowFactory {
    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        ExplorerPanel panel = new ExplorerPanel(project);
        Content content = ContentFactory.getInstance().createContent(panel, "", false);
        panel.bindToDisposable(content);
        toolWindow.getContentManager().addContent(content);
    }

    private record NavNode(String label, int startOffset, int endOffset) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static class ExplorerPanel extends JPanel {
        private final Project project;
        private final DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Open an EDI file to inspect");
        private final DefaultTreeModel treeModel = new DefaultTreeModel(rootNode);
        private final Tree tree = new Tree(treeModel);
        private final SearchTextField searchField = new SearchTextField(false);
        private final JLabel statusLabel = new JLabel("No active EDI document");

        ExplorerPanel(Project project) {
            super(new BorderLayout(0, 4));
            this.project = project;

            JPanel topBar = new JPanel(new BorderLayout(4, 4));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));

            JButton refreshBtn = new JButton("Refresh");
            refreshBtn.addActionListener(e -> rebuildTree());
            JButton prettifyBtn = new JButton("Prettify");
            prettifyBtn.addActionListener(e -> applyFormat(true));
            JButton minifyBtn = new JButton("Minify");
            minifyBtn.addActionListener(e -> applyFormat(false));
            JButton previewBtn = new JButton("Preview");
            previewBtn.addActionListener(e -> openPreview());
            JButton hintsBtn = new JButton("Hints");
            hintsBtn.addActionListener(e -> {
                EdiScopeSettings s = EdiScopeSettings.getInstance();
                boolean next = !s.isInlaySegmentNames();
                s.setInlaySegmentNames(next);
                s.setInlayQualifierCodes(next);
                EdiScopeInlayManager.refreshAllOpenEditors();
            });

            buttons.add(refreshBtn);
            buttons.add(prettifyBtn);
            buttons.add(minifyBtn);
            buttons.add(previewBtn);
            buttons.add(hintsBtn);

            searchField.getTextEditor().getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    rebuildTree();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    rebuildTree();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    rebuildTree();
                }
            });

            topBar.add(buttons, BorderLayout.NORTH);
            topBar.add(searchField, BorderLayout.CENTER);
            topBar.add(statusLabel, BorderLayout.SOUTH);

            tree.setRootVisible(true);
            tree.addTreeSelectionListener(e -> navigateSelection(e.getPath()));

            add(topBar, BorderLayout.NORTH);
            add(new JBScrollPane(tree), BorderLayout.CENTER);

            rebuildTree();
        }

        void bindToDisposable(Disposable disposable) {
            project.getMessageBus().connect(disposable).subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, new FileEditorManagerListener() {
                @Override
                public void selectionChanged(@NotNull FileEditorManagerEvent event) {
                    rebuildTree();
                }
            });
        }

        private Editor activeEdiEditor() {
            Editor editor = FileEditorManager.getInstance(project).getSelectedTextEditor();
            if (editor == null) return null;
            VirtualFile vf = FileDocumentManager.getInstance().getFile(editor.getDocument());
            if (vf == null || vf.getFileType() != EdiScopeFileType.INSTANCE) {
                return null;
            }
            return editor;
        }

        private void applyFormat(boolean prettify) {
            Editor editor = activeEdiEditor();
            if (editor == null) return;
            Document doc = editor.getDocument();
            ParsedTransmission parsed = DocumentCacheService.getParsed(doc);
            EdiScopeSettings settings = EdiScopeSettings.getInstance();
            String result = prettify
                    ? TransmissionFormatter.prettify(parsed, settings.isIndentSegmentsInLoop(), settings.getIndentSpaces())
                    : TransmissionFormatter.minify(parsed);
            WriteCommandAction.runWriteCommandAction(project, prettify ? "Prettify EDI" : "Minify EDI", null, () -> doc.setText(result));
            rebuildTree();
        }

        private void openPreview() {
            Editor editor = activeEdiEditor();
            if (editor == null) return;
            VirtualFile vf = FileDocumentManager.getInstance().getFile(editor.getDocument());
            String name = vf != null ? vf.getName() : "document.edi";
            ParsedTransmission parsed = DocumentCacheService.getParsed(editor.getDocument(), name);
            EdiScopePreviewDialog.open(project, name, parsed, editor.getDocument());
        }

        private void navigateSelection(TreePath path) {
            if (path == null) return;
            Object last = path.getLastPathComponent();
            if (!(last instanceof DefaultMutableTreeNode node)) return;
            if (!(node.getUserObject() instanceof NavNode nav)) return;
            Editor editor = activeEdiEditor();
            if (editor == null) return;
            int docLen = editor.getDocument().getTextLength();
            int start = Math.max(0, Math.min(docLen, nav.startOffset()));
            int end = Math.max(start, Math.min(docLen, nav.endOffset()));
            editor.getCaretModel().moveToOffset(start);
            if (end > start) {
                editor.getSelectionModel().setSelection(start, end);
            }
            editor.getScrollingModel().scrollToCaret(ScrollType.CENTER);
        }

        private void rebuildTree() {
            rootNode.removeAllChildren();
            Editor editor = activeEdiEditor();
            if (editor == null) {
                rootNode.setUserObject("Open an EDI file to inspect");
                statusLabel.setText("No active EDI document");
                treeModel.reload();
                return;
            }
            VirtualFile vf = FileDocumentManager.getInstance().getFile(editor.getDocument());
            String fileName = vf != null ? vf.getName() : "EDI";
            ParsedTransmission parsed = DocumentCacheService.getParsed(editor.getDocument(), fileName);
            TransmissionSummary summary = parsed.buildSummary();
            String query = searchField.getText().trim().toLowerCase();

            rootNode.setUserObject(new NavNode(fileName + " — " + summary.title(), 0, 0));
            statusLabel.setText(summary.dialect().getDisplayName()
                    + (summary.release().isEmpty() ? "" : " " + summary.release())
                    + " | " + summary.segmentCount() + " seg | " + summary.issueCount() + " issue(s)");

            if (parsed.getAdviceSegment() != null) {
                addSegment(rootNode, parsed.getAdviceSegment(), query);
            }
            for (TransmissionEnvelope env : parsed.getEnvelopes()) {
                DefaultMutableTreeNode envNode = env.isSynthetic()
                        ? rootNode
                        : new DefaultMutableTreeNode(new NavNode(
                                "Interchange" + (env.getId().isEmpty() ? "" : " #" + env.getId())
                                        + (!env.getSenderId().isEmpty() ? " (" + env.getSenderId() + " → " + env.getReceiverId() + ")" : ""),
                                env.getFirstSegment() != null ? env.getFirstSegment().getStartOffset() : 0,
                                env.getFirstSegment() != null ? env.getFirstSegment().getTagEndOffset() : 0
                        ));
                if (!env.isSynthetic()) {
                    rootNode.add(envNode);
                    if (env.getStartSegment() != null) addSegment(envNode, env.getStartSegment(), query);
                }

                for (MessageGroup grp : env.getGroups()) {
                    DefaultMutableTreeNode grpNode = grp.isSynthetic()
                            ? envNode
                            : new DefaultMutableTreeNode(new NavNode(
                                    "Group " + grp.getFunctionalCode() + (grp.getId().isEmpty() ? "" : " #" + grp.getId()),
                                    grp.getFirstSegment() != null ? grp.getFirstSegment().getStartOffset() : 0,
                                    grp.getFirstSegment() != null ? grp.getFirstSegment().getTagEndOffset() : 0
                            ));
                    if (!grp.isSynthetic()) {
                        envNode.add(grpNode);
                        if (grp.getStartSegment() != null) addSegment(grpNode, grp.getStartSegment(), query);
                    }

                    for (TransactionRecord tx : grp.getTransactions()) {
                        DefaultMutableTreeNode txNode = new DefaultMutableTreeNode(new NavNode(
                                tx.getDisplayLabel(),
                                tx.getStartOffset(),
                                tx.getFirstSegment() != null ? tx.getFirstSegment().getTagEndOffset() : tx.getStartOffset()
                        ));
                        if (tx.getStartSegment() != null) addSegment(txNode, tx.getStartSegment(), query);
                        for (RecordSegment seg : tx.getSegments()) {
                            addSegment(txNode, seg, query);
                        }
                        if (tx.getEndSegment() != null) addSegment(txNode, tx.getEndSegment(), query);
                        if (query.isEmpty() || txNode.getChildCount() > 0) {
                            grpNode.add(txNode);
                        }
                    }

                    if (!grp.isSynthetic() && grp.getEndSegment() != null) {
                        addSegment(grpNode, grp.getEndSegment(), query);
                    }
                }

                if (!env.isSynthetic() && env.getEndSegment() != null) {
                    addSegment(envNode, env.getEndSegment(), query);
                }
            }
            treeModel.reload();
            for (int i = 0; i < Math.min(tree.getRowCount(), 40); i++) {
                tree.expandRow(i);
            }
        }

        private void addSegment(DefaultMutableTreeNode parent, RecordSegment seg, String query) {
            if (seg.isLoop()) {
                DefaultMutableTreeNode loopNode = new DefaultMutableTreeNode(new NavNode(
                        "Loop: " + seg.getTag() + " (" + seg.countLeafSegments() + ")",
                        seg.getStartOffset(),
                        seg.getStartOffset()
                ));
                for (RecordSegment child : seg.getChildren()) {
                    addSegment(loopNode, child, query);
                }
                if (query.isEmpty() || loopNode.getChildCount() > 0) {
                    parent.add(loopNode);
                }
                return;
            }
            String label = seg.getTag() + (seg.getDescription().isEmpty() ? "" : " — " + seg.getDescription());
            boolean matches = query.isEmpty()
                    || label.toLowerCase().contains(query)
                    || seg.getRawText().toLowerCase().contains(query);
            if (!matches) return;

            DefaultMutableTreeNode segNode = new DefaultMutableTreeNode(
                    new NavNode(label, seg.getStartOffset(), seg.getTagEndOffset())
            );
            for (FieldUnit field : seg.getFields()) {
                addField(segNode, field);
            }
            parent.add(segNode);
        }

        private void addField(DefaultMutableTreeNode parent, FieldUnit field) {
            String val = field.getUnescapedValue().trim();
            String desc = field.getResolvedQualifierDescription() != null
                    ? " (" + field.getResolvedQualifierDescription() + ")"
                    : (field.getBlueprint() != null && !field.getBlueprint().getDescription().isEmpty()
                            ? " — " + field.getBlueprint().getDescription() : "");
            String label = field.getQualifiedId() + (val.isEmpty() ? "" : " = " + val) + desc;
            DefaultMutableTreeNode fieldNode = new DefaultMutableTreeNode(
                    new NavNode(label, field.getStartOffset(), field.getEndOffset())
            );
            if (field.isComposite()) {
                for (FieldUnit comp : field.getComponents()) {
                    addField(fieldNode, comp);
                }
            }
            parent.add(fieldNode);
        }
    }
}
