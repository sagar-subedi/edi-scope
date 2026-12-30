package com.ediscope.parser;

import com.ediscope.model.CommentToken;

import java.util.ArrayList;
import java.util.List;

/**
 * Streams comment tokens ({@code // ...}) and raw segment tokens while honoring EDIFACT release characters.
 */
public final class TokenStreamScanner {
    public sealed interface StreamToken permits CommentStreamToken, SegmentStreamToken {
    }

    public record CommentStreamToken(CommentToken comment) implements StreamToken {
    }

    public record SegmentStreamToken(int startOffset, int endOffset, String rawText, String endingDelimiter) implements StreamToken {
    }

    private TokenStreamScanner() {
    }

    public static List<StreamToken> scanDelimited(String source, char terminator, Character releaseChar) {
        List<StreamToken> tokens = new ArrayList<>();
        int len = source.length();
        int i = 0;

        while (i < len) {
            // Skip whitespace between tokens
            while (i < len && Character.isWhitespace(source.charAt(i))) {
                i++;
            }
            if (i >= len) break;

            // Check for // line comment
            if (i + 1 < len && source.charAt(i) == '/' && source.charAt(i + 1) == '/') {
                int start = i;
                int nl = source.indexOf('\n', i);
                int end = nl >= 0 ? nl : len;
                String text = source.substring(start, end);
                if (text.endsWith("\r")) {
                    text = text.substring(0, text.length() - 1);
                    end--;
                }
                tokens.add(new CommentStreamToken(new CommentToken(start, end, text)));
                i = nl >= 0 ? nl + 1 : len;
                continue;
            }

            // Special handling for EDIFACT UNA header (always 9 chars: UNA + 6 advice chars)
            if (tokens.stream().noneMatch(t -> t instanceof SegmentStreamToken)
                    && i + 9 <= len
                    && source.startsWith("UNA", i)) {
                tokens.add(new SegmentStreamToken(i, i + 9, source.substring(i, i + 9), String.valueOf(source.charAt(i + 8))));
                i += 9;
                continue;
            }

            // Read until unescaped terminator
            int start = i;
            boolean escaped = false;
            boolean foundTerminator = false;
            while (i < len) {
                char c = source.charAt(i);
                if (escaped) {
                    escaped = false;
                    i++;
                    continue;
                }
                if (releaseChar != null && c == releaseChar) {
                    escaped = true;
                    i++;
                    continue;
                }
                if (c == terminator) {
                    foundTerminator = true;
                    i++;
                    break;
                }
                i++;
            }
            int end = i;
            String raw = source.substring(start, end);
            if (!raw.isBlank()) {
                tokens.add(new SegmentStreamToken(start, end, raw, foundTerminator ? String.valueOf(terminator) : ""));
            }
        }

        return tokens;
    }

    public static List<StreamToken> scanFixedWidth(String source, int recordLength) {
        List<StreamToken> tokens = new ArrayList<>();
        int len = source.length();
        int i = 0;
        while (i < len) {
            int lineEnd = i;
            while (lineEnd < len && source.charAt(lineEnd) != '\n' && source.charAt(lineEnd) != '\r') {
                lineEnd++;
            }
            int afterBreak = lineEnd;
            String ending = "";
            if (lineEnd < len && source.charAt(lineEnd) == '\r') {
                afterBreak++;
                if (afterBreak < len && source.charAt(afterBreak) == '\n') {
                    afterBreak++;
                    ending = "\r\n";
                } else {
                    ending = "\r";
                }
            } else if (lineEnd < len && source.charAt(lineEnd) == '\n') {
                afterBreak++;
                ending = "\n";
            }

            String line = source.substring(i, lineEnd);
            String trimmedStart = line.stripLeading();
            if (trimmedStart.startsWith("//")) {
                int commentStart = i + (line.length() - trimmedStart.length());
                tokens.add(new CommentStreamToken(new CommentToken(commentStart, lineEnd, trimmedStart)));
            } else if (!line.isEmpty()) {
                if (line.length() > recordLength && recordLength > 0) {
                    // Emit line as-is so validation can flag length mismatch cleanly
                    tokens.add(new SegmentStreamToken(i, lineEnd, line, ending));
                } else {
                    tokens.add(new SegmentStreamToken(i, lineEnd, line, ending));
                }
            }
            i = afterBreak;
        }
        return tokens;
    }

    /**
     * Splits a string on a delimiter character while respecting an optional escape/release character.
     */
    public record Slice(int relStart, int relEnd, String raw, String unescaped) {
    }

    public static List<Slice> splitEscaped(String text, char delimiter, Character releaseChar) {
        List<Slice> slices = new ArrayList<>();
        int start = 0;
        boolean escaped = false;
        StringBuilder unesc = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                unesc.append(c);
                escaped = false;
                continue;
            }
            if (releaseChar != null && c == releaseChar) {
                escaped = true;
                continue;
            }
            if (c == delimiter) {
                slices.add(new Slice(start, i, text.substring(start, i), unesc.toString()));
                unesc.setLength(0);
                start = i + 1;
                continue;
            }
            unesc.append(c);
        }
        slices.add(new Slice(start, text.length(), text.substring(start), unesc.toString()));
        return slices;
    }
}
