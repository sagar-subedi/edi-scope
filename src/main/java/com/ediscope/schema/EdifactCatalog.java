package com.ediscope.schema;

import com.ediscope.schema.LoopRule.ReleaseCatalog;

import java.util.List;

/**
 * Original built-in starter catalog covering core UN/EDIFACT service segments and commercial/logistics messages.
 */
public final class EdifactCatalog {
    public static final String DEFAULT_RELEASE = "D96A";

    private EdifactCatalog() {
    }

    public static ReleaseCatalog createDefault() {
        ReleaseCatalog cat = new ReleaseCatalog(DEFAULT_RELEASE);

        registerMessages(cat);
        registerQualifiers(cat);
        registerServiceSegments(cat);
        registerCommonSegments(cat);
        registerLoopRules(cat);

        return cat;
    }

    private static void registerMessages(ReleaseCatalog cat) {
        cat.addMessage(new MessageDescriptor("ORDERS", "Purchase Order", "Order message specifying goods or services requested"));
        cat.addMessage(new MessageDescriptor("ORDRSP", "Purchase Order Response", "Supplier acknowledgment or counter-proposal to an order"));
        cat.addMessage(new MessageDescriptor("ORDCHG", "Purchase Order Change Request", "Amendment request for an existing purchase order"));
        cat.addMessage(new MessageDescriptor("DESADV", "Despatch Advice", "Advance shipping notification detailing consignment contents"));
        cat.addMessage(new MessageDescriptor("RECADV", "Receiving Advice", "Confirmation of goods actually received"));
        cat.addMessage(new MessageDescriptor("INVOIC", "Invoice", "Commercial invoice claiming payment for goods or services"));
        cat.addMessage(new MessageDescriptor("IFTMIN", "Instruction Message", "Transport instruction from shipper to carrier"));
        cat.addMessage(new MessageDescriptor("IFTSTA", "International Multimodal Status Report", "Shipment tracking and status event notification"));
        cat.addMessage(new MessageDescriptor("APERAK", "Application Error and Acknowledgment", "Application-level acceptance or error report"));
        cat.addMessage(new MessageDescriptor("CONTRL", "Syntax and Service Report", "EDIFACT syntax acknowledgment message"));
        cat.addMessage(new MessageDescriptor("REMADV", "Remittance Advice", "Payment notification and invoice reconciliation"));
        cat.addMessage(new MessageDescriptor("INVRPT", "Inventory Report", "Stock levels and inventory movements report"));
    }

