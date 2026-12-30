package com.ediscope.actions;

import com.ediscope.editor.EdiScopeInlayManager;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;

public class ToggleInlayHintsAction extends BaseEdiAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        boolean next = !s.isInlaySegmentNames();
        s.setInlaySegmentNames(next);
        s.setInlayQualifierCodes(next);
        EdiScopeInlayManager.refreshAllOpenEditors();
        EditorNotifications.updateAll();
    }
}
