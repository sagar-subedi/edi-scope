package com.ediscope.lang;

import com.intellij.extapi.psi.PsiFileBase;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.psi.FileViewProvider;
import org.jetbrains.annotations.NotNull;

public class EdiScopeFile extends PsiFileBase {
    public EdiScopeFile(@NotNull FileViewProvider viewProvider) {
        super(viewProvider, EdiScopeLanguage.INSTANCE);
    }

    @Override
    public @NotNull FileType getFileType() {
        return EdiScopeFileType.INSTANCE;
    }

    @Override
    public String toString() {
        return "EDI Scope File";
    }
}