    private static void registerQualifiers(ReleaseCatalog cat) {
        QualifierTable partyQual = cat.getOrCreateQualifier("3035");
        partyQual.put("BY", "Buyer");
        partyQual.put("CA", "Carrier");
        partyQual.put("CN", "Consignee");
        partyQual.put("CZ", "Consignor");
        partyQual.put("DP", "Delivery Party");
        partyQual.put("IV", "Invoicee");
        partyQual.put("SE", "Seller");
        partyQual.put("SF", "Ship From");
        partyQual.put("SH", "Shipper");
        partyQual.put("SN", "Store Number");
        partyQual.put("ST", "Ship To");
        partyQual.put("SU", "Supplier");
        partyQual.put("WH", "Warehouse Keeper");

        QualifierTable dtmQual = cat.getOrCreateQualifier("2005");
        dtmQual.put("2", "Delivery date/time, requested");
        dtmQual.put("3", "Invoice date/time");
        dtmQual.put("11", "Despatch date and/or time");
        dtmQual.put("13", "Terms net due date");
        dtmQual.put("35", "Delivery date/time, actual");
        dtmQual.put("63", "Delivery date/time, latest");
        dtmQual.put("64", "Delivery date/time, earliest");
        dtmQual.put("137", "Document/message date/time");
        dtmQual.put("171", "Reference date/time");
        dtmQual.put("191", "Delivery date/time, expected");

        QualifierTable rffQual = cat.getOrCreateQualifier("1153");
        rffQual.put("AAK", "Despatch advice number");
        rffQual.put("ABO", "Originator's reference");
        rffQual.put("BM", "Bill of lading number");
        rffQual.put("CR", "Customer reference number");
        rffQual.put("CT", "Contract number");
        rffQual.put("DQ", "Delivery note number");
        rffQual.put("IV", "Invoice number");
        rffQual.put("ON", "Order number (purchase)");
        rffQual.put("PK", "Packing list number");
        rffQual.put("VN", "Order number (vendor)");
        rffQual.put("ZZZ", "Mutually defined reference number");

        QualifierTable qtyQual = cat.getOrCreateQualifier("6063");
        qtyQual.put("1", "Discrete quantity");
        qtyQual.put("12", "Despatch quantity");
        qtyQual.put("21", "Ordered quantity");
        qtyQual.put("46", "Delivered quantity");
        qtyQual.put("47", "Invoiced quantity");
        qtyQual.put("48", "Received quantity");
        qtyQual.put("59", "Numbers of consumer units in the traded unit");
        qtyQual.put("113", "Quantity to be delivered");

        QualifierTable moaQual = cat.getOrCreateQualifier("5025");
        moaQual.put("77", "Invoice amount");
        moaQual.put("79", "Total line items amount");
        moaQual.put("86", "Message total monetary amount");
        moaQual.put("124", "Tax amount");
        moaQual.put("125", "Taxable amount");
        moaQual.put("128", "Total amount");
        moaQual.put("131", "Total charges/allowances");
        moaQual.put("203", "Line item amount");

        QualifierTable priQual = cat.getOrCreateQualifier("5125");
        priQual.put("AAA", "Calculation net");
        priQual.put("AAB", "Calculation gross");
        priQual.put("INF", "Information price");

        QualifierTable docType = cat.getOrCreateQualifier("1001");
        docType.put("220", "Order");
        docType.put("221", "Blanket order");
        docType.put("226", "Call off order");
        docType.put("231", "Purchase order response");
        docType.put("351", "Despatch advice");
        docType.put("380", "Commercial invoice");
        docType.put("381", "Credit note");
        docType.put("383", "Debit note");

        QualifierTable msgFunc = cat.getOrCreateQualifier("1225");
        msgFunc.put("1", "Cancellation");
        msgFunc.put("4", "Change");
        msgFunc.put("5", "Replace");
        msgFunc.put("9", "Original");
        msgFunc.put("27", "Not accepted");
        msgFunc.put("29", "Accepted without amendment");
    }

