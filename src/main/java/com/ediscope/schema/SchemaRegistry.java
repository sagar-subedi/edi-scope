package com.ediscope.schema;

import com.ediscope.model.InterchangeDialect;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.util.SimpleJson;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central schema lookup with built-in catalogs, user custom qualifier overrides,
 * and optional external JSON schema directory loading.
 */
public class SchemaRegistry {
    public static final String EDIFACT_SERVICE_SCOPE = "_service";

    private static final SchemaRegistry INSTANCE = new SchemaRegistry();

    private final ReleaseCatalog defaultX12 = X12Catalog.createDefault();
    private final ReleaseCatalog defaultEdifact = EdifactCatalog.createDefault();
    private final ReleaseCatalog defaultVda = VdaCatalog.createDefault();
    private final Map<String, ReleaseCatalog> externalCatalogs = new ConcurrentHashMap<>();
    private Map<String, Object> customSchemaConfig = new LinkedHashMap<>();
    private String loadedExternalDir = "";

    private SchemaRegistry() {
    }

    public static SchemaRegistry getInstance() {
        return INSTANCE;
    }

    public ReleaseCatalog getCatalog(InterchangeDialect dialect, String releaseId) {
        String key = dialect.getKey() + ":" + (releaseId != null ? releaseId : "");
        ReleaseCatalog external = externalCatalogs.get(key);
        if (external != null) {
            return external;
        }
        return switch (dialect) {
            case X12 -> defaultX12;
            case EDIFACT -> defaultEdifact;
            case VDA -> defaultVda;
            case UNKNOWN -> null;
        };
    }

    public MessageDescriptor getMessageDescriptor(InterchangeDialect dialect, String releaseId, String code) {
        ReleaseCatalog catalog = getCatalog(dialect, releaseId);
        if (catalog == null) return null;
        MessageDescriptor desc = catalog.getMessage(code);
        if (desc != null) return desc;
        return switch (dialect) {
            case X12 -> defaultX12.getMessage(code);
            case EDIFACT -> defaultEdifact.getMessage(code);
            case VDA -> defaultVda.getMessage(code);
            case UNKNOWN -> null;
        };
    }

    public void updateCustomSchemasJson(String json) {
        if (json == null || json.isBlank()) {
            this.customSchemaConfig = new LinkedHashMap<>();
            return;
        }
        try {
            this.customSchemaConfig = SimpleJson.parseObject(json);
        } catch (IllegalArgumentException ex) {
            // Keep prior valid config if user is mid-edit
        }
    }

    public String getCustomSchemasJson() {
        return SimpleJson.stringify(customSchemaConfig, true);
    }

    @SuppressWarnings("unchecked")
    public String addCustomQualifierCode(
            InterchangeDialect dialect,
            String releaseId,
            String qualifierId,
            String code,
            String description
    ) {
        String dialectKey = dialect.getKey();
        String scope = (releaseId == null || releaseId.isBlank())
                ? (dialect == InterchangeDialect.EDIFACT ? EDIFACT_SERVICE_SCOPE : defaultReleaseFor(dialect))
                : releaseId;

        Map<String, Object> dialectMap = (Map<String, Object>) customSchemaConfig
                .computeIfAbsent(dialectKey, k -> new LinkedHashMap<String, Object>());
        Map<String, Object> scopeMap = (Map<String, Object>) dialectMap
                .computeIfAbsent(scope, k -> new LinkedHashMap<String, Object>());
        Map<String, Object> qualMap = (Map<String, Object>) scopeMap
                .computeIfAbsent("qualifiers", k -> new LinkedHashMap<String, Object>());
        Map<String, Object> codesMap = (Map<String, Object>) qualMap
                .computeIfAbsent(qualifierId, k -> new LinkedHashMap<String, Object>());
        codesMap.put(code, description != null && !description.isBlank() ? description : "<Custom code>");
        return getCustomSchemasJson();
    }

    @SuppressWarnings("unchecked")
    public QualifierTable resolveCustomQualifier(InterchangeDialect dialect, String releaseId, String qualifierId) {
        if (qualifierId == null || customSchemaConfig.isEmpty()) {
            return null;
        }
        Object dialectObj = customSchemaConfig.get(dialect.getKey());
        if (!(dialectObj instanceof Map<?, ?> dialectMap)) {
            return null;
        }
        String scope = (releaseId == null || releaseId.isBlank()) ? defaultReleaseFor(dialect) : releaseId;
        QualifierTable merged = new QualifierTable(qualifierId);
        // Merge base table first so validation retains built-in codes plus custom additions
        ReleaseCatalog base = getCatalog(dialect, releaseId);
        if (base != null && base.getQualifier(qualifierId) != null) {
            base.getQualifier(qualifierId).getEntries().forEach(merged::put);
        }

        boolean foundCustom = false;
        String[] candidateScopes = dialect == InterchangeDialect.EDIFACT
                ? new String[]{EDIFACT_SERVICE_SCOPE, scope, "*"}
                : new String[]{scope, "*"};
        for (String candidate : candidateScopes) {
            Object scopeObj = dialectMap.get(candidate);
            if (scopeObj instanceof Map<?, ?> scopeMap) {
                Object qualsObj = scopeMap.get("qualifiers");
                if (qualsObj instanceof Map<?, ?> qualsMap) {
                    Object codesObj = qualsMap.get(qualifierId);
                    if (codesObj instanceof Map<?, ?> codesMap) {
                        for (Map.Entry<?, ?> entry : ((Map<Object, Object>) codesMap).entrySet()) {
                            merged.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                            foundCustom = true;
                        }
                    }
                }
            }
        }
        return foundCustom ? merged : null;
    }

