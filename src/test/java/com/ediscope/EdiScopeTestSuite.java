package com.ediscope;

import com.ediscope.model.*;
import com.ediscope.parser.*;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.ui.PreviewHtmlRenderer;
import com.ediscope.util.SimpleJson;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test suite verifying core EDI Scope parsing, validation, formatting, schemas, JSON, and HTML export.
 */
public class EdiScopeTestSuite {
    private static final String SAMPLE_X12_850 = ""
            + "// Sample purchase order\n"
            + "ISA*00*          *00*          *ZZ*ACMEBUYER      *ZZ*BESTSUPPLIER   *260115*0930*U*00401*000000123*0*P*:~\n"
            + "GS*PO*ACMEBUYER*BESTSUPPLIER*20260115*0930*1*X*004010~\n"
            + "ST*850*0001~\n"
            + "BEG*00*SA*PO-2026-01**20260115~\n"
            + "REF*DP*042~\n"
            + "N1*BT*ACME Corp*92*1001~\n"
            + "N3*123 Market St~\n"
            + "N4*Austin*TX*78701*US~\n"
            + "PO1*1*12*EA*19.99**VP*WIDGET-1~\n"
            + "PID*F****Blue Widget~\n"
            + "CTT*1~\n"
            + "SE*10*0001~\n"
            + "GE*1*1~\n"
            + "IEA*1*000000123~\n";

    private static final String SAMPLE_EDIFACT_ORDERS = ""
            + "UNA:+.? '"
            + "UNB+UNOC:3+BUYER1:14+SELLER1:14+260115:0930+CTRL001'"
            + "UNH+1+ORDERS:D:96A:UN'"
            + "BGM+220+ORD-9988+9'"
            + "DTM+137:20260115:102'"
            + "NAD+BY+4012345000009::9++Acme?+Co'"
            + "LIN+1++4012345123456:EN'"
            + "QTY+21:25:PCE'"
            + "PRI+AAA:12.50'"
            + "UNT+8+1'"
            + "UNZ+1+CTRL001'";

    @Test
    void testX12ParseAndLoopsAndSummary() {
        ParsedTransmission parsed = new ParserFacade().parse(SAMPLE_X12_850, "po.x12");
        assertEquals(InterchangeDialect.X12, parsed.getDialect());
        assertEquals(1, parsed.getEnvelopes().size());
        TransmissionEnvelope env = parsed.getEnvelopes().get(0);
        assertEquals("ACMEBUYER", env.getSenderId());
        assertEquals("BESTSUPPLIER", env.getReceiverId());
        assertEquals("000000123", env.getId());

        TransactionRecord tx = env.getGroups().get(0).getTransactions().get(0);
        assertEquals("850", tx.getMessageCode());
        assertNotNull(tx.getMessageDescriptor());
        assertEquals("Purchase Order", tx.getMessageDescriptor().name());

        // Check loops created for N1 and PO1
        long loopCount = tx.getSegments().stream().filter(RecordSegment::isLoop).count();
        assertTrue(loopCount >= 2, "Expected N1Loop and PO1Loop containers, got " + loopCount);

        // Leading comment captured on ISA
        assertEquals(1, env.getStartSegment().getLeadingComments().size());

        // Qualifier resolution
        RecordSegment beg = parsed.getLeafSegments().stream().filter(s -> s.getTag().equals("BEG")).findFirst().orElseThrow();
        assertEquals("Original", beg.getField(1).getResolvedQualifierDescription());
        assertEquals("Stand-alone Order", beg.getField(2).getResolvedQualifierDescription());

        // Summary & valid counts
        TransmissionSummary summary = parsed.buildSummary();
        assertEquals(14, summary.segmentCount());
        assertEquals(0, summary.issueCount(), "Expected clean X12 850, got: " + parsed.getAllIssues());
    }

