package com.edilens.lang;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;

/**
 * Shared icon handles for EDI Lens UI surfaces.
 */
public final class EdiLensIcons {
    public static final Icon FILE = IconLoader.getIcon("/icons/ediLens.svg", EdiLensIcons.class);
    public static final Icon TOOL_WINDOW = IconLoader.getIcon("/icons/ediLensToolWindow.svg", EdiLensIcons.class);

    private EdiLensIcons() {
    }
}
