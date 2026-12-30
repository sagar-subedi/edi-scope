package com.ediscope.actions;

import com.ediscope.editor.EdiScopeInlayManager;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

public class ToggleLoopIndentAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        s.setIndentSegmentsInLoop(!s.isIndentSegmentsInLoop());
        EdiScopeInlayManager.refreshAllOpenEditors();
    }
}
