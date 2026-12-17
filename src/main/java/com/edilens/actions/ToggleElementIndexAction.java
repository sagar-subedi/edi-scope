package com.edilens.actions;

import com.edilens.editor.EdiLensInlayManager;
import com.edilens.settings.EdiLensSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;

public class ToggleElementIndexAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        EdiLensSettings s = EdiLensSettings.getInstance();
        s.setVdaElementIndexAnnotations(!s.isVdaElementIndexAnnotations());
        EdiLensInlayManager.refreshAllOpenEditors();
        EditorNotifications.updateAll();
    }
}
