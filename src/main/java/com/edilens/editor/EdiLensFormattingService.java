package com.edilens.editor;

import com.edilens.lang.EdiLensFile;
import com.edilens.model.InterchangeDialect;
import com.edilens.model.ParsedTransmission;
import com.edilens.parser.TransmissionFormatter;
import com.edilens.services.DocumentCacheService;
import com.edilens.settings.EdiLensSettings;
import com.intellij.formatting.service.AsyncDocumentFormattingService;
import com.intellij.formatting.service.AsyncFormattingRequest;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Integrates EDI Lens Prettify formatting with IntelliJ's built-in Reformat Code action ({@code Ctrl+Alt+L}).
 */
public class EdiLensFormattingService extends AsyncDocumentFormattingService {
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
                EdiLensSettings settings = EdiLensSettings.getInstance();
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
        return "EDI Lens";
    }

    @Override
    protected @NotNull String getName() {
        return "EDI Lens Formatter";
    }

    @Override
    public @NotNull Set<Feature> getFeatures() {
        return Set.of();
    }

    @Override
    public boolean canFormat(@NotNull PsiFile file) {
        return file instanceof EdiLensFile;
    }
}
