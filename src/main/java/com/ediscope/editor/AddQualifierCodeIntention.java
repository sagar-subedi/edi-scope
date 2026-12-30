package com.ediscope.editor;

import com.ediscope.model.InterchangeDialect;
import com.ediscope.model.ValidationIssue;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.services.DocumentCacheService;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer;
import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import com.intellij.util.IncorrectOperationException;
import org.jetbrains.annotations.NotNull;

/**
 * Quick-fix intention that registers an unknown qualifier code in EDI Scope custom schema settings.
 */
public class AddQualifierCodeIntention implements IntentionAction {
    private final ValidationIssue.QualifierContext ctx;

    public AddQualifierCodeIntention(ValidationIssue.QualifierContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public @NotNull String getText() {
        return "Add code '" + ctx.codeValue() + "' to qualifier '" + ctx.qualifierId() + "'";
    }

    @Override
    public @NotNull String getFamilyName() {
        return "EDI Scope custom qualifiers";
    }

    @Override
    public boolean isAvailable(@NotNull Project project, Editor editor, PsiFile file) {
        return ctx != null && ctx.codeValue() != null && !ctx.codeValue().isEmpty();
    }

    @Override
    public void invoke(@NotNull Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
        InterchangeDialect dialect = ctx.dialect();
        String updated = SchemaRegistry.getInstance().addCustomQualifierCode(
                dialect,
                ctx.release(),
                ctx.qualifierId(),
                ctx.codeValue(),
                "<Custom code>"
        );
        EdiScopeSettings.getInstance().setCustomSchemasJson(updated);
        DocumentCacheService.invalidateAll();
        EdiScopeInlayManager.refreshAllOpenEditors();
        DaemonCodeAnalyzer.getInstance(project).restart(file);
    }

    @Override
    public boolean startInWriteAction() {
        return false;
    }
}
