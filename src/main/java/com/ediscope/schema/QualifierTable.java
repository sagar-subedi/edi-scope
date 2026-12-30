package com.ediscope.schema;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Code-to-description lookup table for an EDI qualifier or code list.
 */
public class QualifierTable {
    private final String id;
    private final Map<String, String> entries = new LinkedHashMap<>();

    public QualifierTable(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void put(String code, String description) {
        if (code != null && !code.isEmpty()) {
            entries.put(code, description != null ? description : "");
        }
    }

    public String lookup(String code) {
        return code != null ? entries.get(code) : null;
    }

    public boolean contains(String code) {
        return code != null && entries.containsKey(code);
    }

    public Map<String, String> getEntries() {
        return Collections.unmodifiableMap(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
