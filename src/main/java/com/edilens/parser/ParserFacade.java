package com.edilens.parser;

import com.edilens.model.DelimiterSet;
import com.edilens.model.InterchangeDialect;
import com.edilens.model.ParsedTransmission;
import com.edilens.schema.SchemaRegistry;

/**
 * Convenience entry point for detecting dialect and parsing any supported EDI payload.
 */
public final class ParserFacade {
    private final SchemaRegistry schemaRegistry;

    public ParserFacade() {
        this(SchemaRegistry.getInstance());
    }

    public ParserFacade(SchemaRegistry schemaRegistry) {
        this.schemaRegistry = schemaRegistry;
    }

    public ParsedTransmission parse(String content) {
        return parse(content, null);
    }

    public ParsedTransmission parse(String content, String fileName) {
        InterchangeDialect dialect = DialectDetector.detect(content, fileName);
        return parseAs(content, dialect);
    }

    public ParsedTransmission parseAs(String content, InterchangeDialect dialect) {
        return switch (dialect) {
            case X12 -> new X12DialectParser(schemaRegistry).parse(content);
            case EDIFACT -> new EdifactDialectParser(schemaRegistry).parse(content);
            case VDA -> new VdaDialectParser(schemaRegistry).parse(content);
            case UNKNOWN -> {
                ParsedTransmission empty = new ParsedTransmission(InterchangeDialect.UNKNOWN, new DelimiterSet(), null);
                empty.setSourceText(content != null ? content : "");
                yield empty;
            }
        };
    }
}
