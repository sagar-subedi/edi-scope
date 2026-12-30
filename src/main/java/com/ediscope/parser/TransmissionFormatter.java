package com.ediscope.parser;

import com.ediscope.model.CommentToken;
import com.ediscope.model.InterchangeDialect;
import com.ediscope.model.ParsedTransmission;
import com.ediscope.model.RecordSegment;

import java.util.List;

/**
 * Formats parsed EDI documents in either readable multi-line form (Prettify)
 * or compact single-line payload form (Minify).
 */
public final class TransmissionFormatter {
    private TransmissionFormatter() {
    }

    public static String prettify(ParsedTransmission transmission, boolean indentLoops, int indentSpaces) {
        if (transmission == null) {
            return "";
        }
        if (transmission.getDialect() == InterchangeDialect.VDA) {
            // Fixed-width records must never be indented; normalize line breaks only
            StringBuilder sb = new StringBuilder();
            for (RecordSegment seg : transmission.getLeafSegments()) {
                for (CommentToken comment : seg.getLeadingComments()) {
                    sb.append(comment.rawText()).append('\n');
                }
                sb.append(stripTrailingLineBreaks(seg.getRawText())).append('\n');
            }
            for (CommentToken comment : transmission.getTrailingComments()) {
                sb.append(comment.rawText()).append('\n');
            }
            return stripSingleTrailingNewline(sb);
        }

        StringBuilder sb = new StringBuilder();
        String indentUnit = " ".repeat(Math.max(1, indentSpaces));
        List<RecordSegment> leaves = transmission.getLeafSegments();
        for (RecordSegment seg : leaves) {
            String indent = indentLoops ? indentUnit.repeat(Math.max(0, seg.getNestingLevel())) : "";
            for (CommentToken comment : seg.getLeadingComments()) {
                sb.append(indent).append(comment.rawText().strip()).append('\n');
            }
            sb.append(indent).append(seg.getRawText().strip()).append('\n');
        }
        for (CommentToken comment : transmission.getTrailingComments()) {
            sb.append(comment.rawText().strip()).append('\n');
        }
        return stripSingleTrailingNewline(sb);
    }

    public static String minify(ParsedTransmission transmission) {
        if (transmission == null) {
            return "";
        }
        if (transmission.getDialect() == InterchangeDialect.VDA) {
            return prettify(transmission, false, 0);
        }
        StringBuilder sb = new StringBuilder();
        for (RecordSegment seg : transmission.getLeafSegments()) {
            for (CommentToken comment : seg.getLeadingComments()) {
                if (!sb.isEmpty() && sb.charAt(sb.length() - 1) != '\n') {
                    sb.append('\n');
                }
                sb.append(comment.rawText().strip()).append('\n');
            }
            sb.append(seg.getRawText().strip());
        }
        for (CommentToken comment : transmission.getTrailingComments()) {
            if (!sb.isEmpty() && sb.charAt(sb.length() - 1) != '\n') {
                sb.append('\n');
            }
            sb.append(comment.rawText().strip()).append('\n');
        }
        return stripSingleTrailingNewline(sb);
    }

    private static String stripTrailingLineBreaks(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == '\n' || s.charAt(end - 1) == '\r')) {
            end--;
        }
        return s.substring(0, end);
    }

    private static String stripSingleTrailingNewline(StringBuilder sb) {
        if (!sb.isEmpty() && sb.charAt(sb.length() - 1) == '\n') {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }
}
