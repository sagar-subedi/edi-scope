package com.ediscope.schema;

import com.ediscope.schema.LoopRule.ReleaseCatalog;

import java.util.List;

/**
 * Original built-in starter catalog covering core ANSI X12 / HIPAA envelope and common transaction segments.
 */
public final class X12Catalog {
    public static final String DEFAULT_RELEASE = "00401";

    private X12Catalog() {
    }

    public static ReleaseCatalog createDefault() {
        ReleaseCatalog cat = new ReleaseCatalog(DEFAULT_RELEASE);

        registerMessages(cat);
        registerQualifiers(cat);
        registerEnvelopeSegments(cat);
        registerCommonSegments(cat);
        registerLoopRules(cat);

        return cat;
    }

    private static void registerMessages(ReleaseCatalog cat) {
        cat.addMessage(new MessageDescriptor("204", "Motor Carrier Load Tender", "Shipment tender request sent to a motor carrier"));
        cat.addMessage(new MessageDescriptor("210", "Motor Carrier Freight Details and Invoice", "Freight charges and shipment invoice details"));
        cat.addMessage(new MessageDescriptor("214", "Transportation Carrier Shipment Status", "Shipment pickup, transit, and delivery status updates"));
        cat.addMessage(new MessageDescriptor("270", "Eligibility, Coverage or Benefit Inquiry", "Healthcare eligibility verification request"));
        cat.addMessage(new MessageDescriptor("271", "Eligibility, Coverage or Benefit Information", "Healthcare eligibility verification response"));
        cat.addMessage(new MessageDescriptor("810", "Invoice", "Billing invoice for goods shipped or services rendered"));
        cat.addMessage(new MessageDescriptor("812", "Credit/Debit Adjustment", "Notification of billing adjustment or claim"));
        cat.addMessage(new MessageDescriptor("820", "Payment Order/Remittance Advice", "Payment instructions and remittance breakdown"));
        cat.addMessage(new MessageDescriptor("832", "Price/Sales Catalog", "Product catalog and pricing information"));
        cat.addMessage(new MessageDescriptor("834", "Benefit Enrollment and Maintenance", "Member enrollment and coverage maintenance"));
        cat.addMessage(new MessageDescriptor("835", "Health Care Claim Payment/Advice", "Healthcare claim payment and remittance advice"));
        cat.addMessage(new MessageDescriptor("837", "Health Care Claim", "Healthcare claim submission"));
        cat.addMessage(new MessageDescriptor("846", "Inventory Inquiry/Advice", "Inventory levels and availability update"));
        cat.addMessage(new MessageDescriptor("850", "Purchase Order", "Order for goods or services placed by a buyer"));
        cat.addMessage(new MessageDescriptor("855", "Purchase Order Acknowledgment", "Seller confirmation or change notice for a purchase order"));
        cat.addMessage(new MessageDescriptor("856", "Ship Notice/Manifest", "Advance ship notice detailing packaging and contents"));
        cat.addMessage(new MessageDescriptor("860", "Purchase Order Change Request", "Buyer-initiated modification to an existing purchase order"));
        cat.addMessage(new MessageDescriptor("865", "Purchase Order Change Acknowledgment", "Seller response to a purchase order change request"));
        cat.addMessage(new MessageDescriptor("940", "Warehouse Shipping Order", "Instruction to a warehouse to ship goods"));
        cat.addMessage(new MessageDescriptor("945", "Warehouse Shipping Advice", "Confirmation of shipment dispatched from a warehouse"));
        cat.addMessage(new MessageDescriptor("997", "Functional Acknowledgment", "Syntax validation acknowledgment for a functional group"));
        cat.addMessage(new MessageDescriptor("999", "Implementation Acknowledgment", "HIPAA implementation guide acknowledgment"));
    }

