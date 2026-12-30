package com.ediscope.model;

/**
 * Delimiter characters active for a parsed interchange.
 */
public class DelimiterSet {
    private String segmentTerminator;
    private String fieldSeparator;
    private String componentSeparator;
    private String repetitionSeparator;
    private String releaseCharacter;

    public DelimiterSet() {
    }

    public DelimiterSet(
            String segmentTerminator,
            String fieldSeparator,
            String componentSeparator,
            String repetitionSeparator,
            String releaseCharacter
    ) {
        this.segmentTerminator = segmentTerminator;
        this.fieldSeparator = fieldSeparator;
        this.componentSeparator = componentSeparator;
        this.repetitionSeparator = repetitionSeparator;
        this.releaseCharacter = releaseCharacter;
    }

    public static DelimiterSet x12Defaults() {
        return new DelimiterSet("~", "*", ":", "^", null);
    }

    public static DelimiterSet edifactDefaults() {
        return new DelimiterSet("'", "+", ":", "*", "?");
    }

    public static DelimiterSet vdaDefaults(String lineEnding) {
        return new DelimiterSet(lineEnding != null ? lineEnding : "\n", "", "", "", null);
    }

    public String getSegmentTerminator() {
        return segmentTerminator;
    }

    public void setSegmentTerminator(String segmentTerminator) {
        this.segmentTerminator = segmentTerminator;
    }

    public String getFieldSeparator() {
        return fieldSeparator;
    }

    public void setFieldSeparator(String fieldSeparator) {
        this.fieldSeparator = fieldSeparator;
    }

    public String getComponentSeparator() {
        return componentSeparator;
    }

    public void setComponentSeparator(String componentSeparator) {
        this.componentSeparator = componentSeparator;
    }

    public String getRepetitionSeparator() {
        return repetitionSeparator;
    }

    public void setRepetitionSeparator(String repetitionSeparator) {
        this.repetitionSeparator = repetitionSeparator;
    }

    public String getReleaseCharacter() {
        return releaseCharacter;
    }

    public void setReleaseCharacter(String releaseCharacter) {
        this.releaseCharacter = releaseCharacter;
    }

    public DelimiterSet copy() {
        return new DelimiterSet(segmentTerminator, fieldSeparator, componentSeparator, repetitionSeparator, releaseCharacter);
    }
}
