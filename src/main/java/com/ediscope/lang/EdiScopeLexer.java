package com.ediscope.lang;

import com.ediscope.model.DelimiterSet;
import com.ediscope.model.InterchangeDialect;
import com.ediscope.parser.DialectDetector;
import com.ediscope.parser.EdifactDialectParser;
import com.ediscope.parser.X12DialectParser;
import com.intellij.lexer.LexerBase;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fast dialect-aware lexer supporting X12, EDIFACT (including UNA & {@code ?} escapes), VDA, and {@code //} comments.
 */
public class EdiScopeLexer extends LexerBase {
    private CharSequence buffer = "";
    private int startOffset;
    private int endOffset;
    private int currentPos;
    private int tokenStart;
    private int tokenEnd;
    private IElementType tokenType;
    private boolean atSegmentStart = true;

    private InterchangeDialect dialect = InterchangeDialect.UNKNOWN;
    private char fieldSep = '*';
    private char compSep = ':';
    private char segTerm = '~';
    private Character releaseChar = null;

    @Override
    public void start(@NotNull CharSequence buffer, int startOffset, int endOffset, int initialState) {
        this.buffer = buffer;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.currentPos = startOffset;
        this.atSegmentStart = (initialState == 0);
        configureDialect(buffer.subSequence(startOffset, Math.min(endOffset, startOffset + 512)).toString());
        advance();
    }

    private void configureDialect(String sample) {
        this.dialect = DialectDetector.detect(sample);
        if (dialect == InterchangeDialect.X12) {
            DelimiterSet d = X12DialectParser.detectDelimiters(sample);
            fieldSep = d.getFieldSeparator().charAt(0);
            compSep = d.getComponentSeparator().charAt(0);
            segTerm = d.getSegmentTerminator().charAt(0);
            releaseChar = null;
        } else if (dialect == InterchangeDialect.EDIFACT) {
            DelimiterSet d = EdifactDialectParser.detectDelimiters(sample);
            fieldSep = d.getFieldSeparator().charAt(0);
            compSep = d.getComponentSeparator().charAt(0);
            segTerm = d.getSegmentTerminator().charAt(0);
            releaseChar = d.getReleaseCharacter() != null && !d.getReleaseCharacter().isEmpty()
                    ? d.getReleaseCharacter().charAt(0) : '?';
        } else if (dialect == InterchangeDialect.VDA) {
            fieldSep = '\0';
            compSep = '\0';
            segTerm = '\n';
            releaseChar = null;
        } else {
            fieldSep = '*';
            compSep = ':';
            segTerm = '~';
            releaseChar = null;
        }
    }

    @Override
    public int getState() {
        return atSegmentStart ? 0 : 1;
    }

    @Override
    public @Nullable IElementType getTokenType() {
        return tokenType;
    }

    @Override
    public int getTokenStart() {
        return tokenStart;
    }

    @Override
    public int getTokenEnd() {
        return tokenEnd;
    }

    @Override
    public @NotNull CharSequence getBufferSequence() {
        return buffer;
    }

    @Override
    public int getBufferEnd() {
        return endOffset;
    }

    @Override
    public void advance() {
        if (currentPos >= endOffset) {
            tokenType = null;
            return;
        }

        tokenStart = currentPos;
        char c = buffer.charAt(currentPos);

        // Whitespace
        if (Character.isWhitespace(c)) {
            while (currentPos < endOffset && Character.isWhitespace(buffer.charAt(currentPos))) {
                if (buffer.charAt(currentPos) == '\n' && dialect == InterchangeDialect.VDA) {
                    atSegmentStart = true;
                }
                currentPos++;
            }
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.WHITESPACE;
            return;
        }

        // Line comment: //
        if (c == '/' && currentPos + 1 < endOffset && buffer.charAt(currentPos + 1) == '/') {
            currentPos += 2;
            while (currentPos < endOffset && buffer.charAt(currentPos) != '\n' && buffer.charAt(currentPos) != '\r') {
                currentPos++;
            }
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.COMMENT;
            return;
        }

        // VDA fixed-width lines
        if (dialect == InterchangeDialect.VDA) {
            if (atSegmentStart && currentPos + 3 <= endOffset) {
                currentPos += 3;
                tokenEnd = currentPos;
                tokenType = EdiScopeTokenTypes.SEGMENT_TAG;
                atSegmentStart = false;
                return;
            }
            while (currentPos < endOffset && buffer.charAt(currentPos) != '\n' && buffer.charAt(currentPos) != '\r') {
                currentPos++;
            }
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.VALUE;
            return;
        }

        // Delimited dialects (X12, EDIFACT, UNKNOWN fallback)
        if (c == segTerm) {
            currentPos++;
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.SEGMENT_TERMINATOR;
            atSegmentStart = true;
            return;
        }
        if (c == fieldSep) {
            currentPos++;
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.FIELD_SEPARATOR;
            atSegmentStart = false;
            return;
        }
        if (c == compSep) {
            currentPos++;
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.COMPONENT_SEPARATOR;
            atSegmentStart = false;
            return;
        }

        // EDIFACT UNA service string advice (9 chars)
        if (atSegmentStart && dialect == InterchangeDialect.EDIFACT && currentPos + 9 <= endOffset
                && buffer.subSequence(currentPos, currentPos + 3).toString().equals("UNA")) {
            currentPos += 3;
            tokenEnd = currentPos;
            tokenType = EdiScopeTokenTypes.SEGMENT_TAG;
            atSegmentStart = false;
            return;
        }

        // Value or Segment Tag
        boolean isTag = atSegmentStart;
        boolean escaped = false;
        boolean allDigits = true;
        int dotCount = 0;
        while (currentPos < endOffset) {
            char ch = buffer.charAt(currentPos);
            if (escaped) {
                escaped = false;
                allDigits = false;
                currentPos++;
                continue;
            }
            if (releaseChar != null && ch == releaseChar) {
                escaped = true;
                allDigits = false;
                currentPos++;
                continue;
            }
            if (ch == segTerm || ch == fieldSep || ch == compSep || ch == '\n' || ch == '\r') {
                break;
            }
            if (!(ch >= '0' && ch <= '9')) {
                if (ch == '.' && dotCount == 0) {
                    dotCount++;
                } else {
                    allDigits = false;
                }
            }
            currentPos++;
        }
        tokenEnd = currentPos;
        if (isTag) {
            tokenType = EdiScopeTokenTypes.SEGMENT_TAG;
            atSegmentStart = false;
        } else {
            tokenType = allDigits && tokenEnd > tokenStart ? EdiScopeTokenTypes.NUMBER : EdiScopeTokenTypes.VALUE;
        }
    }
}
