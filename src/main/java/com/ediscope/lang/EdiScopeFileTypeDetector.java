package com.ediscope.lang;

import com.ediscope.model.InterchangeDialect;
import com.ediscope.parser.DialectDetector;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.FileTypeRegistry;
import com.intellij.openapi.util.io.ByteSequence;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Detects extensionless or generically named EDI files by inspecting their header bytes.
 */
public class EdiScopeFileTypeDetector implements FileTypeRegistry.FileTypeDetector {
    @Override
    public @Nullable FileType detect(
            @NotNull VirtualFile file,
            @NotNull ByteSequence firstBytes,
            @Nullable CharSequence firstCharsIfText
    ) {
        String name = file.getName().toLowerCase();
        if (name.endsWith(".edi") || name.endsWith(".x12") || name.endsWith(".ansi")
                || name.endsWith(".edifact") || name.endsWith(".vda")) {
            return EdiScopeFileType.INSTANCE;
        }
        if (firstCharsIfText == null) {
            return null;
        }
        String sample = firstCharsIfText.toString();
        InterchangeDialect detected = DialectDetector.detect(sample);
        // Only auto-claim files with unambiguous envelope headers (ISA/UNA/UNB/UNH/511/711)
        if (detected != InterchangeDialect.UNKNOWN) {
            String trimmed = DialectDetector.skipLeadingCommentsAndWhitespace(sample);
            if (trimmed.startsWith("ISA") || trimmed.startsWith("UNA:") || trimmed.startsWith("UNB+")
                    || trimmed.startsWith("UNH+") || trimmed.startsWith("511") || trimmed.startsWith("711")) {
                return EdiScopeFileType.INSTANCE;
            }
        }
        return null;
    }

    @Override
    public int getDesiredContentPrefixLength() {
        return 256;
    }
}
