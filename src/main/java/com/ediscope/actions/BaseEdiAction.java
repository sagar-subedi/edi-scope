package com.ediscope.actions;

import com.ediscope.lang.EdiScopeFileType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

/**
 * Shared base action enabled only when an EDI Scope document is active.
 */
public abstract class BaseEdiAction extends AnAction {
    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        VirtualFile vf = resolveVirtualFile(e);
        e.getPresentation().setEnabledAndVisible(vf != null && vf.getFileType() == EdiScopeFileType.INSTANCE);
    }

    protected Editor resolveEditor(@NotNull AnActionEvent e) {
        return e.getData(CommonDataKeys.EDITOR);
    }

    protected VirtualFile resolveVirtualFile(@NotNull AnActionEvent e) {
        VirtualFile vf = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (vf != null) return vf;
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        return editor != null ? FileDocumentManager.getInstance().getFile(editor.getDocument()) : null;
    }
}