    @Test
    void testX12DiagnosticsAndQuickFix() {
        String bad = ""
                + "ISA*00*          *00*          *ZZ*SENDER         *ZZ*RECEIVER       *260115*0930*U*00401*000000001*0*P*:~\n"
                + "GS*PO*SENDER*RECEIVER*20260115*0930*1*X*004010~\n"
                + "ST*850*0001~\n"
                + "BEG*9Z*SA*PO1**20260115~\n"
                + "PO1*1*ABC*EA*10.00~\n"
                + "SE*99*0001~\n"
                + "GE*1*1~\n"
                + "IEA*1*000000001~\n";

        SchemaRegistry registry = SchemaRegistry.getInstance();
        ParsedTransmission parsed = new ParserFacade(registry).parse(bad);
        List<ValidationIssue> issues = parsed.getAllIssues();

        assertTrue(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.UNKNOWN_QUALIFIER), "Expected UNKNOWN_QUALIFIER");
        assertTrue(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.INVALID_FORMAT), "Expected INVALID_FORMAT for ABC quantity");
        assertTrue(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.CONTROL_COUNT_MISMATCH), "Expected CONTROL_COUNT_MISMATCH for SE*99");

        // Add custom qualifier code and verify resolution
        registry.addCustomQualifierCode(InterchangeDialect.X12, "00401", "353", "9Z", "Custom Purpose");
        ParsedTransmission reParsed = new ParserFacade(registry).parse(bad);
        assertFalse(reParsed.getAllIssues().stream().anyMatch(
                i -> i.getCategory() == IssueCategory.UNKNOWN_QUALIFIER && i.getMessage().contains("9Z")
        ), "Custom qualifier 9Z should now be accepted");
        // Reset custom schema state so tests stay isolated
        registry.updateCustomSchemasJson("{}");
    }

    @Test
    void testPrettifyAndMinifyRoundTrip() {
        ParsedTransmission parsed = new ParserFacade().parse(SAMPLE_X12_850);
        String minified = TransmissionFormatter.minify(parsed);
        assertTrue(minified.contains("ISA*00*") && minified.contains("~GS*PO*"), "Expected segments joined without blank lines");

        ParsedTransmission reParsed = new ParserFacade().parse(minified);
        String prettified = TransmissionFormatter.prettify(reParsed, true, 2);
        assertTrue(prettified.contains("\nN1*BT*ACME Corp*92*1001~"), "Expected N1 loop header at level 0");
        assertTrue(prettified.contains("\n  N3*123 Market St~"), "Expected indented N3 inside N1Loop");
        assertTrue(prettified.contains("\nPO1*1*12*EA*19.99**VP*WIDGET-1~"), "Expected PO1 loop header at level 0");
        assertTrue(prettified.contains("\n  PID*F****Blue Widget~"), "Expected indented PID inside PO1Loop");
    }

    @Test
    void testEdifactParsingEscapingAndComposites() {
        ParsedTransmission parsed = new ParserFacade().parse(SAMPLE_EDIFACT_ORDERS, "order.edifact");
        assertEquals(InterchangeDialect.EDIFACT, parsed.getDialect());
        assertNotNull(parsed.getAdviceSegment());
        assertEquals("UNA", parsed.getAdviceSegment().getTag());

        RecordSegment nad = parsed.getLeafSegments().stream().filter(s -> s.getTag().equals("NAD")).findFirst().orElseThrow();
        assertEquals("Buyer", nad.getField(1).getResolvedQualifierDescription());
        assertEquals("Acme+Co", nad.getField(4).getUnescapedValue(), "Expected ?+ to unescape to +");

        RecordSegment dtm = parsed.getLeafSegments().stream().filter(s -> s.getTag().equals("DTM")).findFirst().orElseThrow();
        assertTrue(dtm.getField(1).isComposite());
        assertEquals("Document/message date/time", dtm.getField(1).getComponents().get(0).getResolvedQualifierDescription());

        assertEquals(0, parsed.getAllIssues().size(), "Expected clean EDIFACT ORDERS, got: " + parsed.getAllIssues());
    }

    @Test
    void testVdaFixedWidthRecords() {
        String r511 = padRight("51102CUST00001SUPP000010000100002260115260115", 128);
        String r519 = padRight("519020000001000000000000000000000000000000000000001", 128);
        String vda = r511 + "\n" + r519 + "\n";

        ParsedTransmission parsed = new ParserFacade().parse(vda, "calloff.vda");
        assertEquals(InterchangeDialect.VDA, parsed.getDialect());
        assertEquals(2, parsed.getLeafSegments().size());
        assertEquals("CUST00001", parsed.getLeafSegments().get(0).getFieldValue(2));
        assertEquals("SUPP00001", parsed.getLeafSegments().get(0).getFieldValue(3));
        assertEquals(0, parsed.getAllIssues().size(), "Expected zero issues for valid 128-byte VDA records");
    }

    @Test
    void testSimpleJsonAndExternalSchemaLoader() throws Exception {
        String json = "{\"x12\":{\"00401\":{\"qualifiers\":{\"128\":{\"XY\":\"Custom Ref\"}}}}}";
        Map<String, Object> parsedObj = SimpleJson.parseObject(json);
        assertTrue(parsedObj.containsKey("x12"));
        String roundTripped = SimpleJson.stringify(parsedObj, false);
        assertEquals(json, roundTripped);

        Path tempDir = Files.createTempDirectory("ediscope-ext-schema-");
        Path x12Dir = tempDir.resolve("x12");
        Files.createDirectories(x12Dir);
        Files.writeString(
                x12Dir.resolve("00999.json"),
                "{\"messages\":{\"990\":{\"name\":\"Custom Load Response\",\"desc\":\"Test\"}},\"segments\":{\"ZZZ\":{\"desc\":\"Custom Seg\",\"elements\":[{\"id\":\"01\",\"desc\":\"Code\",\"type\":\"AN\",\"required\":true,\"min\":1,\"max\":5}]}}}",
                StandardCharsets.UTF_8
        );
        SchemaRegistry.getInstance().loadExternalDirectory(tempDir.toString());
        assertEquals("Custom Load Response", SchemaRegistry.getInstance().getMessageDescriptor(InterchangeDialect.X12, "00999", "990").name());
        assertEquals("Custom Seg", SchemaRegistry.getInstance().getCatalog(InterchangeDialect.X12, "00999").getSegment("ZZZ").getDescription());
        SchemaRegistry.getInstance().loadExternalDirectory("");
    }

    @Test
    void testHtmlPreviewRenderingAndEscaping() {
        ParsedTransmission parsed = new ParserFacade().parse(SAMPLE_EDIFACT_ORDERS, "<script>alert(1)</script>.edi");
        String html = PreviewHtmlRenderer.render("<script>alert(1)</script>.edi", parsed);
        assertTrue(html.contains("<!DOCTYPE html>"));
        assertTrue(html.contains("ORDERS — Purchase Order"));
        assertFalse(html.contains("<script>alert(1)</script>"), "Filename must be HTML-escaped");
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }

    private static String padRight(String s, int len) {
        return s.length() >= len ? s.substring(0, len) : s + " ".repeat(len - s.length());
    }
}
