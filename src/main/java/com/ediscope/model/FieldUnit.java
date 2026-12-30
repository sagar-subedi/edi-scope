package com.ediscope.model;

import com.ediscope.schema.FieldBlueprint;
import com.ediscope.schema.LoopRule.ReleaseCatalog;
import com.ediscope.schema.QualifierTable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single data element, composite container, or component value inside a segment.
 */
public class FieldUnit {
    private final RecordSegment ownerSegment;
    private final FieldKind kind;
    private final int startOffset; // Relative to document start
    private final int endOffset;   // Exclusive, relative to document start
    private final String designator; // e.g., "01", "02", "01-1"
    private final String rawValue;
    private final String unescapedValue;
    private final String separatorPrefix;
    private FieldBlueprint blueprint;
    private final List<FieldUnit> components = new ArrayList<>();
    private QualifierTable resolvedQualifierTable;
    private String resolvedQualifierDescription;

    public FieldUnit(
            RecordSegment ownerSegment,
            FieldKind kind,
            int startOffset,
            int endOffset,
            String designator,
            String rawValue,
            String unescapedValue,
            String separatorPrefix
    ) {
        this.ownerSegment = ownerSegment;
        this.kind = kind;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.designator = designator;
        this.rawValue = rawValue != null ? rawValue : "";
        this.unescapedValue = unescapedValue != null ? unescapedValue : this.rawValue;
        this.separatorPrefix = separatorPrefix != null ? separatorPrefix : "";
    }

    public RecordSegment getOwnerSegment() {
        return ownerSegment;
    }

    public FieldKind getKind() {
        return kind;
    }

    public int getStartOffset() {
        return startOffset;
    }

    public int getEndOffset() {
        return endOffset;
    }

    public String getDesignator() {
        return designator;
    }

    public String getQualifiedId() {
        return ownerSegment.getTag() + designator;
    }

    public String getRawValue() {
        return rawValue;
    }

    public String getUnescapedValue() {
        return unescapedValue;
    }

    public String getSeparatorPrefix() {
        return separatorPrefix;
    }

    public FieldBlueprint getBlueprint() {
        return blueprint;
    }

    public void setBlueprint(FieldBlueprint blueprint) {
        this.blueprint = blueprint;
    }

    public List<FieldUnit> getComponents() {
        return Collections.unmodifiableList(components);
    }

    public void addComponent(FieldUnit component) {
        components.add(component);
    }

    public boolean isComposite() {
        return kind == FieldKind.COMPOSITE && !components.isEmpty();
    }

    public QualifierTable getResolvedQualifierTable() {
        return resolvedQualifierTable;
    }

    public void setResolvedQualifierTable(QualifierTable table) {
        this.resolvedQualifierTable = table;
    }

    public String getResolvedQualifierDescription() {
        return resolvedQualifierDescription;
    }

    public void setResolvedQualifierDescription(String desc) {
        this.resolvedQualifierDescription = desc;
    }

    public void resolveQualifier(ReleaseCatalog catalog, QualifierTable customOverride) {
        if (blueprint == null) {
            return;
        }
        String val = unescapedValue.trim();
        if (customOverride != null) {
            this.resolvedQualifierTable = customOverride;
            if (!val.isEmpty()) {
                this.resolvedQualifierDescription = customOverride.lookup(val);
            }
            if (this.resolvedQualifierDescription != null) {
                return;
            }
        }
        if (blueprint.getInlineCodes().containsKey(val)) {
            this.resolvedQualifierDescription = blueprint.getInlineCodes().get(val);
            return;
        }
        if (catalog != null && blueprint.getQualifierRef() != null) {
            QualifierTable table = catalog.getQualifier(blueprint.getQualifierRef());
            if (table != null) {
                if (this.resolvedQualifierTable == null) {
                    this.resolvedQualifierTable = table;
                }
                if (!val.isEmpty()) {
                    String desc = table.lookup(val);
                    if (desc != null) {
                        this.resolvedQualifierDescription = desc;
                    }
                }
            }
        }
    }

