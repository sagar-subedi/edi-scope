package com.ediscope.actions;

import com.ediscope.model.ParsedTransmission;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.ui.EdiScopePreviewDialog;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public class OpenPreviewAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        Editor editor = resolveEditor(e);
        if (project == null || editor == null) return;
        Document doc = editor.getDocument();
        VirtualFile vf = resolveVirtualFile(e);
        String name = vf != null ? vf.getName() : "document.edi";
        ParsedTransmission parsed = DocumentCacheService.getParsed(doc, name);
        EdiScopePreviewDialog.open(project, name, parsed, doc);
    }
}
