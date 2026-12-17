package com.edilens.actions;

import com.edilens.model.ParsedTransmission;
import com.edilens.parser.TransmissionFormatter;
import com.edilens.services.DocumentCacheService;
import com.edilens.settings.EdiLensSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public class PrettifyAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        Editor editor = resolveEditor(e);
        if (project == null || editor == null) return;
        Document doc = editor.getDocument();
        VirtualFile vf = resolveVirtualFile(e);
        ParsedTransmission parsed = DocumentCacheService.getParsed(doc, vf != null ? vf.getName() : null);
        EdiLensSettings settings = EdiLensSettings.getInstance();
        String formatted = TransmissionFormatter.prettify(parsed, settings.isIndentSegmentsInLoop(), settings.getIndentSpaces());
        WriteCommandAction.runWriteCommandAction(project, "Prettify EDI", null, () -> doc.setText(formatted));
    }
}
