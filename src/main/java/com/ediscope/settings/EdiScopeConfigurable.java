package com.ediscope.settings;

import com.ediscope.editor.EdiScopeInlayManager;
import com.ediscope.services.DocumentCacheService;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.ui.EditorNotifications;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;

/**
 * Settings page under Settings | Tools | EDI Scope.
 */
public class EdiScopeConfigurable implements Configurable {
    private JBCheckBox trailingAnnotations;
    private JBCheckBox indentSegmentsInLoop;
    private JSpinner indentSpaces;
    private JBCheckBox headerActions;
    private JBCheckBox loopAnnotations;
    private JBCheckBox hoverDocs;
    private JBCheckBox inlaySegmentNames;
    private JBCheckBox inlayQualifierCodes;
    private JBCheckBox vdaElementIndex;
    private JBCheckBox showToolbarIcons;
    private TextFieldWithBrowseButton externalSchemaDir;
    private JTextArea customSchemasArea;

    @Override
    public @Nls(capitalization = Nls.Capitalization.Title) String getDisplayName() {
        return "EDI Scope";
    }

    @Override
    public @Nullable JComponent createComponent() {
        trailingAnnotations = new JBCheckBox("Show trailing end-of-line segment summaries");
        indentSegmentsInLoop = new JBCheckBox("Indent segments inside loops (visual and Prettify)");
        indentSpaces = new JSpinner(new SpinnerNumberModel(2, 1, 8, 1));
        headerActions = new JBCheckBox("Show top editor action bar (Prettify, Minify, Preview, Export HTML)");
        loopAnnotations = new JBCheckBox("Show loop header annotations");
        hoverDocs = new JBCheckBox("Enable hover documentation for segments and elements");
        inlaySegmentNames = new JBCheckBox("Show segment names as inline inlay hints");
        inlayQualifierCodes = new JBCheckBox("Show qualifier code descriptions as inline inlay hints");
        vdaElementIndex = new JBCheckBox("Show positional element indexes for VDA fixed-width records");
        showToolbarIcons = new JBCheckBox("Show EDI Scope actions in editor popup menu");

        externalSchemaDir = new TextFieldWithBrowseButton();
        externalSchemaDir.addBrowseFolderListener(
                null,
                FileChooserDescriptorFactory.createSingleFolderDescriptor()
                        .withTitle("External Schema Directory")
                        .withDescription("Select a folder containing x12/, edifact/, or vda/ JSON schema files")
        );

        customSchemasArea = new JTextArea(8, 50);
        customSchemasArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel panel = FormBuilder.createFormBuilder()
                .addComponent(trailingAnnotations)
                .addComponent(loopAnnotations)
                .addComponent(headerActions)
                .addComponent(hoverDocs)
                .addComponent(inlaySegmentNames)
                .addComponent(inlayQualifierCodes)
                .addComponent(vdaElementIndex)
                .addComponent(indentSegmentsInLoop)
                .addLabeledComponent("Loop indent spaces:", indentSpaces)
                .addComponent(showToolbarIcons)
                .addSeparator(8)
                .addLabeledComponent("External schema directory:", externalSchemaDir)
                .addLabeledComponentFillVertically("Custom qualifiers / schemas (JSON):", new JBScrollPane(customSchemasArea))
                .getPanel();

        reset();
        return panel;
    }

    @Override
    public boolean isModified() {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        return trailingAnnotations.isSelected() != s.isEnableTrailingAnnotations()
                || indentSegmentsInLoop.isSelected() != s.isIndentSegmentsInLoop()
                || ((Integer) indentSpaces.getValue()) != s.getIndentSpaces()
                || headerActions.isSelected() != s.isEnableHeaderActions()
                || loopAnnotations.isSelected() != s.isEnableLoopAnnotations()
                || hoverDocs.isSelected() != s.isEnableHoverDocs()
                || inlaySegmentNames.isSelected() != s.isInlaySegmentNames()
                || inlayQualifierCodes.isSelected() != s.isInlayQualifierCodes()
                || vdaElementIndex.isSelected() != s.isVdaElementIndexAnnotations()
                || showToolbarIcons.isSelected() != s.isShowEditorToolbarIcons()
                || !externalSchemaDir.getText().trim().equals(s.getExternalSchemaDirectory())
                || !customSchemasArea.getText().trim().equals(s.getCustomSchemasJson().trim());
    }

    @Override
    public void apply() {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        s.setEnableTrailingAnnotations(trailingAnnotations.isSelected());
        s.setIndentSegmentsInLoop(indentSegmentsInLoop.isSelected());
        s.setIndentSpaces((Integer) indentSpaces.getValue());
        s.setEnableHeaderActions(headerActions.isSelected());
        s.setEnableLoopAnnotations(loopAnnotations.isSelected());
        s.setEnableHoverDocs(hoverDocs.isSelected());
        s.setInlaySegmentNames(inlaySegmentNames.isSelected());
        s.setInlayQualifierCodes(inlayQualifierCodes.isSelected());
        s.setVdaElementIndexAnnotations(vdaElementIndex.isSelected());
        s.setShowEditorToolbarIcons(showToolbarIcons.isSelected());
        s.setExternalSchemaDirectory(externalSchemaDir.getText().trim());
        s.setCustomSchemasJson(customSchemasArea.getText().trim().isEmpty() ? "{}" : customSchemasArea.getText().trim());

        DocumentCacheService.invalidateAll();
        EdiScopeInlayManager.refreshAllOpenEditors();
        EditorNotifications.updateAll();
    }

    @Override
    public void reset() {
        EdiScopeSettings s = EdiScopeSettings.getInstance();
        trailingAnnotations.setSelected(s.isEnableTrailingAnnotations());
        indentSegmentsInLoop.setSelected(s.isIndentSegmentsInLoop());
        indentSpaces.setValue(s.getIndentSpaces());
        headerActions.setSelected(s.isEnableHeaderActions());
        loopAnnotations.setSelected(s.isEnableLoopAnnotations());
        hoverDocs.setSelected(s.isEnableHoverDocs());
        inlaySegmentNames.setSelected(s.isInlaySegmentNames());
        inlayQualifierCodes.setSelected(s.isInlayQualifierCodes());
        vdaElementIndex.setSelected(s.isVdaElementIndexAnnotations());
        showToolbarIcons.setSelected(s.isShowEditorToolbarIcons());
        externalSchemaDir.setText(s.getExternalSchemaDirectory());
        customSchemasArea.setText(s.getCustomSchemasJson());
    }
}
