package com.edilens.lang;

import com.intellij.psi.tree.IElementType;

/**
 * Lexer token types for EDI syntax highlighting.
 */
public final class EdiLensTokenTypes {
    public static final IElementType SEGMENT_TAG = new IElementType("EDI_SEGMENT_TAG", EdiLensLanguage.INSTANCE);
    public static final IElementType FIELD_SEPARATOR = new IElementType("EDI_FIELD_SEPARATOR", EdiLensLanguage.INSTANCE);
    public static final IElementType COMPONENT_SEPARATOR = new IElementType("EDI_COMPONENT_SEPARATOR", EdiLensLanguage.INSTANCE);
    public static final IElementType SEGMENT_TERMINATOR = new IElementType("EDI_SEGMENT_TERMINATOR", EdiLensLanguage.INSTANCE);
    public static final IElementType VALUE = new IElementType("EDI_VALUE", EdiLensLanguage.INSTANCE);
    public static final IElementType NUMBER = new IElementType("EDI_NUMBER", EdiLensLanguage.INSTANCE);
    public static final IElementType COMMENT = new IElementType("EDI_COMMENT", EdiLensLanguage.INSTANCE);
    public static final IElementType WHITESPACE = new IElementType("EDI_WHITESPACE", EdiLensLanguage.INSTANCE);

    private EdiLensTokenTypes() {
    }
}