    private static void registerQualifiers(ReleaseCatalog cat) {
        QualifierTable entityId = cat.getOrCreateQualifier("98");
        entityId.put("BT", "Bill-to-Party");
        entityId.put("BY", "Buying Party (Purchaser)");
        entityId.put("CA", "Carrier");
        entityId.put("DA", "Delivery Address");
        entityId.put("FA", "Facility");
        entityId.put("IL", "Insured or Subscriber");
        entityId.put("PR", "Payer");
        entityId.put("QC", "Patient");
        entityId.put("RE", "Party to Receive Commercial Invoice Remittance");
        entityId.put("RI", "Remit To");
        entityId.put("SE", "Selling Party");
        entityId.put("SF", "Ship From");
        entityId.put("SN", "Store");
        entityId.put("ST", "Ship To");
        entityId.put("SU", "Supplier/Manufacturer");
        entityId.put("VN", "Vendor");
        entityId.put("WH", "Warehouse");
        entityId.put("85", "Billing Provider");
        entityId.put("87", "Pay-to Provider");

        QualifierTable refQual = cat.getOrCreateQualifier("128");
        refQual.put("BM", "Bill of Lading Number");
        refQual.put("CN", "Carrier's Reference Number (PRO/Invoice)");
        refQual.put("CO", "Customer Order Number");
        refQual.put("CR", "Customer Reference Number");
        refQual.put("DP", "Department Number");
        refQual.put("IA", "Internal Vendor Number");
        refQual.put("IV", "Seller's Invoice Number");
        refQual.put("MA", "Ship Notice/Manifest Number");
        refQual.put("ON", "Dealer Order Number");
        refQual.put("PK", "Packing List Number");
        refQual.put("PO", "Purchase Order Number");
        refQual.put("SI", "Shipper's Identifying Number");
        refQual.put("TN", "Transaction Reference Number");
        refQual.put("VR", "Vendor ID Number");
        refQual.put("ZZ", "Mutually Defined");

        QualifierTable dateQual = cat.getOrCreateQualifier("374");
        dateQual.put("001", "Cancel After");
        dateQual.put("002", "Delivery Requested");
        dateQual.put("003", "Invoice");
        dateQual.put("004", "Purchase Order");
        dateQual.put("007", "Effective");
        dateQual.put("010", "Requested Ship");
        dateQual.put("011", "Shipped");
        dateQual.put("015", "Promotion Start");
        dateQual.put("017", "Estimated Delivery");
        dateQual.put("037", "Ship Not Before");
        dateQual.put("038", "Ship No Later");
        dateQual.put("067", "Current Schedule Delivery");
        dateQual.put("097", "Transaction Creation");
        dateQual.put("118", "Requested Pick-up");
        dateQual.put("196", "Start");
        dateQual.put("197", "End");

        QualifierTable prodQual = cat.getOrCreateQualifier("235");
        prodQual.put("BP", "Buyer's Part Number");
        prodQual.put("CB", "Buyer's Catalog Number");
        prodQual.put("EN", "EAN/UCC-13");
        prodQual.put("IN", "Buyer's Item Number");
        prodQual.put("MG", "Manufacturer's Part Number");
        prodQual.put("SK", "Stock Keeping Unit (SKU)");
        prodQual.put("UK", "UPC/EAN Case Code (2-5-5)");
        prodQual.put("UP", "UPC Consumer Package Code");
        prodQual.put("VN", "Vendor's (Seller's) Item Number");
        prodQual.put("VP", "Vendor's (Seller's) Part Number");

        QualifierTable uom = cat.getOrCreateQualifier("355");
        uom.put("BX", "Box");
        uom.put("CA", "Case");
        uom.put("CT", "Carton");
        uom.put("DZ", "Dozen");
        uom.put("EA", "Each");
        uom.put("FT", "Foot");
        uom.put("GA", "Gallon");
        uom.put("GR", "Gram");
        uom.put("KG", "Kilogram");
        uom.put("LB", "Pound");
        uom.put("LT", "Liter");
        uom.put("MR", "Meter");
        uom.put("OZ", "Ounce");
        uom.put("PC", "Piece");
        uom.put("PK", "Package");
        uom.put("PL", "Pallet/Unit Load");
        uom.put("PR", "Pair");
        uom.put("RL", "Roll");
        uom.put("ST", "Set");
        uom.put("UN", "Unit");

        QualifierTable poPurpose = cat.getOrCreateQualifier("353");
        poPurpose.put("00", "Original");
        poPurpose.put("01", "Cancellation");
        poPurpose.put("04", "Change");
        poPurpose.put("05", "Replace");
        poPurpose.put("06", "Confirmation");
        poPurpose.put("07", "Duplicate");
        poPurpose.put("18", "Reissue");

        QualifierTable poType = cat.getOrCreateQualifier("92");
        poType.put("SA", "Stand-alone Order");
        poType.put("NE", "New Order");
        poType.put("DS", "Drop Ship");
        poType.put("BK", "Blanket Order");
        poType.put("RL", "Release or Delivery Order");
        poType.put("RO", "Rush Order");
        poType.put("SO", "Shipped Order");

        QualifierTable idCodeQual = cat.getOrCreateQualifier("66");
        idCodeQual.put("1", "D-U-N-S Number");
        idCodeQual.put("9", "D-U-N-S+4");
        idCodeQual.put("12", "Phone Number");
        idCodeQual.put("14", "D-U-N-S Plus Suffix");
        idCodeQual.put("91", "Assigned by Seller");
        idCodeQual.put("92", "Assigned by Buyer");
        idCodeQual.put("93", "Code assigned by the organization originating the transaction set");
        idCodeQual.put("94", "Code assigned by the organization that is the ultimate destination");
        idCodeQual.put("FI", "Federal Taxpayer's ID");
        idCodeQual.put("NPI", "National Provider Identifier");
        idCodeQual.put("UL", "Global Location Number (GLN)");
        idCodeQual.put("XX", "CMS National Provider Identifier");
        idCodeQual.put("ZZ", "Mutually Defined");

        QualifierTable commQual = cat.getOrCreateQualifier("365");
        commQual.put("EM", "Electronic Mail");
        commQual.put("FX", "Facsimile");
        commQual.put("TE", "Telephone");
        commQual.put("UR", "Uniform Resource Locator (URL)");
        commQual.put("WP", "Work Phone Number");

        QualifierTable ackCode = cat.getOrCreateQualifier("715");
        ackCode.put("A", "Accepted");
        ackCode.put("E", "Accepted, But Errors Were Noted");
        ackCode.put("M", "Rejected, Message Authentication Code Failed");
        ackCode.put("P", "Partially Accepted");
        ackCode.put("R", "Rejected");
        ackCode.put("W", "Rejected, Assurance Failed Validity Tests");
        ackCode.put("X", "Rejected, Content After Decryption Could Not Be Analyzed");

        QualifierTable hlLevel = cat.getOrCreateQualifier("735");
        hlLevel.put("S", "Shipment");
        hlLevel.put("O", "Order");
        hlLevel.put("P", "Pack");
        hlLevel.put("T", "Tare");
        hlLevel.put("I", "Item");
        hlLevel.put("20", "Information Source");
        hlLevel.put("21", "Information Receiver");
        hlLevel.put("22", "Subscriber");
        hlLevel.put("23", "Dependent");
    }

