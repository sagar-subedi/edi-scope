package com.ediscope.lang;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;

/**
 * Shared icon handles for EDI Scope UI surfaces.
 */
public final class EdiScopeIcons {
    public static final Icon FILE = IconLoader.getIcon("/icons/ediScope.svg", EdiScopeIcons.class);
    public static final Icon TOOL_WINDOW = IconLoader.getIcon("/icons/ediScopeToolWindow.svg", EdiScopeIcons.class);

    private EdiScopeIcons() {
    }
}
