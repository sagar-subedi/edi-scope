package com.ediscope.lang;

import com.intellij.psi.tree.IElementType;

/**
 * Lexer token types for EDI syntax highlighting.
 */
public final class EdiScopeTokenTypes {
    public static final IElementType SEGMENT_TAG = new IElementType("EDI_SEGMENT_TAG", EdiScopeLanguage.INSTANCE);
    public static final IElementType FIELD_SEPARATOR = new IElementType("EDI_FIELD_SEPARATOR", EdiScopeLanguage.INSTANCE);
    public static final IElementType COMPONENT_SEPARATOR = new IElementType("EDI_COMPONENT_SEPARATOR", EdiScopeLanguage.INSTANCE);
    public static final IElementType SEGMENT_TERMINATOR = new IElementType("EDI_SEGMENT_TERMINATOR", EdiScopeLanguage.INSTANCE);
    public static final IElementType VALUE = new IElementType("EDI_VALUE", EdiScopeLanguage.INSTANCE);
    public static final IElementType NUMBER = new IElementType("EDI_NUMBER", EdiScopeLanguage.INSTANCE);
    public static final IElementType COMMENT = new IElementType("EDI_COMMENT", EdiScopeLanguage.INSTANCE);
    public static final IElementType WHITESPACE = new IElementType("EDI_WHITESPACE", EdiScopeLanguage.INSTANCE);

    private EdiScopeTokenTypes() {
    }
}
