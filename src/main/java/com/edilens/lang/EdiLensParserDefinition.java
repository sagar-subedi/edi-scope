package com.edilens.lang;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiParser;
import com.intellij.lang.ParserDefinition;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.project.Project;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.IFileElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

/**
 * Lightweight PSI definition allowing IntelliJ editor features (folding, structure, completion,
 * highlighting, inlay hints, commenter) to attach cleanly to EDI documents.
 */
public class EdiLensParserDefinition implements ParserDefinition {
    public static final IFileElementType FILE = new IFileElementType(EdiLensLanguage.INSTANCE);
    public static final TokenSet COMMENTS = TokenSet.create(EdiLensTokenTypes.COMMENT);
    public static final TokenSet WHITE_SPACES = TokenSet.create(EdiLensTokenTypes.WHITESPACE);

    @Override
    public @NotNull Lexer createLexer(Project project) {
        return new EdiLensLexer();
    }

    @Override
    public @NotNull PsiParser createParser(Project project) {
        return (IElementType root, PsiBuilder builder) -> {
            PsiBuilder.Marker marker = builder.mark();
            while (!builder.eof()) {
                builder.advanceLexer();
            }
            marker.done(root);
            return builder.getTreeBuilt();
        };
    }

    @Override
    public @NotNull IFileElementType getFileNodeType() {
        return FILE;
    }

    @Override
    public @NotNull TokenSet getCommentTokens() {
        return COMMENTS;
    }

    @Override
    public @NotNull TokenSet getWhitespaceTokens() {
        return WHITE_SPACES;
    }

    @Override
    public @NotNull TokenSet getStringLiteralElements() {
        return TokenSet.EMPTY;
    }

    @Override
    public @NotNull PsiElement createElement(ASTNode node) {
        return new ASTWrapperPsiElement(node);
    }

    @Override
    public @NotNull PsiFile createFile(@NotNull FileViewProvider viewProvider) {
        return new EdiLensFile(viewProvider);
    }
}
