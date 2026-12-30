package com.ediscope.schema;

import com.ediscope.schema.LoopRule.ReleaseCatalog;

/**
 * Original built-in fixed-width 128-byte record definitions for VDA 4905 (511-519) and VDA 4913 (711-719).
 */
public final class VdaCatalog {
    public static final String DEFAULT_RELEASE = "02";

    private VdaCatalog() {
    }

    public static ReleaseCatalog createDefault() {
        ReleaseCatalog cat = new ReleaseCatalog(DEFAULT_RELEASE);

        cat.addMessage(new MessageDescriptor("4905", "VDA 4905 Delivery Call-Off", "Automotive delivery instruction schedule (records 511-519)"));
        cat.addMessage(new MessageDescriptor("4913", "VDA 4913 Shipping Note", "Automotive despatch advice / transport data (records 711-719)"));

        // VDA 4905 (sum of field lengths after 3-char record ID = 125 chars -> total 128 chars)
        cat.addSegment(new SegmentBlueprint("511", "VDA 4905 Header Record", "Delivery call-off interchange header", 1)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Customer Number", "AN", 9))
                .addField(FieldBlueprint.fixed("03", "Supplier Number", "AN", 9))
                .addField(FieldBlueprint.fixed("04", "Transmission Number Old", "N", 5))
                .addField(FieldBlueprint.fixed("05", "Transmission Number New", "N", 5))
                .addField(FieldBlueprint.fixed("06", "Transmission Date (YYMMDD)", "DT", 6))
                .addField(FieldBlueprint.fixed("07", "Initial Date (YYMMDD)", "DT", 6))
                .addField(FieldBlueprint.fixed("08", "Reserved / Blank", "AN", 83)));

        cat.addSegment(new SegmentBlueprint("512", "VDA 4905 Article Header", "Article and unloading point identification", 9999)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Customer Plant", "AN", 3))
                .addField(FieldBlueprint.fixed("03", "Call-Off Number New", "N", 9))
                .addField(FieldBlueprint.fixed("04", "Call-Off Date New", "DT", 6))
                .addField(FieldBlueprint.fixed("05", "Call-Off Number Old", "N", 9))
                .addField(FieldBlueprint.fixed("06", "Call-Off Date Old", "DT", 6))
                .addField(FieldBlueprint.fixed("07", "Customer Article Number", "AN", 22))
                .addField(FieldBlueprint.fixed("08", "Supplier Article Number", "AN", 22))
                .addField(FieldBlueprint.fixed("09", "Order Number", "AN", 12))
                .addField(FieldBlueprint.fixed("10", "Unloading Point", "AN", 5))
                .addField(FieldBlueprint.fixed("11", "Version/Flags/Unit", "AN", 29)));

        cat.addSegment(new SegmentBlueprint("513", "VDA 4905 Delivery Schedule Data", "Last delivery receipt and cumulative quantities", 9999)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Date Last Recorded Receipt", "DT", 6))
                .addField(FieldBlueprint.fixed("03", "Delivery Note Number", "N", 8))
                .addField(FieldBlueprint.fixed("04", "Date Last Receipt Delivery Note", "DT", 6))
                .addField(FieldBlueprint.fixed("05", "Quantity Last Receipt", "N", 12))
                .addField(FieldBlueprint.fixed("06", "Cumulative Quantity Received", "N", 10))
                .addField(FieldBlueprint.fixed("07", "Call-Off Date / Quantities", "AN", 81)));

        cat.addSegment(new SegmentBlueprint("519", "VDA 4905 Trailer Record", "Control record counts for VDA 4905", 1)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Record Type 511 Count", "N", 7))
                .addField(FieldBlueprint.fixed("03", "Record Type 512 Count", "N", 7))
                .addField(FieldBlueprint.fixed("04", "Record Type 513 Count", "N", 7))
                .addField(FieldBlueprint.fixed("05", "Record Type 514 Count", "N", 7))
                .addField(FieldBlueprint.fixed("06", "Record Type 517 Count", "N", 7))
                .addField(FieldBlueprint.fixed("07", "Record Type 518 Count", "N", 7))
                .addField(FieldBlueprint.fixed("08", "Record Type 519 Count", "N", 7))
                .addField(FieldBlueprint.fixed("09", "Reserved / Blank", "AN", 74)));

        // VDA 4913 (sum of lengths after 3-char record ID = 125 chars -> total 128 chars)
        cat.addSegment(new SegmentBlueprint("711", "VDA 4913 Header Record", "Shipping note interchange header", 1)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Customer Number", "AN", 9))
                .addField(FieldBlueprint.fixed("03", "Supplier Number", "AN", 9))
                .addField(FieldBlueprint.fixed("04", "Transmission Number Old", "N", 5))
                .addField(FieldBlueprint.fixed("05", "Transmission Number New", "N", 5))
                .addField(FieldBlueprint.fixed("06", "Transmission Date (YYMMDD)", "DT", 6))
                .addField(FieldBlueprint.fixed("07", "Sub-Supplier / Carrier ID", "AN", 18))
                .addField(FieldBlueprint.fixed("08", "Reserved / Blank", "AN", 71)));

        cat.addSegment(new SegmentBlueprint("712", "VDA 4913 Consignment Record", "Shipment reference, carrier, and gross weight", 9999)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Shipment Load Reference (SLB)", "AN", 8))
                .addField(FieldBlueprint.fixed("03", "Supplier Plant", "AN", 3))
                .addField(FieldBlueprint.fixed("04", "Carrier Name/ID", "AN", 14))
                .addField(FieldBlueprint.fixed("05", "Shipment Handover Date", "DT", 6))
                .addField(FieldBlueprint.fixed("06", "Gross Weight (kg)", "N", 7))
                .addField(FieldBlueprint.fixed("07", "Net Weight (kg)", "N", 7))
                .addField(FieldBlueprint.fixed("08", "Transport Details / Free Area", "AN", 78)));

        cat.addSegment(new SegmentBlueprint("713", "VDA 4913 Delivery Note Header", "Delivery note number and unloading details", 9999)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Delivery Note Number", "AN", 8))
                .addField(FieldBlueprint.fixed("03", "Despatch Date (YYMMDD)", "DT", 6))
                .addField(FieldBlueprint.fixed("04", "Unloading Point", "AN", 5))
                .addField(FieldBlueprint.fixed("05", "Dispatch Type / Order Ref", "AN", 104)));

        cat.addSegment(new SegmentBlueprint("714", "VDA 4913 Delivery Note Item", "Shipped item details and quantities", 9999)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Customer Article Number", "AN", 22))
                .addField(FieldBlueprint.fixed("03", "Supplier Article Number", "AN", 22))
                .addField(FieldBlueprint.fixed("04", "Country of Origin", "AN", 3))
                .addField(FieldBlueprint.fixed("05", "Delivery Quantity", "N", 13))
                .addField(FieldBlueprint.fixed("06", "Unit of Measure / Details", "AN", 63)));

        cat.addSegment(new SegmentBlueprint("719", "VDA 4913 Trailer Record", "Control record counts for VDA 4913", 1)
                .addField(FieldBlueprint.fixed("01", "Version Number", "N", 2))
                .addField(FieldBlueprint.fixed("02", "Record Type 711 Count", "N", 7))
                .addField(FieldBlueprint.fixed("03", "Record Type 712 Count", "N", 7))
                .addField(FieldBlueprint.fixed("04", "Record Type 713 Count", "N", 7))
                .addField(FieldBlueprint.fixed("05", "Record Type 714 Count", "N", 7))
                .addField(FieldBlueprint.fixed("06", "Record Type 715 Count", "N", 7))
                .addField(FieldBlueprint.fixed("07", "Record Type 716 Count", "N", 7))
                .addField(FieldBlueprint.fixed("08", "Record Type 718 Count", "N", 7))
                .addField(FieldBlueprint.fixed("09", "Record Type 719 Count", "N", 7))
                .addField(FieldBlueprint.fixed("10", "Reserved / Blank", "AN", 67)));

        return cat;
    }
}
