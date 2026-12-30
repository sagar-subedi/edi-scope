package com.ediscope.model;

/**
 * Aggregate overview metrics displayed in the interactive preview header and exported HTML.
 */
public record TransmissionSummary(
        String title,
        InterchangeDialect dialect,
        String release,
        String sender,
        String receiver,
        String controlNumber,
        int envelopeCount,
        int groupCount,
        int transactionCount,
        int segmentCount,
        int fieldCount,
        int issueCount
) {
}
