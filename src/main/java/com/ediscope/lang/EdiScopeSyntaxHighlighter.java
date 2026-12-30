package com.ediscope.lang;

import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;

import static com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey;

/**
 * Syntax highlighter and semantic TextAttributesKey definitions for EDI Scope.
 */
public class EdiScopeSyntaxHighlighter extends SyntaxHighlighterBase {
    public static final TextAttributesKey SEGMENT_TAG =
            createTextAttributesKey("EDI_SCOPE_SEGMENT_TAG", DefaultLanguageHighlighterColors.KEYWORD);
    public static final TextAttributesKey SEPARATOR =
            createTextAttributesKey("EDI_SCOPE_SEPARATOR", DefaultLanguageHighlighterColors.OPERATION_SIGN);
    public static final TextAttributesKey TERMINATOR =
            createTextAttributesKey("EDI_SCOPE_TERMINATOR", DefaultLanguageHighlighterColors.SEMICOLON);
    public static final TextAttributesKey COMMENT =
            createTextAttributesKey("EDI_SCOPE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);
    public static final TextAttributesKey NUMBER =
            createTextAttributesKey("EDI_SCOPE_NUMBER", DefaultLanguageHighlighterColors.NUMBER);
    public static final TextAttributesKey DATETIME =
            createTextAttributesKey("EDI_SCOPE_DATETIME", DefaultLanguageHighlighterColors.STRING);
    public static final TextAttributesKey QUALIFIER =
            createTextAttributesKey("EDI_SCOPE_QUALIFIER", DefaultLanguageHighlighterColors.CONSTANT);
    public static final TextAttributesKey VALUE =
            createTextAttributesKey("EDI_SCOPE_VALUE", DefaultLanguageHighlighterColors.IDENTIFIER);
    public static final TextAttributesKey INLINE_HINT =
            createTextAttributesKey("EDI_SCOPE_INLINE_HINT", DefaultLanguageHighlighterColors.LINE_COMMENT);

    private static final TextAttributesKey[] SEGMENT_TAG_KEYS = new TextAttributesKey[]{SEGMENT_TAG};
    private static final TextAttributesKey[] SEPARATOR_KEYS = new TextAttributesKey[]{SEPARATOR};
    private static final TextAttributesKey[] TERMINATOR_KEYS = new TextAttributesKey[]{TERMINATOR};
    private static final TextAttributesKey[] COMMENT_KEYS = new TextAttributesKey[]{COMMENT};
    private static final TextAttributesKey[] NUMBER_KEYS = new TextAttributesKey[]{NUMBER};
    private static final TextAttributesKey[] VALUE_KEYS = new TextAttributesKey[]{VALUE};
    private static final TextAttributesKey[] EMPTY_KEYS = new TextAttributesKey[0];

    @Override
    public @NotNull Lexer getHighlightingLexer() {
        return new EdiScopeLexer();
    }

    @Override
    public TextAttributesKey @NotNull [] getTokenHighlights(IElementType tokenType) {
        if (EdiScopeTokenTypes.SEGMENT_TAG.equals(tokenType)) return SEGMENT_TAG_KEYS;
        if (EdiScopeTokenTypes.FIELD_SEPARATOR.equals(tokenType) || EdiScopeTokenTypes.COMPONENT_SEPARATOR.equals(tokenType)) {
            return SEPARATOR_KEYS;
        }
        if (EdiScopeTokenTypes.SEGMENT_TERMINATOR.equals(tokenType)) return TERMINATOR_KEYS;
        if (EdiScopeTokenTypes.COMMENT.equals(tokenType)) return COMMENT_KEYS;
        if (EdiScopeTokenTypes.NUMBER.equals(tokenType)) return NUMBER_KEYS;
        if (EdiScopeTokenTypes.VALUE.equals(tokenType)) return VALUE_KEYS;
        return EMPTY_KEYS;
    }
}
