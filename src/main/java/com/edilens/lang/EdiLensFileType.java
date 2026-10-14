package com.edilens.lang;

import com.intellij.openapi.fileTypes.LanguageFileType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

/**
 * File type registration for {@code .edi}, {@code .x12}, {@code .ansi}, {@code .edifact}, {@code .vda}, {@code .VDA}.
 */
public final class EdiLensFileType extends LanguageFileType {
    public static final EdiLensFileType INSTANCE = new EdiLensFileType();

    private EdiLensFileType() {
        super(EdiLensLanguage.INSTANCE);
    }

    @Override
    public @NotNull String getName() {
        return "EDI Lens File";
    }

    @Override
    public @NotNull String getDescription() {
        return "Electronic Data Interchange document (X12, HIPAA, EDIFACT, VDA)";
    }

    @Override
    public @NotNull String getDefaultExtension() {
        return "edi";
    }

    @Override
    public @Nullable Icon getIcon() {
        return EdiLensIcons.FILE;
    }
}
