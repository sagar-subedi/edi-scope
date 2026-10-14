package com.edilens.lang;

import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighter;
import com.intellij.openapi.options.colors.AttributesDescriptor;
import com.intellij.openapi.options.colors.ColorDescriptor;
import com.intellij.openapi.options.colors.ColorSettingsPage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.Map;

/**
 * Exposes EDI Lens color customizations under Settings | Editor | Color Scheme | EDI Lens.
 */
public class EdiLensColorSettingsPage implements ColorSettingsPage {
    private static final AttributesDescriptor[] DESCRIPTORS = new AttributesDescriptor[]{
            new AttributesDescriptor("Segment tag", EdiLensSyntaxHighlighter.SEGMENT_TAG),
            new AttributesDescriptor("Field / component separator", EdiLensSyntaxHighlighter.SEPARATOR),
            new AttributesDescriptor("Segment terminator", EdiLensSyntaxHighlighter.TERMINATOR),
            new AttributesDescriptor("Comment", EdiLensSyntaxHighlighter.COMMENT),
            new AttributesDescriptor("Qualifier / code value", EdiLensSyntaxHighlighter.QUALIFIER),
            new AttributesDescriptor("Date / time value", EdiLensSyntaxHighlighter.DATETIME),
            new AttributesDescriptor("Numeric value", EdiLensSyntaxHighlighter.NUMBER),
            new AttributesDescriptor("Text / identifier value", EdiLensSyntaxHighlighter.VALUE),
    };

    private static final Map<String, TextAttributesKey> ADDITIONAL_TAGS = Map.of(
            "qual", EdiLensSyntaxHighlighter.QUALIFIER,
            "dt", EdiLensSyntaxHighlighter.DATETIME
    );

    @Override
    public @Nullable Icon getIcon() {
        return EdiLensIcons.FILE;
    }

    @Override
    public @NotNull SyntaxHighlighter getHighlighter() {
        return new EdiLensSyntaxHighlighter();
    }

    @Override
    public @NotNull String getDemoText() {
        return """
                // Sample X12 Purchase Order
                ISA*00*          *00*          *ZZ*SENDERID       *ZZ*RECEIVERID     *<dt>260101</dt>*1200*U*00401*000000001*0*P*:~
                GS*<qual>PO</qual>*SENDERID*RECEIVERID*<dt>20260101</dt>*1200*1*X*004010~
                ST*850*0001~
                BEG*<qual>00</qual>*<qual>SA</qual>*PO-100200**<dt>20260101</dt>~
                PO1*1*10*<qual>EA</qual>*24.50**<qual>VP</qual>*ITEM-42~
                CTT*1~
                SE*4*0001~
                GE*1*1~
                IEA*1*000000001~
                """;
    }

    @Override
    public @Nullable Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
        return ADDITIONAL_TAGS;
    }

    @Override
    public AttributesDescriptor @NotNull [] getAttributeDescriptors() {
        return DESCRIPTORS;
    }

    @Override
    public ColorDescriptor @NotNull [] getColorDescriptors() {
        return ColorDescriptor.EMPTY_ARRAY;
    }

    @Override
    public @NotNull String getDisplayName() {
        return "EDI Lens";
    }
}
