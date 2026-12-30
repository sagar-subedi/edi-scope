package com.ediscope.schema;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Schema metadata for a single data field or composite component.
 */
public class FieldBlueprint {
    private final String id;
    private final String description;
    private final String dataType;
    private final boolean required;
    private final int minLength;
    private final int maxLength;
    private final Integer fixedLength; // Used primarily for VDA fixed-width records
    private final String qualifierRef;
    private final List<FieldBlueprint> components = new ArrayList<>();
    private final Map<String, String> inlineCodes = new LinkedHashMap<>();

    public FieldBlueprint(
            String id,
            String description,
            String dataType,
            boolean required,
            int minLength,
            int maxLength,
            Integer fixedLength,
            String qualifierRef
    ) {
        this.id = id;
        this.description = description != null ? description : "";
        this.dataType = dataType != null ? dataType : "";
        this.required = required;
        this.minLength = minLength;
        this.maxLength = maxLength;
        this.fixedLength = fixedLength;
        this.qualifierRef = qualifierRef;
    }

    public static FieldBlueprint simple(String id, String desc, String type, boolean required, int min, int max) {
        return new FieldBlueprint(id, desc, type, required, min, max, null, null);
    }

    public static FieldBlueprint qualifier(String id, String desc, boolean required, int min, int max, String qualifierRef) {
        return new FieldBlueprint(id, desc, "ID", required, min, max, null, qualifierRef);
    }

    public static FieldBlueprint fixed(String id, String desc, String type, int length) {
        return new FieldBlueprint(id, desc, type, false, 0, length, length, null);
    }

    public static FieldBlueprint composite(String id, String desc, boolean required, List<FieldBlueprint> comps) {
        FieldBlueprint bp = new FieldBlueprint(id, desc, "COMP", required, 0, 0, null, null);
        if (comps != null) {
            bp.components.addAll(comps);
        }
        return bp;
    }

    public FieldBlueprint withCode(String code, String desc) {
        inlineCodes.put(code, desc);
        return this;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getDataType() {
        return dataType;
    }

    public boolean isRequired() {
        return required;
    }

    public int getMinLength() {
        return minLength;
    }

    public int getMaxLength() {
        return maxLength;
    }

    public Integer getFixedLength() {
        return fixedLength;
    }

    public String getQualifierRef() {
        return qualifierRef;
    }

    public List<FieldBlueprint> getComponents() {
        return Collections.unmodifiableList(components);
    }

    public boolean isComposite() {
        return !components.isEmpty();
    }

    public Map<String, String> getInlineCodes() {
        return Collections.unmodifiableMap(inlineCodes);
    }

    public boolean isQualifier() {
        return "ID".equalsIgnoreCase(dataType) || qualifierRef != null || !inlineCodes.isEmpty();
    }

    public boolean isNumeric() {
        return dataType != null && (dataType.equalsIgnoreCase("N")
                || dataType.toUpperCase().startsWith("N") && dataType.length() <= 2
                || dataType.equalsIgnoreCase("R"));
    }

    public boolean isDateOrTime() {
        return "DT".equalsIgnoreCase(dataType) || "TM".equalsIgnoreCase(dataType) || "DATE".equalsIgnoreCase(dataType);
    }
}