    /**
     * Loads user-supplied external JSON schema files from {@code dirPath/{x12,edifact,vda}/*.json}.
     */
    public synchronized void loadExternalDirectory(String dirPath) {
        String normalized = dirPath != null ? dirPath.trim() : "";
        if (normalized.equals(loadedExternalDir)) {
            return;
        }
        externalCatalogs.clear();
        loadedExternalDir = normalized;
        if (normalized.isEmpty()) {
            return;
        }
        Path root = Path.of(normalized);
        if (!Files.isDirectory(root)) {
            return;
        }
        for (InterchangeDialect dialect : List.of(InterchangeDialect.X12, InterchangeDialect.EDIFACT, InterchangeDialect.VDA)) {
            Path dialectDir = root.resolve(dialect.getKey());
            if (!Files.isDirectory(dialectDir)) continue;
            try (var stream = Files.list(dialectDir)) {
                stream.filter(p -> p.toString().endsWith(".json")).forEach(p -> loadSingleCatalogFile(dialect, p));
            } catch (IOException ignored) {
                // Skip unreadable directory gracefully
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void loadSingleCatalogFile(InterchangeDialect dialect, Path file) {
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, Object> root = SimpleJson.parseObject(raw);
            String filename = file.getFileName().toString();
            String releaseId = filename.substring(0, filename.length() - 5);
            ReleaseCatalog cat = new ReleaseCatalog(releaseId);

            if (root.get("messages") instanceof Map<?, ?> msgs) {
                for (Map.Entry<?, ?> e : ((Map<Object, Object>) msgs).entrySet()) {
                    if (e.getValue() instanceof Map<?, ?> m) {
                        cat.addMessage(new MessageDescriptor(
                                String.valueOf(e.getKey()),
                                str(m.get("name")),
                                str(m.get("desc"))
                        ));
                    } else {
                        cat.addMessage(new MessageDescriptor(String.valueOf(e.getKey()), str(e.getValue()), ""));
                    }
                }
            }
            if (root.get("qualifiers") instanceof Map<?, ?> quals) {
                for (Map.Entry<?, ?> qe : ((Map<Object, Object>) quals).entrySet()) {
                    QualifierTable table = cat.getOrCreateQualifier(String.valueOf(qe.getKey()));
                    if (qe.getValue() instanceof Map<?, ?> codes) {
                        for (Map.Entry<?, ?> ce : ((Map<Object, Object>) codes).entrySet()) {
                            table.put(String.valueOf(ce.getKey()), str(ce.getValue()));
                        }
                    }
                }
            }
            if (root.get("segments") instanceof Map<?, ?> segs) {
                for (Map.Entry<?, ?> se : ((Map<Object, Object>) segs).entrySet()) {
                    if (!(se.getValue() instanceof Map<?, ?> sMap)) continue;
                    String tag = String.valueOf(se.getKey());
                    int maxOcc = sMap.get("maxOccurs") instanceof Number n ? n.intValue() : Integer.MAX_VALUE;
                    SegmentBlueprint bp = new SegmentBlueprint(tag, str(sMap.get("desc")), str(sMap.get("purpose")), maxOcc);
                    if (sMap.get("elements") instanceof List<?> elems) {
                        int idx = 1;
                        for (Object eo : elems) {
                            if (eo instanceof Map<?, ?> em) {
                                int min = em.get("min") instanceof Number n ? n.intValue() : 0;
                                int max = em.get("max") instanceof Number n ? n.intValue() : 0;
                                Integer fixed = em.get("length") instanceof Number n ? n.intValue() : null;
                                boolean req = Boolean.TRUE.equals(em.get("required"));
                                String id = em.get("id") != null ? str(em.get("id")) : String.format("%02d", idx);
                                bp.addField(new FieldBlueprint(
                                        id,
                                        str(em.get("desc")),
                                        str(em.get("type")),
                                        req,
                                        min,
                                        max,
                                        fixed,
                                        em.get("qualifierRef") != null ? str(em.get("qualifierRef")) : null
                                ));
                            }
                            idx++;
                        }
                    }
                    cat.addSegment(bp);
                }
            }
            externalCatalogs.put(dialect.getKey() + ":" + releaseId, cat);
        } catch (IOException | IllegalArgumentException ignored) {
            // Ignore malformed external schema files
        }
    }

    public static String defaultReleaseFor(InterchangeDialect dialect) {
        return switch (dialect) {
            case X12 -> X12Catalog.DEFAULT_RELEASE;
            case EDIFACT -> EdifactCatalog.DEFAULT_RELEASE;
            case VDA -> VdaCatalog.DEFAULT_RELEASE;
            case UNKNOWN -> "";
        };
    }

    private static String str(Object o) {
        return o != null ? String.valueOf(o) : "";
    }
}