    private static void registerServiceSegments(ReleaseCatalog cat) {
        cat.addSegment(new SegmentBlueprint("UNA", "Service String Advice", "Defines separator, decimal, release, and terminator characters", 1)
                .addField(FieldBlueprint.simple("01", "Component data element separator", "AN", true, 1, 1))
                .addField(FieldBlueprint.simple("02", "Data element separator", "AN", true, 1, 1))
                .addField(FieldBlueprint.simple("03", "Decimal notation", "AN", true, 1, 1))
                .addField(FieldBlueprint.simple("04", "Release indicator", "AN", true, 1, 1))
                .addField(FieldBlueprint.simple("05", "Reserved for future use", "AN", true, 1, 1))
                .addField(FieldBlueprint.simple("06", "Segment terminator", "AN", true, 1, 1)));

        cat.addSegment(new SegmentBlueprint("UNB", "Interchange Header", "Starts, identifies, and specifies an interchange", 1)
                .addField(FieldBlueprint.composite("01", "Syntax identifier", true, List.of(
                        FieldBlueprint.simple("01-1", "Syntax identifier", "AN", true, 4, 4),
                        FieldBlueprint.simple("01-2", "Syntax version number", "N", true, 1, 1)
                )))
                .addField(FieldBlueprint.composite("02", "Interchange sender", true, List.of(
                        FieldBlueprint.simple("02-1", "Sender identification", "AN", true, 1, 35),
                        FieldBlueprint.simple("02-2", "Partner ID code qualifier", "AN", false, 1, 4)
                )))
                .addField(FieldBlueprint.composite("03", "Interchange recipient", true, List.of(
                        FieldBlueprint.simple("03-1", "Recipient identification", "AN", true, 1, 35),
                        FieldBlueprint.simple("03-2", "Partner ID code qualifier", "AN", false, 1, 4)
                )))
                .addField(FieldBlueprint.composite("04", "Date/time of preparation", true, List.of(
                        FieldBlueprint.simple("04-1", "Date", "DT", true, 6, 8),
                        FieldBlueprint.simple("04-2", "Time", "TM", true, 4, 4)
                )))
                .addField(FieldBlueprint.simple("05", "Interchange control reference", "AN", true, 1, 14))
                .addField(FieldBlueprint.simple("06", "Recipient reference/password", "AN", false, 1, 14))
                .addField(FieldBlueprint.simple("07", "Application reference", "AN", false, 1, 14))
                .addField(FieldBlueprint.simple("08", "Processing priority code", "AN", false, 1, 1))
                .addField(FieldBlueprint.simple("09", "Acknowledgment request", "N", false, 1, 1))
                .addField(FieldBlueprint.simple("10", "Communications agreement ID", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("11", "Test indicator", "N", false, 1, 1)
                        .withCode("1", "Interchange is a test")));

        cat.addSegment(new SegmentBlueprint("UNG", "Functional Group Header", "Starts a functional group of messages", 1)
                .addField(FieldBlueprint.simple("01", "Functional group identification", "AN", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Application sender's identification", "AN", true, 1, 35))
                .addField(FieldBlueprint.simple("03", "Application recipient's identification", "AN", true, 1, 35))
                .addField(FieldBlueprint.simple("04", "Date/time of preparation", "AN", true, 4, 14))
                .addField(FieldBlueprint.simple("05", "Functional group reference number", "AN", true, 1, 14)));

        cat.addSegment(new SegmentBlueprint("UNH", "Message Header", "Heads, identifies, and specifies a message", 1)
                .addField(FieldBlueprint.simple("01", "Message reference number", "AN", true, 1, 14))
                .addField(FieldBlueprint.composite("02", "Message identifier", true, List.of(
                        FieldBlueprint.simple("02-1", "Message type", "AN", true, 1, 6),
                        FieldBlueprint.simple("02-2", "Message version number", "AN", true, 1, 3),
                        FieldBlueprint.simple("02-3", "Message release number", "AN", true, 1, 3),
                        FieldBlueprint.simple("02-4", "Controlling agency", "AN", true, 1, 2),
                        FieldBlueprint.simple("02-5", "Association assigned code", "AN", false, 1, 6)
                ))));

        cat.addSegment(new SegmentBlueprint("UNT", "Message Trailer", "Ends and checks the completeness of a message", 1)
                .addField(FieldBlueprint.simple("01", "Number of segments in the message", "N", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Message reference number", "AN", true, 1, 14)));

        cat.addSegment(new SegmentBlueprint("UNE", "Functional Group Trailer", "Ends a functional group", 1)
                .addField(FieldBlueprint.simple("01", "Number of messages", "N", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Functional group reference number", "AN", true, 1, 14)));

        cat.addSegment(new SegmentBlueprint("UNZ", "Interchange Trailer", "Ends and checks completeness of an interchange", 1)
                .addField(FieldBlueprint.simple("01", "Interchange control count", "N", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Interchange control reference", "AN", true, 1, 14)));
    }

    private static void registerCommonSegments(ReleaseCatalog cat) {
        cat.addSegment(new SegmentBlueprint("BGM", "Beginning of Message", "Indicates type and function of a message and its document number", 1)
                .addField(FieldBlueprint.composite("01", "Document/message name", false, List.of(
                        FieldBlueprint.qualifier("01-1", "Document/message name, coded", false, 1, 3, "1001"),
                        FieldBlueprint.simple("01-2", "Code list qualifier", "AN", false, 1, 3),
                        FieldBlueprint.simple("01-3", "Code list responsible agency", "AN", false, 1, 3),
                        FieldBlueprint.simple("01-4", "Document/message name", "AN", false, 1, 35)
                )))
                .addField(FieldBlueprint.simple("02", "Document/message number", "AN", false, 1, 35))
                .addField(FieldBlueprint.qualifier("03", "Message function, coded", false, 1, 3, "1225")));

        cat.addSegment(new SegmentBlueprint("DTM", "Date/Time/Period", "Specifies date, time, or period", 35)
                .addField(FieldBlueprint.composite("01", "Date/time/period", true, List.of(
                        FieldBlueprint.qualifier("01-1", "Date/time/period qualifier", true, 1, 3, "2005"),
                        FieldBlueprint.simple("01-2", "Date/time/period", "DT", false, 1, 35),
                        FieldBlueprint.simple("01-3", "Date/time/period format qualifier", "AN", false, 1, 3)
                                .withCode("102", "CCYYMMDD")
                                .withCode("203", "CCYYMMDDHHMM")
                                .withCode("204", "CCYYMMDDHHMMSS")
                ))));

        cat.addSegment(new SegmentBlueprint("FTX", "Free Text", "Provides free-form or coded text information", 99)
                .addField(FieldBlueprint.simple("01", "Text subject qualifier", "ID", true, 1, 3))
                .addField(FieldBlueprint.simple("02", "Text function, coded", "ID", false, 1, 3))
                .addField(FieldBlueprint.simple("03", "Text reference", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("04", "Text literal", "AN", false, 1, 512)));

        cat.addSegment(new SegmentBlueprint("RFF", "Reference", "Specifies a reference number and qualifier", 99)
                .addField(FieldBlueprint.composite("01", "Reference", true, List.of(
                        FieldBlueprint.qualifier("01-1", "Reference qualifier", true, 1, 3, "1153"),
                        FieldBlueprint.simple("01-2", "Reference number", "AN", false, 1, 35)
                ))));

        cat.addSegment(new SegmentBlueprint("NAD", "Name and Address", "Specifies party name, address, and identification", 99)
                .addField(FieldBlueprint.qualifier("01", "Party qualifier", true, 1, 3, "3035"))
                .addField(FieldBlueprint.composite("02", "Party identification details", false, List.of(
                        FieldBlueprint.simple("02-1", "Party ID identification", "AN", true, 1, 35),
                        FieldBlueprint.simple("02-2", "Code list qualifier", "AN", false, 1, 3),
                        FieldBlueprint.simple("02-3", "Code list responsible agency", "AN", false, 1, 3)
                                .withCode("9", "EAN (GS1 GLN)")
                                .withCode("91", "Assigned by seller")
                                .withCode("92", "Assigned by buyer")
                )))
                .addField(FieldBlueprint.simple("03", "Name and address", "AN", false, 1, 175))
                .addField(FieldBlueprint.simple("04", "Party name", "AN", false, 1, 175))
                .addField(FieldBlueprint.simple("05", "Street", "AN", false, 1, 140))
                .addField(FieldBlueprint.simple("06", "City name", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("07", "Country sub-entity", "AN", false, 1, 9))
                .addField(FieldBlueprint.simple("08", "Postcode identification", "AN", false, 1, 9))
                .addField(FieldBlueprint.simple("09", "Country, coded", "ID", false, 1, 3)));

        cat.addSegment(new SegmentBlueprint("CTA", "Contact Information", "Identifies a person or department to contact", 5)
                .addField(FieldBlueprint.simple("01", "Contact function, coded", "ID", false, 1, 3)
                        .withCode("IC", "Information contact")
                        .withCode("OC", "Order contact")
                        .withCode("DL", "Delivery contact"))
                .addField(FieldBlueprint.simple("02", "Department or employee details", "AN", false, 1, 52)));

        cat.addSegment(new SegmentBlueprint("COM", "Communication Contact", "Identifies communication number and type", 5)
                .addField(FieldBlueprint.composite("01", "Communication contact", true, List.of(
                        FieldBlueprint.simple("01-1", "Communication number", "AN", true, 1, 512),
                        FieldBlueprint.simple("01-2", "Communication channel qualifier", "ID", true, 1, 3)
                                .withCode("EM", "Electronic mail")
                                .withCode("TE", "Telephone")
                                .withCode("FX", "Telefax")
                ))));

        cat.addSegment(new SegmentBlueprint("CUX", "Currencies", "Specifies currencies used in a message", 5)
                .addField(FieldBlueprint.composite("01", "Currency details", false, List.of(
                        FieldBlueprint.simple("01-1", "Currency details qualifier", "ID", true, 1, 3),
                        FieldBlueprint.simple("01-2", "Currency, coded", "ID", false, 1, 3),
                        FieldBlueprint.simple("01-3", "Currency qualifier", "ID", false, 1, 3)
                ))));

        cat.addSegment(new SegmentBlueprint("LIN", "Line Item", "Identifies a line item and its configuration number", 200000)
                .addField(FieldBlueprint.simple("01", "Line item number", "N", false, 1, 6))
                .addField(FieldBlueprint.simple("02", "Action request/notification, coded", "ID", false, 1, 3))
                .addField(FieldBlueprint.composite("03", "Item number identification", false, List.of(
                        FieldBlueprint.simple("03-1", "Item number", "AN", false, 1, 35),
                        FieldBlueprint.simple("03-2", "Item number type, coded", "ID", false, 1, 3)
                                .withCode("EN", "EAN/GTIN")
                                .withCode("UP", "UPC")
                                .withCode("SA", "Supplier's article number")
                                .withCode("IN", "Buyer's item number")
                ))));

        cat.addSegment(new SegmentBlueprint("PIA", "Additional Product ID", "Specifies additional or substitutive item identifiers", 25)
                .addField(FieldBlueprint.simple("01", "Product ID function qualifier", "ID", true, 1, 3)
                        .withCode("1", "Additional identification")
                        .withCode("5", "Product identification"))
                .addField(FieldBlueprint.composite("02", "Item number identification", true, List.of(
                        FieldBlueprint.simple("02-1", "Item number", "AN", false, 1, 35),
                        FieldBlueprint.simple("02-2", "Item number type, coded", "ID", false, 1, 3)
                ))));

        cat.addSegment(new SegmentBlueprint("IMD", "Item Description", "Describes an item in industry or free-form format", 99)
                .addField(FieldBlueprint.simple("01", "Item description type, coded", "ID", false, 1, 3)
                        .withCode("F", "Free-form")
                        .withCode("C", "Code (from industry code list)"))
                .addField(FieldBlueprint.simple("02", "Item characteristic, coded", "ID", false, 1, 3))
                .addField(FieldBlueprint.simple("03", "Item description", "AN", false, 1, 256)));

        cat.addSegment(new SegmentBlueprint("QTY", "Quantity", "Specifies a pertinent quantity", 99)
                .addField(FieldBlueprint.composite("01", "Quantity details", true, List.of(
                        FieldBlueprint.qualifier("01-1", "Quantity qualifier", true, 1, 3, "6063"),
                        FieldBlueprint.simple("01-2", "Quantity", "R", true, 1, 15),
                        FieldBlueprint.simple("01-3", "Measure unit qualifier", "AN", false, 1, 3)
                ))));

        cat.addSegment(new SegmentBlueprint("PRI", "Price Details", "Specifies price information", 25)
                .addField(FieldBlueprint.composite("01", "Price information", false, List.of(
                        FieldBlueprint.qualifier("01-1", "Price qualifier", true, 1, 3, "5125"),
                        FieldBlueprint.simple("01-2", "Price", "R", false, 1, 15),
                        FieldBlueprint.simple("01-3", "Price type, coded", "ID", false, 1, 3)
                ))));

        cat.addSegment(new SegmentBlueprint("MOA", "Monetary Amount", "Specifies a monetary amount", 99)
                .addField(FieldBlueprint.composite("01", "Monetary amount", true, List.of(
                        FieldBlueprint.qualifier("01-1", "Monetary amount type qualifier", true, 1, 3, "5025"),
                        FieldBlueprint.simple("01-2", "Monetary amount", "R", false, 1, 18),
                        FieldBlueprint.simple("01-3", "Currency, coded", "ID", false, 1, 3)
                ))));

        cat.addSegment(new SegmentBlueprint("TAX", "Duty/Tax/Fee Details", "Specifies tax type, rate, and category", 5)
                .addField(FieldBlueprint.simple("01", "Duty/tax/fee function qualifier", "ID", true, 1, 3))
                .addField(FieldBlueprint.simple("02", "Duty/tax/fee type", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("05", "Duty/tax/fee detail", "AN", false, 1, 50)));

        cat.addSegment(new SegmentBlueprint("UNS", "Section Control", "Separates header, detail, and summary sections", 1)
                .addField(FieldBlueprint.simple("01", "Section identification", "ID", true, 1, 1)
                        .withCode("D", "Header/detail section separation")
                        .withCode("S", "Detail/summary section separation")));

        cat.addSegment(new SegmentBlueprint("CNT", "Control Total", "Provides control totals for verification", 10)
                .addField(FieldBlueprint.composite("01", "Control", true, List.of(
                        FieldBlueprint.simple("01-1", "Control qualifier", "ID", true, 1, 3)
                                .withCode("2", "Number of line items in message")
                                .withCode("1", "Algebraic total of the quantity values"),
                        FieldBlueprint.simple("01-2", "Control value", "R", true, 1, 18)
                ))));

        cat.addSegment(new SegmentBlueprint("CPS", "Consignment Packing Sequence", "Identifies packing hierarchy in a despatch advice", 9999)
                .addField(FieldBlueprint.simple("01", "Hierarchical ID number", "AN", true, 1, 12))
                .addField(FieldBlueprint.simple("02", "Hierarchical parent ID", "AN", false, 1, 12))
                .addField(FieldBlueprint.simple("03", "Packaging level, coded", "ID", false, 1, 3)));

        cat.addSegment(new SegmentBlueprint("PAC", "Package", "Describes number and type of packages", 9999)
                .addField(FieldBlueprint.simple("01", "Number of packages", "N", false, 1, 8))
                .addField(FieldBlueprint.simple("02", "Packaging details", "AN", false, 1, 10))
                .addField(FieldBlueprint.simple("03", "Package type", "AN", false, 1, 35)));

        cat.addSegment(new SegmentBlueprint("PCI", "Package Identification", "Specifies markings and labels on physical packages", 99)
                .addField(FieldBlueprint.simple("01", "Marking instructions, coded", "ID", false, 1, 3)));

        cat.addSegment(new SegmentBlueprint("GIN", "Goods Identity Number", "Gives identity numbers (e.g., SSCC) for goods", 99)
                .addField(FieldBlueprint.simple("01", "Identity number qualifier", "ID", true, 1, 3)
                        .withCode("BJ", "Serial shipping container code (SSCC)"))
                .addField(FieldBlueprint.simple("02", "Identity number range", "AN", true, 1, 70)));

        cat.addSegment(new SegmentBlueprint("LOC", "Place/Location Identification", "Identifies a country, region, or specific location", 25)
                .addField(FieldBlueprint.simple("01", "Place/location qualifier", "ID", true, 1, 3))
                .addField(FieldBlueprint.simple("02", "Location identification", "AN", false, 1, 70)));
    }

    private static void registerLoopRules(ReleaseCatalog cat) {
        LoopRule nadLoop = new LoopRule("NADGroup", "NAD", List.of("LOC", "RFF", "CTA", "COM"), List.of());
        LoopRule linLoop = new LoopRule("LINGroup", "LIN", List.of("PIA", "IMD", "MEA", "QTY", "PRI", "MOA", "DTM", "RFF", "TAX", "FTX", "LOC"), List.of());
        LoopRule cpsLoop = new LoopRule("CPSGroup", "CPS", List.of("PAC", "PCI", "GIN", "MEA", "QTY"), List.of(linLoop));

        cat.setLoops("ORDERS", List.of(nadLoop, linLoop));
        cat.setLoops("ORDRSP", List.of(nadLoop, linLoop));
        cat.setLoops("INVOIC", List.of(nadLoop, linLoop));
        cat.setLoops("DESADV", List.of(nadLoop, cpsLoop, linLoop));
        cat.setLoops("*", List.of(nadLoop, cpsLoop, linLoop));
    }
}
