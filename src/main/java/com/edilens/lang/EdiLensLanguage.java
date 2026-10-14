package com.edilens.lang;

import com.intellij.lang.Language;

/**
 * Language definition shared across X12, HIPAA, EDIFACT, and VDA files.
 */
public final class EdiLensLanguage extends Language {
    public static final EdiLensLanguage INSTANCE = new EdiLensLanguage();

    private EdiLensLanguage() {
        super("EdiLens");
    }

    @Override
    public String getDisplayName() {
        return "EDI (X12 / EDIFACT / VDA)";
    }
}
