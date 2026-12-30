package com.ediscope.lang;

import com.intellij.lang.Language;

/**
 * Language definition shared across X12, HIPAA, EDIFACT, and VDA files.
 */
public final class EdiScopeLanguage extends Language {
    public static final EdiScopeLanguage INSTANCE = new EdiScopeLanguage();

    private EdiScopeLanguage() {
        super("EdiScope");
    }

    @Override
    public String getDisplayName() {
        return "EDI (X12 / EDIFACT / VDA)";
    }
}
