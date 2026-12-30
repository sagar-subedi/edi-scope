package com.ediscope;

import com.ediscope.model.*;
import com.ediscope.parser.*;
import com.ediscope.schema.SchemaRegistry;
import com.ediscope.ui.PreviewHtmlRenderer;
import com.ediscope.util.SimpleJson;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Dependency-free runner executing the same assertions as {@link EdiScopeTestSuite} when JUnit is offline.
 */
public final class StandaloneTestRunner {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        run("X12 parse, loops, comments, qualifiers, summary", StandaloneTestRunner::testX12);
        run("X12 diagnostics and custom qualifier quick fix", StandaloneTestRunner::testX12Diagnostics);
        run("Prettify and minify round trip", StandaloneTestRunner::testFormatting);
        run("EDIFACT UNA, escaping, composites, qualifiers", StandaloneTestRunner::testEdifact);
        run("VDA fixed-width 128-byte records", StandaloneTestRunner::testVda);
        run("SimpleJson and external schema directory loader", StandaloneTestRunner::testJsonAndExternalSchema);
        run("Interactive HTML preview rendering and XSS escaping", StandaloneTestRunner::testHtmlPreview);
        System.out.println("ALL " + passed + " TESTS PASSED!");
    }

    @FunctionalInterface
    interface Check {
        void execute() throws Exception;
    }

    private static void run(String name, Check check) throws Exception {
        check.execute();
        passed++;
        System.out.println("PASS: " + name);
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static final String X12_850 = ""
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

    private static final String EDIFACT_ORDERS = ""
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

    private static void testX12() {
        ParsedTransmission p = new ParserFacade().parse(X12_850, "po.x12");
        check(p.getDialect() == InterchangeDialect.X12, "Expected X12");
        check(p.getEnvelopes().size() == 1, "Expected 1 envelope");
        TransmissionEnvelope env = p.getEnvelopes().get(0);
        check("ACMEBUYER".equals(env.getSenderId()), "Sender mismatch");
        check("BESTSUPPLIER".equals(env.getReceiverId()), "Receiver mismatch");
        TransactionRecord tx = env.getGroups().get(0).getTransactions().get(0);
        check("Purchase Order".equals(tx.getMessageDescriptor().name()), "Expected Purchase Order descriptor");
        check(tx.getSegments().stream().filter(RecordSegment::isLoop).count() >= 2, "Expected loops");
        check(p.getAllIssues().isEmpty(), "Unexpected issues: " + p.getAllIssues().stream().map(ValidationIssue::getMessage).toList());
    }

    private static void testX12Diagnostics() {
        String bad = ""
                + "ISA*00*          *00*          *ZZ*SENDER         *ZZ*RECEIVER       *260115*0930*U*00401*000000001*0*P*:~\n"
                + "GS*PO*SENDER*RECEIVER*20260115*0930*1*X*004010~\n"
                + "ST*850*0001~\n"
                + "BEG*9Z*SA*PO1**20260115~\n"
                + "PO1*1*ABC*EA*10.00~\n"
                + "SE*99*0001~\n"
                + "GE*1*1~\n"
                + "IEA*1*000000001~\n";
        SchemaRegistry reg = SchemaRegistry.getInstance();
        List<ValidationIssue> issues = new ParserFacade(reg).parse(bad).getAllIssues();
        check(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.UNKNOWN_QUALIFIER), "Missing UNKNOWN_QUALIFIER");
        check(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.INVALID_FORMAT), "Missing INVALID_FORMAT");
        check(issues.stream().anyMatch(i -> i.getCategory() == IssueCategory.CONTROL_COUNT_MISMATCH), "Missing CONTROL_COUNT_MISMATCH");

        reg.addCustomQualifierCode(InterchangeDialect.X12, "00401", "353", "9Z", "Custom");
        List<ValidationIssue> after = new ParserFacade(reg).parse(bad).getAllIssues();
        check(after.stream().noneMatch(i -> i.getCategory() == IssueCategory.UNKNOWN_QUALIFIER && i.getMessage().contains("9Z")), "9Z should resolve after custom add");
        reg.updateCustomSchemasJson("{}");
    }

    private static void testFormatting() {
        ParsedTransmission p = new ParserFacade().parse(X12_850);
        String min = TransmissionFormatter.minify(p);
        check(min.contains("ISA*00*") && min.contains("~GS*PO*"), "Minify failed");
        String pretty = TransmissionFormatter.prettify(new ParserFacade().parse(min), true, 2);
        check(pretty.contains("\nN1*BT*ACME Corp*92*1001~"), "Prettify N1 loop header should be at level 0");
        check(pretty.contains("\n  N3*123 Market St~"), "Prettify N1Loop indent missing");
        check(pretty.contains("\nPO1*1*12*EA*19.99**VP*WIDGET-1~"), "Prettify PO1 loop header should be at level 0");
        check(pretty.contains("\n  PID*F****Blue Widget~"), "Prettify PO1Loop indent missing");
    }

    private static void testEdifact() {
        ParsedTransmission p = new ParserFacade().parse(EDIFACT_ORDERS, "o.edifact");
        check(p.getDialect() == InterchangeDialect.EDIFACT, "Expected EDIFACT");
        check(p.getAdviceSegment() != null && "UNA".equals(p.getAdviceSegment().getTag()), "Missing UNA");
        RecordSegment nad = p.getLeafSegments().stream().filter(s -> s.getTag().equals("NAD")).findFirst().orElseThrow();
        check("Buyer".equals(nad.getField(1).getResolvedQualifierDescription()), "NAD01 qualifier mismatch");
        check("Acme+Co".equals(nad.getField(4).getUnescapedValue()), "Expected ?+ unescape to +");
        check(p.getAllIssues().isEmpty(), "Unexpected EDIFACT issues: " + p.getAllIssues().stream().map(ValidationIssue::getMessage).toList());
    }

    private static void testVda() {
        String r511 = pad("51102CUST00001SUPP000010000100002260115260115", 128);
        String r519 = pad("519020000001000000000000000000000000000000000000001", 128);
        ParsedTransmission p = new ParserFacade().parse(r511 + "\n" + r519 + "\n", "t.vda");
        check(p.getDialect() == InterchangeDialect.VDA, "Expected VDA");
        check(p.getLeafSegments().size() == 2, "Expected 2 VDA records");
        check("CUST00001".equals(p.getLeafSegments().get(0).getFieldValue(2)), "VDA customer ID mismatch");
        check(p.getAllIssues().isEmpty(), "Unexpected VDA issues");
    }

    private static void testJsonAndExternalSchema() throws Exception {
        String json = "{\"x12\":{\"00401\":{\"qualifiers\":{\"128\":{\"XY\":\"Custom Ref\"}}}}}";
        Map<String, Object> obj = SimpleJson.parseObject(json);
        check(json.equals(SimpleJson.stringify(obj, false)), "JSON roundtrip mismatch");

        Path temp = Files.createTempDirectory("ediscope-ext-");
        Path x12Dir = temp.resolve("x12");
        Files.createDirectories(x12Dir);
        Files.writeString(
                x12Dir.resolve("00999.json"),
                "{\"messages\":{\"990\":{\"name\":\"Custom Load Response\",\"desc\":\"Test\"}},\"segments\":{\"ZZZ\":{\"desc\":\"Custom Seg\",\"elements\":[{\"id\":\"01\",\"desc\":\"Code\",\"type\":\"AN\",\"required\":true,\"min\":1,\"max\":5}]}}}",
                StandardCharsets.UTF_8
        );
        SchemaRegistry.getInstance().loadExternalDirectory(temp.toString());
        check("Custom Load Response".equals(SchemaRegistry.getInstance().getMessageDescriptor(InterchangeDialect.X12, "00999", "990").name()), "External message missing");
        check("Custom Seg".equals(SchemaRegistry.getInstance().getCatalog(InterchangeDialect.X12, "00999").getSegment("ZZZ").getDescription()), "External segment missing");
        SchemaRegistry.getInstance().loadExternalDirectory("");
    }

    private static void testHtmlPreview() {
        ParsedTransmission p = new ParserFacade().parse(EDIFACT_ORDERS, "<script>x</script>.edi");
        String html = PreviewHtmlRenderer.render("<script>x</script>.edi", p);
        check(html.contains("ORDERS — Purchase Order"), "Preview missing title");
        check(!html.contains("<script>x</script>"), "XSS escaping failed");
        check(html.contains("&lt;script&gt;x&lt;/script&gt;"), "Escaped filename missing");
    }

    private static String pad(String s, int len) {
        return s.length() >= len ? s.substring(0, len) : s + " ".repeat(len - s.length());
    }
}
