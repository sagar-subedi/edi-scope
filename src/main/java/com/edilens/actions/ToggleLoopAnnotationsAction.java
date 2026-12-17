package com.edilens.actions;

import com.edilens.editor.EdiLensInlayManager;
import com.edilens.settings.EdiLensSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

public class ToggleLoopAnnotationsAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        EdiLensSettings s = EdiLensSettings.getInstance();
        s.setEnableLoopAnnotations(!s.isEnableLoopAnnotations());
        EdiLensInlayManager.refreshAllOpenEditors();
    }
}
