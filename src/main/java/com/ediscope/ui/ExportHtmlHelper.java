package com.ediscope.ui;

import com.ediscope.model.ParsedTransmission;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileSaverDescriptor;
import com.intellij.openapi.fileChooser.FileSaverDialog;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFileWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Exports a parsed EDI transmission as a standalone HTML preview document.
 */
public final class ExportHtmlHelper {
    private ExportHtmlHelper() {
    }

    public static void exportWithChooser(Project project, String sourceFileName, ParsedTransmission transmission) {
        if (transmission == null) return;
        String baseName = sourceFileName != null ? sourceFileName.replaceAll("\\.[^.]+$", "") : "edi-preview";
        FileSaverDescriptor descriptor = new FileSaverDescriptor(
                "Export EDI Preview as HTML",
                "Choose where to save the standalone HTML preview report",
                "html"
        );
        FileSaverDialog dialog = FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project);
        VirtualFileWrapper target = dialog.save((com.intellij.openapi.vfs.VirtualFile) null, baseName + "-preview.html");
        if (target == null) return;

        Path outPath = target.getFile().toPath();
        String html = PreviewHtmlRenderer.render(sourceFileName, transmission);
        try {
            Files.writeString(outPath, html, StandardCharsets.UTF_8);
            notify(project, "Exported preview HTML to " + outPath, NotificationType.INFORMATION);
        } catch (IOException ex) {
            notify(project, "Failed to export HTML: " + ex.getMessage(), NotificationType.ERROR);
        }
    }

    private static void notify(Project project, String message, NotificationType type) {
        try {
            NotificationGroupManager.getInstance()
                    .getNotificationGroup("EDI Scope")
                    .createNotification(message, type)
                    .notify(project);
        } catch (Throwable ignored) {
            // Safe fallback if notification group unavailable
        }
    }
}
