package com.ediscope.actions;

import com.ediscope.editor.EdiScopeInlayManager;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;

public class ToggleElementIndexAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        s.setVdaElementIndexAnnotations(!s.isVdaElementIndexAnnotations());
        EdiScopeInlayManager.refreshAllOpenEditors();
        EditorNotifications.updateAll();
    }
}
