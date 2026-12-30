package com.ediscope.ui;

import com.ediscope.model.ParsedTransmission;
import com.ediscope.services.DocumentCacheService;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.util.Disposer;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.jcef.JBCefApp;
import com.intellij.ui.jcef.JBCefBrowser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Interactive preview dialog displaying a rendered HTML breakdown of an EDI transmission.
 * Uses JetBrains JCEF browser when available, with a Swing fallback.
 */
public class EdiScopePreviewDialog extends DialogWrapper {
    private final Project project;
    private final String fileName;
    private ParsedTransmission transmission;
    private final Document document;
    private JBCefBrowser cefBrowser;
    private JEditorPane fallbackPane;

    public EdiScopePreviewDialog(Project project, String fileName, ParsedTransmission transmission, @Nullable Document document) {
        super(project, true);
        this.project = project;
        this.fileName = fileName;
        this.transmission = transmission;
        this.document = document;
        setTitle("EDI Scope Preview — " + (fileName != null ? fileName : "Document"));
        setModal(false);
        init();
    }

    public static void open(Project project, String fileName, ParsedTransmission transmission, @Nullable Document document) {
        new EdiScopePreviewDialog(project, fileName, transmission, document).show();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setPreferredSize(new Dimension(980, 680));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> reloadPreview());
        JButton exportBtn = new JButton("Export as HTML");
        exportBtn.addActionListener(e -> ExportHtmlHelper.exportWithChooser(project, fileName, transmission));
        JButton openBrowserBtn = new JButton("Open in System Browser");
        openBrowserBtn.addActionListener(e -> openInExternalBrowser());

        toolbar.add(refreshBtn);
        toolbar.add(exportBtn);
        toolbar.add(openBrowserBtn);
        root.add(toolbar, BorderLayout.NORTH);

        String html = PreviewHtmlRenderer.render(fileName, transmission);
        if (isJcefSupported()) {
            cefBrowser = new JBCefBrowser();
            cefBrowser.loadHTML(html);
            Disposer.register(getDisposable(), cefBrowser);
            root.add(cefBrowser.getComponent(), BorderLayout.CENTER);
        } else {
            fallbackPane = new JEditorPane("text/html", html);
            fallbackPane.setEditable(false);
            fallbackPane.setCaretPosition(0);
            root.add(new JBScrollPane(fallbackPane), BorderLayout.CENTER);
        }
        return root;
    }

    private void reloadPreview() {
        if (document != null) {
            this.transmission = DocumentCacheService.getParsed(document, fileName);
        }
        String html = PreviewHtmlRenderer.render(fileName, transmission);
        if (cefBrowser != null) {
            cefBrowser.loadHTML(html);
        } else if (fallbackPane != null) {
            fallbackPane.setText(html);
            fallbackPane.setCaretPosition(0);
        }
    }

    private void openInExternalBrowser() {
        try {
            Path temp = Files.createTempFile("edi-scope-preview-", ".html");
            Files.writeString(temp, PreviewHtmlRenderer.render(fileName, transmission), StandardCharsets.UTF_8);
            BrowserUtil.browse(temp.toUri());
        } catch (IOException ignored) {
            // Ignored
        }
    }

    private static boolean isJcefSupported() {
        try {
            return JBCefApp.isSupported();
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    protected Action @NotNull [] createActions() {
        return new Action[]{getCancelAction()};
    }
}
