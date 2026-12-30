package com.ediscope.settings;

import com.ediscope.schema.SchemaRegistry;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Application-wide persistent settings for EDI Scope.
 */
@Service(Service.Level.APP)
@State(name = "EdiScopeSettings", storages = @Storage("ediScope.xml"))
public final class EdiScopeSettings implements PersistentStateComponent<EdiScopeSettings.State> {
    public static class State {
        public boolean enableTrailingAnnotations = true;
        public boolean indentSegmentsInLoop = true;
        public int indentSpaces = 2;
        public boolean enableHeaderActions = true;
        public boolean enableLoopAnnotations = true;
        public boolean enableHoverDocs = true;
        public boolean inlaySegmentNames = false;
        public boolean inlayQualifierCodes = false;
        public boolean vdaElementIndexAnnotations = true;
        public boolean showEditorToolbarIcons = true;
        public String externalSchemaDirectory = "";
        public String customSchemasJson = "{}";
    }

    private State state = new State();
    private long revision = 0;

    public static EdiScopeSettings getInstance() {
        return ApplicationManager.getApplication().getService(EdiScopeSettings.class);
    }

    @Override
    public @Nullable State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State loaded) {
        this.state = loaded;
        syncToRegistry();
        revision++;
    }

    public void syncToRegistry() {
        SchemaRegistry registry = SchemaRegistry.getInstance();
        registry.updateCustomSchemasJson(state.customSchemasJson);
        registry.loadExternalDirectory(state.externalSchemaDirectory);
    }

    public long getRevision() {
        return revision;
    }

    public void bumpRevision() {
        syncToRegistry();
        revision++;
    }

    public boolean isEnableTrailingAnnotations() {
        return state.enableTrailingAnnotations;
    }

    public void setEnableTrailingAnnotations(boolean value) {
        state.enableTrailingAnnotations = value;
        bumpRevision();
    }

    public boolean isIndentSegmentsInLoop() {
        return state.indentSegmentsInLoop;
    }

    public void setIndentSegmentsInLoop(boolean value) {
        state.indentSegmentsInLoop = value;
        bumpRevision();
    }

    public int getIndentSpaces() {
        return Math.max(1, Math.min(8, state.indentSpaces));
    }

    public void setIndentSpaces(int spaces) {
        state.indentSpaces = Math.max(1, Math.min(8, spaces));
        bumpRevision();
    }

    public boolean isEnableHeaderActions() {
        return state.enableHeaderActions;
    }

    public void setEnableHeaderActions(boolean value) {
        state.enableHeaderActions = value;
        bumpRevision();
    }

    public boolean isEnableLoopAnnotations() {
        return state.enableLoopAnnotations;
    }

    public void setEnableLoopAnnotations(boolean value) {
        state.enableLoopAnnotations = value;
        bumpRevision();
    }

    public boolean isEnableHoverDocs() {
        return state.enableHoverDocs;
    }

    public void setEnableHoverDocs(boolean value) {
        state.enableHoverDocs = value;
        bumpRevision();
    }

    public boolean isInlaySegmentNames() {
        return state.inlaySegmentNames;
    }

    public void setInlaySegmentNames(boolean value) {
        state.inlaySegmentNames = value;
        bumpRevision();
    }

    public boolean isInlayQualifierCodes() {
        return state.inlayQualifierCodes;
    }

    public void setInlayQualifierCodes(boolean value) {
        state.inlayQualifierCodes = value;
        bumpRevision();
    }

    public boolean isVdaElementIndexAnnotations() {
        return state.vdaElementIndexAnnotations;
    }

    public void setVdaElementIndexAnnotations(boolean value) {
        state.vdaElementIndexAnnotations = value;
        bumpRevision();
    }

    public boolean isShowEditorToolbarIcons() {
        return state.showEditorToolbarIcons;
    }

    public void setShowEditorToolbarIcons(boolean value) {
        state.showEditorToolbarIcons = value;
        bumpRevision();
    }

    public String getExternalSchemaDirectory() {
        return state.externalSchemaDirectory != null ? state.externalSchemaDirectory : "";
    }

    public void setExternalSchemaDirectory(String dir) {
        state.externalSchemaDirectory = dir != null ? dir.trim() : "";
        bumpRevision();
    }

    public String getCustomSchemasJson() {
        return state.customSchemasJson != null ? state.customSchemasJson : "{}";
    }

    public void setCustomSchemasJson(String json) {
        state.customSchemasJson = json != null ? json : "{}";
        bumpRevision();
    }
}