    private static void registerEnvelopeSegments(ReleaseCatalog cat) {
        cat.addSegment(new SegmentBlueprint("ISA", "Interchange Control Header", "Starts and identifies an interchange of one or more functional groups", 1)
                .addField(FieldBlueprint.simple("01", "Authorization Information Qualifier", "ID", true, 2, 2)
                        .withCode("00", "No Authorization Information Present")
                        .withCode("03", "Additional Data Identification"))
                .addField(FieldBlueprint.simple("02", "Authorization Information", "AN", true, 10, 10))
                .addField(FieldBlueprint.simple("03", "Security Information Qualifier", "ID", true, 2, 2)
                        .withCode("00", "No Security Information Present")
                        .withCode("01", "Password"))
                .addField(FieldBlueprint.simple("04", "Security Information", "AN", true, 10, 10))
                .addField(FieldBlueprint.simple("05", "Interchange ID Qualifier (Sender)", "ID", true, 2, 2)
                        .withCode("01", "Duns (Dun & Bradstreet)")
                        .withCode("08", "UCC EDI Comm ID")
                        .withCode("12", "Phone")
                        .withCode("14", "Duns Plus Suffix")
                        .withCode("ZZ", "Mutually Defined"))
                .addField(FieldBlueprint.simple("06", "Interchange Sender ID", "AN", true, 15, 15))
                .addField(FieldBlueprint.simple("07", "Interchange ID Qualifier (Receiver)", "ID", true, 2, 2)
                        .withCode("01", "Duns (Dun & Bradstreet)")
                        .withCode("08", "UCC EDI Comm ID")
                        .withCode("12", "Phone")
                        .withCode("14", "Duns Plus Suffix")
                        .withCode("ZZ", "Mutually Defined"))
                .addField(FieldBlueprint.simple("08", "Interchange Receiver ID", "AN", true, 15, 15))
                .addField(FieldBlueprint.simple("09", "Interchange Date", "DT", true, 6, 6))
                .addField(FieldBlueprint.simple("10", "Interchange Time", "TM", true, 4, 4))
                .addField(FieldBlueprint.simple("11", "Repetition / Standards ID", "ID", true, 1, 1))
                .addField(FieldBlueprint.simple("12", "Interchange Control Version Number", "ID", true, 5, 5))
                .addField(FieldBlueprint.simple("13", "Interchange Control Number", "N0", true, 9, 9))
                .addField(FieldBlueprint.simple("14", "Acknowledgment Requested", "ID", true, 1, 1)
                        .withCode("0", "No Acknowledgment Requested")
                        .withCode("1", "Interchange Acknowledgment Requested"))
                .addField(FieldBlueprint.simple("15", "Usage Indicator", "ID", true, 1, 1)
                        .withCode("P", "Production Data")
                        .withCode("T", "Test Data")
                        .withCode("I", "Information"))
                .addField(FieldBlueprint.simple("16", "Component Element Separator", "AN", true, 1, 1)));

        cat.addSegment(new SegmentBlueprint("GS", "Functional Group Header", "Indicates the beginning of a functional group", 1)
                .addField(FieldBlueprint.simple("01", "Functional Identifier Code", "ID", true, 2, 2)
                        .withCode("PO", "Purchase Order (850)")
                        .withCode("PR", "Purchase Order Acknowledgment (855)")
                        .withCode("SH", "Ship Notice/Manifest (856)")
                        .withCode("IN", "Invoice (810)")
                        .withCode("FA", "Functional Acknowledgment (997)")
                        .withCode("HC", "Health Care Claim (837)")
                        .withCode("HP", "Health Care Claim Payment (835)")
                        .withCode("HS", "Eligibility Inquiry (270)")
                        .withCode("HB", "Eligibility Response (271)")
                        .withCode("BE", "Benefit Enrollment (834)")
                        .withCode("SM", "Motor Carrier Load Tender (204)")
                        .withCode("QM", "Shipment Status (214)")
                        .withCode("OW", "Warehouse Shipping Order (940)")
                        .withCode("SW", "Warehouse Shipping Advice (945)"))
                .addField(FieldBlueprint.simple("02", "Application Sender's Code", "AN", true, 2, 15))
                .addField(FieldBlueprint.simple("03", "Application Receiver's Code", "AN", true, 2, 15))
                .addField(FieldBlueprint.simple("04", "Date", "DT", true, 6, 8))
                .addField(FieldBlueprint.simple("05", "Time", "TM", true, 4, 8))
                .addField(FieldBlueprint.simple("06", "Group Control Number", "N0", true, 1, 9))
                .addField(FieldBlueprint.simple("07", "Responsible Agency Code", "ID", true, 1, 2)
                        .withCode("X", "Accredited Standards Committee X12")
                        .withCode("T", "Transportation Data Coordinating Committee"))
                .addField(FieldBlueprint.simple("08", "Version / Release / Industry ID Code", "AN", true, 1, 12)));

        cat.addSegment(new SegmentBlueprint("ST", "Transaction Set Header", "Starts a transaction set and assigns a control number", 1)
                .addField(FieldBlueprint.simple("01", "Transaction Set Identifier Code", "ID", true, 3, 3))
                .addField(FieldBlueprint.simple("02", "Transaction Set Control Number", "AN", true, 4, 9))
                .addField(FieldBlueprint.simple("03", "Implementation Convention Reference", "AN", false, 1, 35)));

        cat.addSegment(new SegmentBlueprint("SE", "Transaction Set Trailer", "Ends a transaction set and gives segment count", 1)
                .addField(FieldBlueprint.simple("01", "Number of Included Segments", "N0", true, 1, 10))
                .addField(FieldBlueprint.simple("02", "Transaction Set Control Number", "AN", true, 4, 9)));

        cat.addSegment(new SegmentBlueprint("GE", "Functional Group Trailer", "Ends a functional group and reports transaction set count", 1)
                .addField(FieldBlueprint.simple("01", "Number of Transaction Sets Included", "N0", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Group Control Number", "N0", true, 1, 9)));

        cat.addSegment(new SegmentBlueprint("IEA", "Interchange Control Trailer", "Ends an interchange envelope", 1)
                .addField(FieldBlueprint.simple("01", "Number of Included Functional Groups", "N0", true, 1, 5))
                .addField(FieldBlueprint.simple("02", "Interchange Control Number", "N0", true, 9, 9)));
    }

    private static void registerCommonSegments(ReleaseCatalog cat) {
        cat.addSegment(new SegmentBlueprint("BEG", "Beginning Segment for Purchase Order", "Identifies the purpose, type, number, and date of a purchase order", 1)
                .addField(FieldBlueprint.qualifier("01", "Transaction Set Purpose Code", true, 2, 2, "353"))
                .addField(FieldBlueprint.qualifier("02", "Purchase Order Type Code", true, 2, 2, "92"))
                .addField(FieldBlueprint.simple("03", "Purchase Order Number", "AN", true, 1, 22))
                .addField(FieldBlueprint.simple("04", "Release Number", "AN", false, 1, 30))
                .addField(FieldBlueprint.simple("05", "Date", "DT", true, 8, 8))
                .addField(FieldBlueprint.simple("06", "Contract Number", "AN", false, 1, 30)));

        cat.addSegment(new SegmentBlueprint("BAK", "Beginning Segment for Purchase Order Acknowledgment", "Identifies purpose, acknowledgment type, and PO reference", 1)
                .addField(FieldBlueprint.qualifier("01", "Transaction Set Purpose Code", true, 2, 2, "353"))
                .addField(FieldBlueprint.simple("02", "Acknowledgment Type", "ID", true, 2, 2)
                        .withCode("AC", "Acknowledge - With Detail and Change")
                        .withCode("AD", "Acknowledge - With Detail, No Change")
                        .withCode("AK", "Acknowledge - No Detail or Change")
                        .withCode("RD", "Reject with Detail")
                        .withCode("RJ", "Rejected - No Detail"))
                .addField(FieldBlueprint.simple("03", "Purchase Order Number", "AN", true, 1, 22))
                .addField(FieldBlueprint.simple("04", "Date", "DT", true, 8, 8)));

        cat.addSegment(new SegmentBlueprint("BIG", "Beginning Segment for Invoice", "Identifies invoice date, number, and purchase order reference", 1)
                .addField(FieldBlueprint.simple("01", "Invoice Date", "DT", true, 8, 8))
                .addField(FieldBlueprint.simple("02", "Invoice Number", "AN", true, 1, 22))
                .addField(FieldBlueprint.simple("03", "Purchase Order Date", "DT", false, 8, 8))
                .addField(FieldBlueprint.simple("04", "Purchase Order Number", "AN", false, 1, 22))
                .addField(FieldBlueprint.simple("05", "Release Number", "AN", false, 1, 30))
                .addField(FieldBlueprint.simple("06", "Change Order Sequence Number", "AN", false, 1, 8))
                .addField(FieldBlueprint.simple("07", "Transaction Type Code", "ID", false, 2, 2)
                        .withCode("DR", "Debit Memo")
                        .withCode("CR", "Credit Memo")
                        .withCode("DI", "Debit Invoice")));

        cat.addSegment(new SegmentBlueprint("BSN", "Beginning Segment for Ship Notice", "Identifies purpose, shipment ID, date, and time of an ASN", 1)
                .addField(FieldBlueprint.qualifier("01", "Transaction Set Purpose Code", true, 2, 2, "353"))
                .addField(FieldBlueprint.simple("02", "Shipment Identification", "AN", true, 2, 30))
                .addField(FieldBlueprint.simple("03", "Date", "DT", true, 8, 8))
                .addField(FieldBlueprint.simple("04", "Time", "TM", true, 4, 8))
                .addField(FieldBlueprint.simple("05", "Hierarchical Structure Code", "ID", false, 4, 4)));

        cat.addSegment(new SegmentBlueprint("BHT", "Beginning of Hierarchical Transaction", "Identifies structure and purpose of HIPAA transaction", 1)
                .addField(FieldBlueprint.simple("01", "Hierarchical Structure Code", "ID", true, 4, 4))
                .addField(FieldBlueprint.qualifier("02", "Transaction Set Purpose Code", true, 2, 2, "353"))
                .addField(FieldBlueprint.simple("03", "Reference Identification", "AN", false, 1, 50))
                .addField(FieldBlueprint.simple("04", "Date", "DT", false, 8, 8))
                .addField(FieldBlueprint.simple("05", "Time", "TM", false, 4, 8)));

        cat.addSegment(new SegmentBlueprint("CUR", "Currency", "Specifies the currency used in the transaction", 1)
                .addField(FieldBlueprint.qualifier("01", "Entity Identifier Code", true, 2, 3, "98"))
                .addField(FieldBlueprint.simple("02", "Currency Code", "ID", true, 3, 3))
                .addField(FieldBlueprint.simple("03", "Exchange Rate", "R", false, 4, 10)));

        cat.addSegment(new SegmentBlueprint("REF", "Reference Identification", "Specifies identifying reference information", 100)
                .addField(FieldBlueprint.qualifier("01", "Reference Identification Qualifier", true, 2, 3, "128"))
                .addField(FieldBlueprint.simple("02", "Reference Identification", "AN", false, 1, 50))
                .addField(FieldBlueprint.simple("03", "Description", "AN", false, 1, 80)));

        cat.addSegment(new SegmentBlueprint("PER", "Administrative Communications Contact", "Identifies a person or office and contact numbers", 10)
                .addField(FieldBlueprint.simple("01", "Contact Function Code", "ID", true, 2, 2)
                        .withCode("IC", "Information Contact")
                        .withCode("BD", "Buyer Name or Department")
                        .withCode("OC", "Order Contact")
                        .withCode("CN", "General Contact"))
                .addField(FieldBlueprint.simple("02", "Name", "AN", false, 1, 60))
                .addField(FieldBlueprint.qualifier("03", "Communication Number Qualifier", false, 2, 2, "365"))
                .addField(FieldBlueprint.simple("04", "Communication Number", "AN", false, 1, 80))
                .addField(FieldBlueprint.qualifier("05", "Communication Number Qualifier 2", false, 2, 2, "365"))
                .addField(FieldBlueprint.simple("06", "Communication Number 2", "AN", false, 1, 80)));

        cat.addSegment(new SegmentBlueprint("DTM", "Date/Time Reference", "Specifies pertinent dates and times", 100)
                .addField(FieldBlueprint.qualifier("01", "Date/Time Qualifier", true, 3, 3, "374"))
                .addField(FieldBlueprint.simple("02", "Date", "DT", false, 8, 8))
                .addField(FieldBlueprint.simple("03", "Time", "TM", false, 4, 8))
                .addField(FieldBlueprint.simple("04", "Time Code", "ID", false, 2, 2)));

        cat.addSegment(new SegmentBlueprint("FOB", "F.O.B. Related Instructions", "Specifies transportation payment terms and location", 10)
                .addField(FieldBlueprint.simple("01", "Shipment Method of Payment", "ID", true, 2, 2)
                        .withCode("CC", "Collect")
                        .withCode("PP", "Prepaid (by Seller)")
                        .withCode("DF", "Defined by Buyer and Seller")
                        .withCode("TP", "Third Party Pay"))
                .addField(FieldBlueprint.simple("02", "Location Qualifier", "ID", false, 1, 2))
                .addField(FieldBlueprint.simple("03", "Description", "AN", false, 1, 80)));

        cat.addSegment(new SegmentBlueprint("ITD", "Terms of Sale/Deferred Terms of Sale", "Specifies payment terms and discounts", 10)
                .addField(FieldBlueprint.simple("01", "Terms Type Code", "ID", false, 2, 2)
                        .withCode("01", "Basic")
                        .withCode("05", "Discount Not Applicable")
                        .withCode("14", "Previously Agreed Upon"))
                .addField(FieldBlueprint.simple("02", "Terms Basis Date Code", "ID", false, 1, 2))
                .addField(FieldBlueprint.simple("03", "Terms Discount Percent", "R", false, 1, 6))
                .addField(FieldBlueprint.simple("05", "Terms Discount Days Due", "N0", false, 1, 3))
                .addField(FieldBlueprint.simple("06", "Terms Net Due Date", "DT", false, 8, 8))
                .addField(FieldBlueprint.simple("07", "Terms Net Days", "N0", false, 1, 3)));

        cat.addSegment(new SegmentBlueprint("N1", "Party Identification", "Identifies a party by type, name, and optional code", 200)
                .addField(FieldBlueprint.qualifier("01", "Entity Identifier Code", true, 2, 3, "98"))
                .addField(FieldBlueprint.simple("02", "Name", "AN", false, 1, 60))
                .addField(FieldBlueprint.qualifier("03", "Identification Code Qualifier", false, 1, 2, "66"))
                .addField(FieldBlueprint.simple("04", "Identification Code", "AN", false, 2, 80)));

        cat.addSegment(new SegmentBlueprint("N2", "Additional Name Information", "Specifies additional party name lines", 2)
                .addField(FieldBlueprint.simple("01", "Name", "AN", true, 1, 60))
                .addField(FieldBlueprint.simple("02", "Name 2", "AN", false, 1, 60)));

        cat.addSegment(new SegmentBlueprint("N3", "Party Location", "Specifies street address information", 2)
                .addField(FieldBlueprint.simple("01", "Address Information", "AN", true, 1, 55))
                .addField(FieldBlueprint.simple("02", "Address Information 2", "AN", false, 1, 55)));

        cat.addSegment(new SegmentBlueprint("N4", "Geographic Location", "Specifies city, state/province, postal code, and country", 1)
                .addField(FieldBlueprint.simple("01", "City Name", "AN", false, 2, 30))
                .addField(FieldBlueprint.simple("02", "State or Province Code", "ID", false, 2, 2))
                .addField(FieldBlueprint.simple("03", "Postal Code", "ID", false, 3, 15))
                .addField(FieldBlueprint.simple("04", "Country Code", "ID", false, 2, 3)));

        cat.addSegment(new SegmentBlueprint("NM1", "Individual or Organizational Name", "Identifies an individual or organization in HIPAA sets", 200)
                .addField(FieldBlueprint.qualifier("01", "Entity Identifier Code", true, 2, 3, "98"))
                .addField(FieldBlueprint.simple("02", "Entity Type Qualifier", "ID", true, 1, 1)
                        .withCode("1", "Person")
                        .withCode("2", "Non-Person Entity"))
                .addField(FieldBlueprint.simple("03", "Name Last or Organization Name", "AN", false, 1, 60))
                .addField(FieldBlueprint.simple("04", "Name First", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("05", "Name Middle", "AN", false, 1, 25))
                .addField(FieldBlueprint.simple("06", "Name Prefix", "AN", false, 1, 10))
                .addField(FieldBlueprint.simple("07", "Name Suffix", "AN", false, 1, 10))
                .addField(FieldBlueprint.qualifier("08", "Identification Code Qualifier", false, 1, 2, "66"))
                .addField(FieldBlueprint.simple("09", "Identification Code", "AN", false, 2, 80)));

        cat.addSegment(new SegmentBlueprint("N9", "Extended Reference Information", "Transmits identifying numbers and descriptions", 100)
                .addField(FieldBlueprint.qualifier("01", "Reference Identification Qualifier", true, 2, 3, "128"))
                .addField(FieldBlueprint.simple("02", "Reference Identification", "AN", false, 1, 50))
                .addField(FieldBlueprint.simple("03", "Free-form Description", "AN", false, 1, 45)));

        cat.addSegment(new SegmentBlueprint("MSG", "Message Text", "Provides free-form message text", 100)
                .addField(FieldBlueprint.simple("01", "Free-Form Message Text", "AN", true, 1, 264)));

        cat.addSegment(new SegmentBlueprint("PO1", "Baseline Item Data", "Specifies basic purchase order line item data", 100000)
                .addField(FieldBlueprint.simple("01", "Assigned Identification", "AN", false, 1, 20))
                .addField(FieldBlueprint.simple("02", "Quantity Ordered", "R", false, 1, 15))
                .addField(FieldBlueprint.qualifier("03", "Unit or Basis for Measurement Code", false, 2, 2, "355"))
                .addField(FieldBlueprint.simple("04", "Unit Price", "R", false, 1, 17))
                .addField(FieldBlueprint.simple("05", "Basis of Unit Price Code", "ID", false, 2, 2))
                .addField(FieldBlueprint.qualifier("06", "Product/Service ID Qualifier", false, 2, 2, "235"))
                .addField(FieldBlueprint.simple("07", "Product/Service ID", "AN", false, 1, 48))
                .addField(FieldBlueprint.qualifier("08", "Product/Service ID Qualifier 2", false, 2, 2, "235"))
                .addField(FieldBlueprint.simple("09", "Product/Service ID 2", "AN", false, 1, 48)));

        cat.addSegment(new SegmentBlueprint("IT1", "Baseline Item Data (Invoice)", "Specifies line item details on an invoice", 200000)
                .addField(FieldBlueprint.simple("01", "Assigned Identification", "AN", false, 1, 20))
                .addField(FieldBlueprint.simple("02", "Quantity Invoiced", "R", false, 1, 15))
                .addField(FieldBlueprint.qualifier("03", "Unit or Basis for Measurement Code", false, 2, 2, "355"))
                .addField(FieldBlueprint.simple("04", "Unit Price", "R", false, 1, 17))
                .addField(FieldBlueprint.simple("05", "Basis of Unit Price Code", "ID", false, 2, 2))
                .addField(FieldBlueprint.qualifier("06", "Product/Service ID Qualifier", false, 2, 2, "235"))
                .addField(FieldBlueprint.simple("07", "Product/Service ID", "AN", false, 1, 48))
                .addField(FieldBlueprint.qualifier("08", "Product/Service ID Qualifier 2", false, 2, 2, "235"))
                .addField(FieldBlueprint.simple("09", "Product/Service ID 2", "AN", false, 1, 48)));

        cat.addSegment(new SegmentBlueprint("ACK", "Line Item Acknowledgment", "Acknowledges a specific line item status and quantity", 104)
                .addField(FieldBlueprint.simple("01", "Line Item Status Code", "ID", true, 2, 2)
                        .withCode("IA", "Item Accepted")
                        .withCode("IB", "Item Backordered")
                        .withCode("IC", "Item Accepted - Changes Made")
                        .withCode("IQ", "Item Accepted - Quantity Changed")
                        .withCode("IR", "Item Rejected"))
                .addField(FieldBlueprint.simple("02", "Quantity", "R", false, 1, 15))
                .addField(FieldBlueprint.qualifier("03", "Unit or Basis for Measurement Code", false, 2, 2, "355"))
                .addField(FieldBlueprint.qualifier("04", "Date/Time Qualifier", false, 3, 3, "374"))
                .addField(FieldBlueprint.simple("05", "Date", "DT", false, 8, 8)));

        cat.addSegment(new SegmentBlueprint("PID", "Product/Item Description", "Describes a product or process in coded or free-form format", 1000)
                .addField(FieldBlueprint.simple("01", "Item Description Type", "ID", true, 1, 1)
                        .withCode("F", "Free-form")
                        .withCode("S", "Structured")
                        .withCode("X", "Semi-structured"))
                .addField(FieldBlueprint.simple("02", "Product/Process Characteristic Code", "ID", false, 2, 3))
                .addField(FieldBlueprint.simple("03", "Agency Qualifier Code", "ID", false, 2, 2))
                .addField(FieldBlueprint.simple("04", "Product Description Code", "AN", false, 1, 12))
                .addField(FieldBlueprint.simple("05", "Description", "AN", false, 1, 80)));

        cat.addSegment(new SegmentBlueprint("QTY", "Quantity", "Specifies quantity information", 100)
                .addField(FieldBlueprint.simple("01", "Quantity Qualifier", "ID", true, 2, 2))
                .addField(FieldBlueprint.simple("02", "Quantity", "R", false, 1, 15))
                .addField(FieldBlueprint.qualifier("03", "Composite Unit of Measure", false, 2, 2, "355")));

        cat.addSegment(new SegmentBlueprint("AMT", "Monetary Amount", "Indicates a monetary amount", 100)
                .addField(FieldBlueprint.simple("01", "Amount Qualifier Code", "ID", true, 1, 3))
                .addField(FieldBlueprint.simple("02", "Monetary Amount", "R", true, 1, 18)));

        cat.addSegment(new SegmentBlueprint("TDS", "Total Monetary Value Summary", "Specifies total invoice monetary amounts", 1)
                .addField(FieldBlueprint.simple("01", "Amount (Total Invoice, implied 2 decimals)", "N2", true, 1, 15))
                .addField(FieldBlueprint.simple("02", "Amount Subject to Terms Discount", "N2", false, 1, 15))
                .addField(FieldBlueprint.simple("03", "Discounted Amount Due", "N2", false, 1, 15))
                .addField(FieldBlueprint.simple("04", "Terms Discount Amount", "N2", false, 1, 15)));

        cat.addSegment(new SegmentBlueprint("HL", "Hierarchical Level", "Identifies dependencies among content within a transaction", 200000)
                .addField(FieldBlueprint.simple("01", "Hierarchical ID Number", "AN", true, 1, 12))
                .addField(FieldBlueprint.simple("02", "Hierarchical Parent ID Number", "AN", false, 1, 12))
                .addField(FieldBlueprint.qualifier("03", "Hierarchical Level Code", true, 1, 2, "735"))
                .addField(FieldBlueprint.simple("04", "Hierarchical Child Code", "ID", false, 1, 1)
                        .withCode("0", "No Subordinate HL Segment")
                        .withCode("1", "Additional Subordinate HL Data")));

        cat.addSegment(new SegmentBlueprint("LIN", "Item Identification", "Specifies basic item identification data", 1000)
                .addField(FieldBlueprint.simple("01", "Assigned Identification", "AN", false, 1, 20))
                .addField(FieldBlueprint.qualifier("02", "Product/Service ID Qualifier", true, 2, 2, "235"))
                .addField(FieldBlueprint.simple("03", "Product/Service ID", "AN", true, 1, 48))
                .addField(FieldBlueprint.qualifier("04", "Product/Service ID Qualifier 2", false, 2, 2, "235"))
                .addField(FieldBlueprint.simple("05", "Product/Service ID 2", "AN", false, 1, 48)));

        cat.addSegment(new SegmentBlueprint("SN1", "Item Detail (Shipment)", "Specifies shipped quantities and unit of measure", 1000)
                .addField(FieldBlueprint.simple("01", "Assigned Identification", "AN", false, 1, 20))
                .addField(FieldBlueprint.simple("02", "Number of Units Shipped", "R", true, 1, 10))
                .addField(FieldBlueprint.qualifier("03", "Unit or Basis for Measurement Code", true, 2, 2, "355"))
                .addField(FieldBlueprint.simple("04", "Quantity Shipped to Date", "R", false, 1, 15)));

        cat.addSegment(new SegmentBlueprint("TD1", "Carrier Details (Quantity and Weight)", "Specifies transportation packaging and weight", 20)
                .addField(FieldBlueprint.simple("01", "Packaging Code", "AN", false, 3, 5))
                .addField(FieldBlueprint.simple("02", "Lading Quantity", "N0", false, 1, 7))
                .addField(FieldBlueprint.simple("06", "Weight Qualifier", "ID", false, 1, 2))
                .addField(FieldBlueprint.simple("07", "Weight", "R", false, 1, 10))
                .addField(FieldBlueprint.qualifier("08", "Unit or Basis for Measurement Code", false, 2, 2, "355")));

        cat.addSegment(new SegmentBlueprint("TD5", "Carrier Details (Routing Sequence)", "Specifies carrier routing and SCAC code", 12)
                .addField(FieldBlueprint.simple("01", "Routing Sequence Code", "ID", false, 1, 2))
                .addField(FieldBlueprint.qualifier("02", "Identification Code Qualifier", false, 1, 2, "66"))
                .addField(FieldBlueprint.simple("03", "Identification Code (SCAC)", "AN", false, 2, 80))
                .addField(FieldBlueprint.simple("04", "Transportation Method/Type Code", "ID", false, 1, 2))
                .addField(FieldBlueprint.simple("05", "Routing", "AN", false, 1, 35)));

        cat.addSegment(new SegmentBlueprint("MAN", "Marks and Numbers", "Identifies shipping marks, SSCC-18, or container numbers", 100)
                .addField(FieldBlueprint.simple("01", "Marks and Numbers Qualifier", "ID", true, 1, 2)
                        .withCode("GM", "SSCC-18 and Application Identifier")
                        .withCode("CP", "Carrier-Assigned Package ID"))
                .addField(FieldBlueprint.simple("02", "Marks and Numbers", "AN", true, 1, 48)));

        cat.addSegment(new SegmentBlueprint("CAD", "Carrier Detail", "Specifies transportation details for an invoice", 10)
                .addField(FieldBlueprint.simple("01", "Transportation Method/Type Code", "ID", false, 1, 2))
                .addField(FieldBlueprint.simple("04", "Standard Carrier Alpha Code (SCAC)", "AN", false, 2, 4))
                .addField(FieldBlueprint.simple("05", "Routing", "AN", false, 1, 35)));

        cat.addSegment(new SegmentBlueprint("SAC", "Service, Promotion, Allowance, or Charge", "Specifies allowances or charges applied to order/invoice", 25)
                .addField(FieldBlueprint.simple("01", "Allowance or Charge Indicator", "ID", true, 1, 1)
                        .withCode("A", "Allowance")
                        .withCode("C", "Charge")
                        .withCode("N", "No Allowance or Charge"))
                .addField(FieldBlueprint.simple("02", "Service, Promotion, Allowance, or Charge Code", "ID", false, 4, 4))
                .addField(FieldBlueprint.simple("05", "Amount", "N2", false, 1, 15))
                .addField(FieldBlueprint.simple("15", "Description", "AN", false, 1, 80)));

        cat.addSegment(new SegmentBlueprint("TXI", "Tax Information", "Specifies tax type, amount, and rate", 10)
                .addField(FieldBlueprint.simple("01", "Tax Type Code", "ID", true, 2, 2))
                .addField(FieldBlueprint.simple("02", "Monetary Amount", "R", false, 1, 18))
                .addField(FieldBlueprint.simple("03", "Percent", "R", false, 1, 10)));

        cat.addSegment(new SegmentBlueprint("CTT", "Transaction Totals", "Transmits hash total and line item count", 1)
                .addField(FieldBlueprint.simple("01", "Number of Line Items", "N0", true, 1, 6))
                .addField(FieldBlueprint.simple("02", "Hash Total", "R", false, 1, 10)));

        cat.addSegment(new SegmentBlueprint("AK1", "Functional Group Response Header", "Identifies the functional group being acknowledged", 1)
                .addField(FieldBlueprint.simple("01", "Functional Identifier Code", "ID", true, 2, 2))
                .addField(FieldBlueprint.simple("02", "Group Control Number", "N0", true, 1, 9)));

        cat.addSegment(new SegmentBlueprint("AK2", "Transaction Set Response Header", "Identifies the transaction set being acknowledged", 1000)
                .addField(FieldBlueprint.simple("01", "Transaction Set Identifier Code", "ID", true, 3, 3))
                .addField(FieldBlueprint.simple("02", "Transaction Set Control Number", "AN", true, 4, 9)));

        cat.addSegment(new SegmentBlueprint("AK5", "Transaction Set Response Trailer", "Reports acceptance or rejection of a transaction set", 1)
                .addField(FieldBlueprint.qualifier("01", "Transaction Set Acknowledgment Code", true, 1, 1, "715")));

        cat.addSegment(new SegmentBlueprint("AK9", "Functional Group Response Trailer", "Reports status and counts for the acknowledged group", 1)
                .addField(FieldBlueprint.qualifier("01", "Functional Group Acknowledge Code", true, 1, 1, "715"))
                .addField(FieldBlueprint.simple("02", "Number of Transaction Sets Included", "N0", true, 1, 6))
                .addField(FieldBlueprint.simple("03", "Number of Received Transaction Sets", "N0", true, 1, 6))
                .addField(FieldBlueprint.simple("04", "Number of Accepted Transaction Sets", "N0", true, 1, 6)));

        cat.addSegment(new SegmentBlueprint("CLM", "Claim Information", "Specifies identifying information for a healthcare claim", 100)
                .addField(FieldBlueprint.simple("01", "Claim Submitter's Identifier", "AN", true, 1, 38))
                .addField(FieldBlueprint.simple("02", "Monetary Amount (Total Claim Charge)", "R", false, 1, 18)));

        cat.addSegment(new SegmentBlueprint("DMG", "Demographic Information", "Supplies demographic information such as DOB and gender", 1)
                .addField(FieldBlueprint.simple("01", "Date Time Period Format Qualifier", "ID", false, 2, 3))
                .addField(FieldBlueprint.simple("02", "Date Time Period", "AN", false, 1, 35))
                .addField(FieldBlueprint.simple("03", "Gender Code", "ID", false, 1, 1)
                        .withCode("F", "Female")
                        .withCode("M", "Male")
                        .withCode("U", "Unknown")));
    }

    private static void registerLoopRules(ReleaseCatalog cat) {
        LoopRule n1Loop = new LoopRule("N1Loop", "N1", List.of("N2", "N3", "N4", "REF", "PER", "FOB", "TD5"), List.of());
        LoopRule po1Loop = new LoopRule("PO1Loop", "PO1", List.of("PID", "MEA", "QTY", "AMT", "DTM", "REF", "SAC", "ACK", "MSG"), List.of(n1Loop));
        LoopRule it1Loop = new LoopRule("IT1Loop", "IT1", List.of("PID", "TXI", "REF", "DTM", "SAC", "QTY", "AMT"), List.of(n1Loop));
        LoopRule hlLoop = new LoopRule("HLLoop", "HL", List.of("LIN", "SN1", "TD1", "TD5", "REF", "DTM", "MAN", "PID", "QTY", "NM1", "N3", "N4", "CLM", "DMG"), List.of(n1Loop));
        LoopRule ak2Loop = new LoopRule("AK2Loop", "AK2", List.of("AK3", "AK4", "AK5"), List.of());

        cat.setLoops("850", List.of(n1Loop, po1Loop));
        cat.setLoops("855", List.of(n1Loop, po1Loop));
        cat.setLoops("810", List.of(n1Loop, it1Loop));
        cat.setLoops("856", List.of(hlLoop, n1Loop));
        cat.setLoops("997", List.of(ak2Loop));
        cat.setLoops("*", List.of(hlLoop, n1Loop, po1Loop, it1Loop, ak2Loop));
    }
}
