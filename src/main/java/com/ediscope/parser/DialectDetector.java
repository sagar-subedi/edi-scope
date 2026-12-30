package com.ediscope.parser;

import com.ediscope.model.InterchangeDialect;

/**
 * Identifies the EDI dialect from document content headers or filename extension.
 */
public final class DialectDetector {
    private DialectDetector() {
    }

    public static InterchangeDialect detect(String content) {
        if (content == null || content.isBlank()) {
            return InterchangeDialect.UNKNOWN;
        }
        String sample = skipLeadingCommentsAndWhitespace(content);
        if (sample.startsWith("ISA")) {
            return InterchangeDialect.X12;
        }
        if (sample.startsWith("UNA:") || sample.startsWith("UNB+") || sample.startsWith("UNH+")
                || (sample.startsWith("UNA") && sample.length() >= 9)) {
            return InterchangeDialect.EDIFACT;
        }
        if (isVdaHeader(sample)) {
            return InterchangeDialect.VDA;
        }
        // Fallback heuristic: scan first non-empty line for common X12/EDIFACT tags
        int nl = sample.indexOf('\n');
        String firstLine = nl >= 0 ? sample.substring(0, nl).trim() : sample.trim();
        if (firstLine.matches("^(GS|ST|BEG|BSN|BIG|BHT)\\*.*")) {
            return InterchangeDialect.X12;
        }
        if (firstLine.matches("^(UNG|UNH|BGM|DTM|NAD)\\+.*")) {
            return InterchangeDialect.EDIFACT;
        }
        return InterchangeDialect.UNKNOWN;
    }

    public static InterchangeDialect detect(String content, String fileName) {
        InterchangeDialect byContent = detect(content);
        if (byContent != InterchangeDialect.UNKNOWN) {
            return byContent;
        }
        if (fileName == null) {
            return InterchangeDialect.UNKNOWN;
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".x12") || lower.endsWith(".ansi")) {
            return InterchangeDialect.X12;
        }
        if (lower.endsWith(".edifact")) {
            return InterchangeDialect.EDIFACT;
        }
        if (lower.endsWith(".vda")) {
            return InterchangeDialect.VDA;
        }
        return InterchangeDialect.UNKNOWN;
    }

    private static boolean isVdaHeader(String sample) {
        if (sample.length() < 128) {
            return false;
        }
        if (!(sample.startsWith("511") || sample.startsWith("711"))) {
            return false;
        }
        char at128 = sample.length() > 128 ? sample.charAt(128) : '\n';
        return at128 == '\n' || at128 == '\r' || sample.length() == 128;
    }

    public static String skipLeadingCommentsAndWhitespace(String content) {
        int i = 0;
        int len = content.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(content.charAt(i))) {
                i++;
            }
            if (i + 1 < len && content.charAt(i) == '/' && content.charAt(i + 1) == '/') {
                int nextLine = content.indexOf('\n', i);
                if (nextLine < 0) {
                    return "";
                }
                i = nextLine + 1;
                continue;
            }
            break;
        }
        return content.substring(i);
    }

    public static int firstContentOffset(String content) {
        int i = 0;
        int len = content.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(content.charAt(i))) {
                i++;
            }
            if (i + 1 < len && content.charAt(i) == '/' && content.charAt(i + 1) == '/') {
                int nextLine = content.indexOf('\n', i);
                if (nextLine < 0) {
                    return len;
                }
                i = nextLine + 1;
                continue;
            }
            break;
        }
        return i;
    }
}
