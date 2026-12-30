package com.ediscope.services;

import com.ediscope.model.ParsedTransmission;
import com.ediscope.parser.ParserFacade;
import com.ediscope.settings.EdiScopeSettings;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Caches {@link ParsedTransmission} instances keyed by document modification stamp and settings revision.
 */
public final class DocumentCacheService {
    private record CacheEntry(long docStamp, long settingsRevision, ParsedTransmission transmission) {
    }

    private static final Map<Document, CacheEntry> CACHE = new WeakHashMap<>();
    private static final ParserFacade PARSER = new ParserFacade();

    private DocumentCacheService() {
    }

    public static ParsedTransmission getParsed(Document document, String fileName) {
        if (document == null) {
            return PARSER.parse("");
        }
        EdiScopeSettings settings = safeSettings();
        long rev = settings != null ? settings.getRevision() : 0L;
        if (settings != null) {
            settings.syncToRegistry();
        }
        long stamp = document.getModificationStamp();

        synchronized (CACHE) {
            CacheEntry existing = CACHE.get(document);
            if (existing != null && existing.docStamp == stamp && existing.settingsRevision == rev) {
                return existing.transmission;
            }
        }

        ParsedTransmission parsed = PARSER.parse(document.getText(), fileName);
        synchronized (CACHE) {
            CACHE.put(document, new CacheEntry(stamp, rev, parsed));
        }
        return parsed;
    }

    public static ParsedTransmission getParsed(Document document) {
        VirtualFile vf = document != null ? FileDocumentManager.getInstance().getFile(document) : null;
        return getParsed(document, vf != null ? vf.getName() : null);
    }

    public static ParsedTransmission getParsed(PsiFile file) {
        if (file == null) return PARSER.parse("");
        Document doc = file.getViewProvider().getDocument();
        if (doc != null) {
            return getParsed(doc, file.getName());
        }
        return PARSER.parse(file.getText(), file.getName());
    }

    public static void invalidateAll() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    private static EdiScopeSettings safeSettings() {
        try {
            return EdiScopeSettings.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