    public boolean containsOffset(int offset) {
        return offset >= startOffset && offset <= endOffset;
    }

    public List<ValidationIssue> collectIssues(InterchangeDialect dialect, String release, boolean ignoreRequired) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (isComposite()) {
            for (FieldUnit component : components) {
                issues.addAll(component.collectIssues(dialect, release, ignoreRequired));
            }
            return issues;
        }
        if (blueprint == null) {
            return issues;
        }

        boolean isFixedPadded = dialect == InterchangeDialect.VDA
                || (dialect == InterchangeDialect.X12 && "ISA".equals(ownerSegment.getTag()))
                || (dialect == InterchangeDialect.EDIFACT && "UNA".equals(ownerSegment.getTag()));
        String trimmed = unescapedValue.trim();
        if (isFixedPadded ? unescapedValue.isEmpty() : trimmed.isEmpty()) {
            if (!ignoreRequired && blueprint.isRequired()) {
                issues.add(new ValidationIssue(
                        IssueCategory.MISSING_REQUIRED,
                        IssueSeverity.ERROR,
                        "Required field " + getQualifiedId() + " (" + blueprint.getDescription() + ") is empty",
                        startOffset,
                        Math.max(startOffset + 1, endOffset),
                        ownerSegment,
                        this,
                        null
                ));
            }
            return issues;
        }

        int len = isFixedPadded ? unescapedValue.length() : trimmed.length();
        if (blueprint.getMaxLength() > 0 && len > blueprint.getMaxLength()) {
            issues.add(new ValidationIssue(
                    IssueCategory.EXCEEDS_MAX_LENGTH,
                    IssueSeverity.ERROR,
                    "Field " + getQualifiedId() + " length " + len + " exceeds maximum " + blueprint.getMaxLength(),
                    startOffset,
                    Math.max(startOffset + 1, endOffset),
                    ownerSegment,
                    this,
                    null
            ));
        }
        if (!ignoreRequired && blueprint.getMinLength() > 0 && len < blueprint.getMinLength()) {
            issues.add(new ValidationIssue(
                    IssueCategory.BELOW_MIN_LENGTH,
                    IssueSeverity.WARNING,
                    "Field " + getQualifiedId() + " length " + len + " is below minimum " + blueprint.getMinLength(),
                    startOffset,
                    Math.max(startOffset + 1, endOffset),
                    ownerSegment,
                    this,
                    null
            ));
        }

        if (blueprint.isNumeric() && !trimmed.matches("^-?\\d+(\\.\\d+)?$")) {
            issues.add(new ValidationIssue(
                    IssueCategory.INVALID_FORMAT,
                    IssueSeverity.ERROR,
                    "Field " + getQualifiedId() + " expects numeric value, found '" + trimmed + "'",
                    startOffset,
                    Math.max(startOffset + 1, endOffset),
                    ownerSegment,
                    this,
                    null
            ));
        }

        boolean hasQualifierDef = !blueprint.getInlineCodes().isEmpty()
                || (resolvedQualifierTable != null && !resolvedQualifierTable.isEmpty());
        if (hasQualifierDef && resolvedQualifierDescription == null) {
            String qualId = blueprint.getQualifierRef() != null ? blueprint.getQualifierRef() : getQualifiedId();
            issues.add(new ValidationIssue(
                    IssueCategory.UNKNOWN_QUALIFIER,
                    IssueSeverity.WARNING,
                    "Code '" + trimmed + "' is not defined for qualifier '" + qualId + "' (" + blueprint.getDescription() + ")",
                    startOffset,
                    Math.max(startOffset + 1, endOffset),
                    ownerSegment,
                    this,
                    new ValidationIssue.QualifierContext(dialect, release != null ? release : "", qualId, trimmed)
            ));
        }

        return issues;
    }

    public String getSemanticKind() {
        if (blueprint != null) {
            if (blueprint.isQualifier()) return "QUALIFIER";
            if (blueprint.isNumeric()) return "NUMBER";
            if (blueprint.isDateOrTime()) return "DATETIME";
        }
        return "TEXT";
    }
}
