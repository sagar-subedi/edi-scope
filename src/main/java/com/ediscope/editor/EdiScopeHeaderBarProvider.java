package com.ediscope.editor;

import com.ediscope.lang.EdiScopeFileType;
import com.ediscope.model.InterchangeDialect;
import com.ediscope.model.ParsedTransmission;
import com.ediscope.model.TransmissionSummary;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.ediscope.ui.EdiScopePreviewDialog;
import com.ediscope.ui.ExportHtmlHelper;
import com.ediscope.parser.TransmissionFormatter;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.EditorNotificationPanel;
import com.intellij.ui.EditorNotificationProvider;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.function.Function;

/**
 * Compact header action bar (equivalent to VS Code CodeLens header actions) at the top of EDI editors.
 */
public class EdiScopeHeaderBarProvider implements EditorNotificationProvider {
    @Override
    public @Nullable Function<? super @NotNull FileEditor, ? extends @Nullable JComponent> collectNotificationData(
            @NotNull Project project,
            @NotNull VirtualFile file
    ) {
        if (file.getFileType() != EdiScopeFileType.INSTANCE) {
            return null;
        }
        EdiScopeSettings settings = EdiScopeSettings.getInstance();
        if (!settings.isEnableHeaderActions()) {
            return null;
        }
        return fileEditor -> {
            Document doc = FileDocumentManager.getInstance().getDocument(file);
            if (doc == null) return null;
            ParsedTransmission parsed = DocumentCacheService.getParsed(doc, file.getName());
            TransmissionSummary summary = parsed.buildSummary();

            EditorNotificationPanel panel = new EditorNotificationPanel(fileEditor, EditorNotificationPanel.Status.Info);
            String releaseBadge = summary.release().isEmpty() ? "" : " " + summary.release();
            String issueBadge = summary.issueCount() > 0 ? "  •  " + summary.issueCount() + " issue(s)" : "  •  Valid";
            panel.setText("EDI Scope: " + summary.dialect().getDisplayName() + releaseBadge
                    + "  •  " + summary.segmentCount() + " segments" + issueBadge);

            panel.createActionLabel("Prettify", () -> {
                ParsedTransmission latest = DocumentCacheService.getParsed(doc, file.getName());
                String formatted = TransmissionFormatter.prettify(latest, settings.isIndentSegmentsInLoop(), settings.getIndentSpaces());
                WriteCommandAction.runWriteCommandAction(project, "Prettify EDI", null, () -> doc.setText(formatted));
            });

            panel.createActionLabel("Minify", () -> {
                ParsedTransmission latest = DocumentCacheService.getParsed(doc, file.getName());
                String minified = TransmissionFormatter.minify(latest);
                WriteCommandAction.runWriteCommandAction(project, "Minify EDI", null, () -> doc.setText(minified));
            });

            panel.createActionLabel("Preview", () -> {
                ParsedTransmission latest = DocumentCacheService.getParsed(doc, file.getName());
                EdiScopePreviewDialog.open(project, file.getName(), latest, doc);
            });

            panel.createActionLabel("Export HTML", () -> {
                ParsedTransmission latest = DocumentCacheService.getParsed(doc, file.getName());
                ExportHtmlHelper.exportWithChooser(project, file.getName(), latest);
            });

            if (parsed.getDialect() == InterchangeDialect.VDA) {
                String stateLabel = settings.isVdaElementIndexAnnotations() ? "On" : "Off";
                panel.createActionLabel("Field Index (" + stateLabel + ")", () -> {
                    settings.setVdaElementIndexAnnotations(!settings.isVdaElementIndexAnnotations());
                    EdiScopeInlayManager.refreshAllOpenEditors();
                    EditorNotifications.updateAll();
                });
            } else {
                String stateLabel = settings.isInlaySegmentNames() ? "On" : "Off";
                panel.createActionLabel("Hints (" + stateLabel + ")", () -> {
                    boolean next = !settings.isInlaySegmentNames();
                    settings.setInlaySegmentNames(next);
                    settings.setInlayQualifierCodes(next);
                    EdiScopeInlayManager.refreshAllOpenEditors();
                    EditorNotifications.updateAll();
                });
            }
            return panel;
        };
    }
}
