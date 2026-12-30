package com.ediscope.editor;

import com.ediscope.lang.EdiScopeFile;
import com.ediscope.model.InterchangeDialect;
import com.ediscope.model.ParsedTransmission;
import com.ediscope.parser.TransmissionFormatter;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.formatting.service.AsyncDocumentFormattingService;
import com.intellij.formatting.service.AsyncFormattingRequest;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Integrates EDI Scope Prettify formatting with IntelliJ's built-in Reformat Code action ({@code Ctrl+Alt+L}).
 */
public class EdiScopeFormattingService extends AsyncDocumentFormattingService {
    @Override
    protected @Nullable FormattingTask createFormattingTask(@NotNull AsyncFormattingRequest formattingRequest) {
        return new FormattingTask() {
            @Override
            public void run() {
                String text = formattingRequest.getDocumentText();
                ParsedTransmission parsed = DocumentCacheService.getParsed(formattingRequest.getContext().getContainingFile());
                if (parsed == null || parsed.getDialect() == InterchangeDialect.UNKNOWN) {
                    formattingRequest.onTextReady(text);
                    return;
                }
                EdiScopeSettings settings = EdiScopeSettings.getInstance();
                String formatted = TransmissionFormatter.prettify(
                        parsed,
                        settings.isIndentSegmentsInLoop(),
                        settings.getIndentSpaces()
                );
                formattingRequest.onTextReady(formatted);
            }

            @Override
            public boolean cancel() {
                return false;
            }
        };
    }

    @Override
    protected @NotNull String getNotificationGroupId() {
        return "EDI Scope";
    }

    @Override
    protected @NotNull String getName() {
        return "EDI Scope Formatter";
    }

    @Override
    public @NotNull Set<Feature> getFeatures() {
        return Set.of();
    }

    @Override
    public boolean canFormat(@NotNull PsiFile file) {
        return file instanceof EdiScopeFile;
    }
}
