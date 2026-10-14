package com.edilens.lang;

import com.intellij.extapi.psi.PsiFileBase;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.psi.FileViewProvider;
import org.jetbrains.annotations.NotNull;

public class EdiLensFile extends PsiFileBase {
    public EdiLensFile(@NotNull FileViewProvider viewProvider) {
        super(viewProvider, EdiLensLanguage.INSTANCE);
    }

    @Override
    public @NotNull FileType getFileType() {
        return EdiLensFileType.INSTANCE;
    }

    @Override
    public String toString() {
        return "EDI Lens File";
    }
}
