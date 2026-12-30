package com.ediscope.schema;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Schema metadata for an EDI segment or fixed-width record.
 */
public class SegmentBlueprint {
    private final String tag;
    private final String description;
    private final String purpose;
    private final int maxOccurrences;
    private final List<FieldBlueprint> fields = new ArrayList<>();

    public SegmentBlueprint(String tag, String description, String purpose, int maxOccurrences) {
        this.tag = tag;
        this.description = description != null ? description : "";
        this.purpose = purpose != null ? purpose : "";
        this.maxOccurrences = maxOccurrences > 0 ? maxOccurrences : Integer.MAX_VALUE;
    }

    public SegmentBlueprint addField(FieldBlueprint field) {
        fields.add(field);
        return this;
    }

    public String getTag() {
        return tag;
    }

    public String getDescription() {
        return description;
    }

    public String getPurpose() {
        return purpose;
    }

    public int getMaxOccurrences() {
        return maxOccurrences;
    }

    public List<FieldBlueprint> getFields() {
        return Collections.unmodifiableList(fields);
    }

    public FieldBlueprint getField(int oneBasedIndex) {
        int idx = oneBasedIndex - 1;
        if (idx >= 0 && idx < fields.size()) {
            return fields.get(idx);
        }
        return null;
    }
}
