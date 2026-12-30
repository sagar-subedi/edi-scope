package com.ediscope.ui;

import com.ediscope.model.*;

import java.util.List;

/**
 * Generates a clean, self-contained interactive HTML document representing a parsed EDI transmission.
 * Used for both the in-IDE preview viewer and standalone HTML export.
 */
public final class PreviewHtmlRenderer {
    private PreviewHtmlRenderer() {
    }

    public static String render(String fileName, ParsedTransmission transmission) {
        TransmissionSummary summary = transmission.buildSummary();
        List<ValidationIssue> issues = transmission.getAllIssues();

        StringBuilder body = new StringBuilder();
        body.append("<div class='container'>");

        // Header overview card
        body.append("<header class='hero'>");
        body.append("<div class='hero-top'>");
        body.append("<div>");
        body.append("<div class='eyebrow'>").append(esc(summary.dialect().getDisplayName()));
        if (!summary.release().isEmpty()) {
            body.append(" &middot; ").append(esc(summary.release()));
        }
        body.append("</div>");
        body.append("<h1>").append(esc(summary.title())).append("</h1>");
        if (fileName != null && !fileName.isEmpty()) {
            body.append("<div class='filename'>").append(esc(fileName)).append("</div>");
        }
        body.append("</div>");
        String statusClass = summary.issueCount() == 0 ? "badge-ok" : "badge-warn";
        String statusText = summary.issueCount() == 0 ? "Valid" : summary.issueCount() + " issue(s)";
        body.append("<span class='badge ").append(statusClass).append("'>").append(esc(statusText)).append("</span>");
        body.append("</div>");

        body.append("<div class='metrics'>");
        metric(body, "Sender", emptyDash(summary.sender()));
        metric(body, "Receiver", emptyDash(summary.receiver()));
        metric(body, "Control #", emptyDash(summary.controlNumber()));
        metric(body, "Transactions", String.valueOf(summary.transactionCount()));
        metric(body, "Segments", String.valueOf(summary.segmentCount()));
        metric(body, "Fields", String.valueOf(summary.fieldCount()));
        body.append("</div>");
        body.append("</header>");

        // Interactive toolbar
        body.append("<div class='toolbar'>");
        body.append("<input id='filter' type='search' placeholder='Filter segments, descriptions, or values...' oninput='filterTree(this.value)' />");
        body.append("<button type='button' onclick='toggleAll(true)'>Expand All</button>");
        body.append("<button type='button' onclick='toggleAll(false)'>Collapse All</button>");
        body.append("</div>");

        // Issues panel (if any)
        if (!issues.isEmpty()) {
            body.append("<details class='card issues-card' open>");
            body.append("<summary>Validation Issues (").append(issues.size()).append(")</summary>");
            body.append("<ul class='issue-list'>");
            for (ValidationIssue issue : issues) {
                String sevClass = switch (issue.getSeverity()) {
                    case ERROR -> "sev-error";
                    case WARNING -> "sev-warn";
                    case INFO -> "sev-info";
                };
                body.append("<li class='").append(sevClass).append("'>");
                body.append("<span class='sev-pill'>").append(issue.getSeverity().name()).append("</span> ");
                body.append(esc(issue.getMessage()));
                body.append("</li>");
            }
            body.append("</ul></details>");
        }

        // Advice segment (e.g., EDIFACT UNA)
        if (transmission.getAdviceSegment() != null) {
            renderSegmentCard(body, transmission.getAdviceSegment());
        }

        // Envelopes -> Groups -> Transactions -> Segments/Loops
        for (TransmissionEnvelope env : transmission.getEnvelopes()) {
            if (!env.isSynthetic()) {
                body.append("<details class='card env-card' open>");
                body.append("<summary><b>Interchange</b> ");
                if (!env.getId().isEmpty()) body.append("#").append(esc(env.getId())).append(" ");
                if (!env.getSenderId().isEmpty() || !env.getReceiverId().isEmpty()) {
                    body.append("<span class='muted'>").append(esc(emptyDash(env.getSenderId())))
                            .append(" &rarr; ").append(esc(emptyDash(env.getReceiverId()))).append("</span>");
                }
                body.append("</summary>");
                body.append("<div class='nested'>");
                if (env.getStartSegment() != null) renderSegmentCard(body, env.getStartSegment());
            }

            for (MessageGroup grp : env.getGroups()) {
                if (!grp.isSynthetic()) {
                    body.append("<details class='card grp-card' open>");
                    body.append("<summary><b>Functional Group</b> ");
                    if (!grp.getFunctionalCode().isEmpty()) body.append(esc(grp.getFunctionalCode())).append(" ");
                    if (!grp.getId().isEmpty()) body.append("#").append(esc(grp.getId()));
                    if (!grp.getReleaseId().isEmpty()) body.append(" <span class='muted'>(").append(esc(grp.getReleaseId())).append(")</span>");
                    body.append("</summary>");
                    body.append("<div class='nested'>");
                    if (grp.getStartSegment() != null) renderSegmentCard(body, grp.getStartSegment());
                }

                for (TransactionRecord tx : grp.getTransactions()) {
                    body.append("<details class='card tx-card' open>");
                    body.append("<summary><b>").append(esc(tx.getDisplayLabel())).append("</b> ")
                            .append("<span class='muted'>").append(tx.countLeafSegments()).append(" segments</span></summary>");
                    body.append("<div class='nested'>");
                    if (tx.getStartSegment() != null) renderSegmentCard(body, tx.getStartSegment());
                    for (RecordSegment seg : tx.getSegments()) {
                        renderSegmentCard(body, seg);
                    }
                    if (tx.getEndSegment() != null) renderSegmentCard(body, tx.getEndSegment());
                    body.append("</div></details>");
                }

                if (!grp.isSynthetic()) {
                    if (grp.getEndSegment() != null) renderSegmentCard(body, grp.getEndSegment());
                    body.append("</div></details>");
                }
            }

            if (!env.isSynthetic()) {
                if (env.getEndSegment() != null) renderSegmentCard(body, env.getEndSegment());
                body.append("</div></details>");
            }
        }

        body.append("<footer>Generated by EDI Scope</footer>");
        body.append("</div>");

        return "<!DOCTYPE html>\n<html lang='en'>\n<head>\n<meta charset='UTF-8'>\n"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>\n"
                + "<title>EDI Scope Preview — " + esc(summary.title()) + "</title>\n"
                + "<style>" + css() + "</style>\n"
                + "</head>\n<body>\n" + body + "\n<script>" + js() + "</script>\n</body>\n</html>";
    }

    private static void renderSegmentCard(StringBuilder sb, RecordSegment seg) {
        if (seg.isLoop()) {
            sb.append("<details class='card loop-card' open>");
            sb.append("<summary><span class='loop-tag'>LOOP</span> <b>").append(esc(seg.getTag())).append("</b> ")
                    .append("<span class='muted'>").append(seg.countLeafSegments()).append(" segments</span></summary>");
            sb.append("<div class='nested'>");
            for (RecordSegment child : seg.getChildren()) {
                renderSegmentCard(sb, child);
            }
            sb.append("</div></details>");
            return;
        }

        String searchText = (seg.getTag() + " " + seg.getDescription() + " " + seg.getRawText()).toLowerCase();
        sb.append("<details class='seg-card' data-search='").append(escAttr(searchText)).append("'>");
        sb.append("<summary>");
        sb.append("<span class='seg-tag'>").append(esc(seg.getTag())).append("</span>");
        if (!seg.getDescription().isEmpty()) {
            sb.append(" <span class='seg-desc'>").append(esc(seg.getDescription())).append("</span>");
        }
        String rawPreview = seg.getRawText().strip();
        if (rawPreview.length() > 96) {
            rawPreview = rawPreview.substring(0, 93) + "...";
        }
        sb.append(" <code class='seg-raw'>").append(esc(rawPreview)).append("</code>");
        sb.append("</summary>");

        if (!seg.getFields().isEmpty()) {
            sb.append("<table class='field-table'><thead><tr><th>ID</th><th>Name</th><th>Value</th><th>Meaning / Meta</th></tr></thead><tbody>");
            for (FieldUnit field : seg.getFields()) {
                renderFieldRow(sb, field, false);
            }
            sb.append("</tbody></table>");
        }
        sb.append("</details>");
    }

    private static void renderFieldRow(StringBuilder sb, FieldUnit field, boolean isComponent) {
        String idLabel = isComponent ? "&nbsp;&nbsp;&#8627; " + esc(field.getQualifiedId()) : esc(field.getQualifiedId());
        String name = field.getBlueprint() != null ? field.getBlueprint().getDescription() : "";
        String val = field.getUnescapedValue().trim();
        String meaning = field.getResolvedQualifierDescription() != null ? field.getResolvedQualifierDescription() : "";
        String meta = "";
        if (field.getBlueprint() != null) {
            meta = field.getBlueprint().getDataType();
            if (field.getBlueprint().isRequired()) {
                meta = meta.isEmpty() ? "Required" : meta + " · Req";
            }
        }
        sb.append("<tr class='").append(isComponent ? "comp-row" : "").append("'>");
        sb.append("<td class='fid'>").append(idLabel).append("</td>");
        sb.append("<td class='fname'>").append(esc(name)).append("</td>");
        sb.append("<td class='fval'><code>").append(esc(val.isEmpty() ? "" : val)).append("</code></td>");
        sb.append("<td class='fmeta'>");
        if (!meaning.isEmpty()) {
            sb.append("<span class='qual-pill'>").append(esc(meaning)).append("</span> ");
        }
        if (!meta.isEmpty()) {
            sb.append("<span class='muted'>").append(esc(meta)).append("</span>");
        }
        sb.append("</td></tr>");
        if (field.isComposite()) {
            for (FieldUnit comp : field.getComponents()) {
                renderFieldRow(sb, comp, true);
            }
        }
    }

    private static void metric(StringBuilder sb, String label, String value) {
        sb.append("<div class='metric'><div class='metric-label'>").append(esc(label))
                .append("</div><div class='metric-value'>").append(esc(value)).append("</div></div>");
    }

    private static String emptyDash(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String escAttr(String s) {
        return esc(s).replace("'", "&#39;");
    }

    private static String css() {
        return """
                :root {
                  --bg: #f8fafc; --surface: #ffffff; --border: #e2e8f0;
                  --text: #0f172a; --muted: #64748b; --accent: #2563eb;
                  --tag-bg: #dbeafe; --tag-fg: #1d4ed8;
                  --loop-bg: #ede9fe; --loop-fg: #6d28d9;
                  --qual-bg: #dcfce7; --qual-fg: #15803d;
                }
                @media (prefers-color-scheme: dark) {
                  :root {
                    --bg: #0f172a; --surface: #1e293b; --border: #334155;
                    --text: #f1f5f9; --muted: #94a3b8; --accent: #60a5fa;
                    --tag-bg: #1e3a8a; --tag-fg: #bfdbfe;
                    --loop-bg: #3b0764; --loop-fg: #e9d5ff;
                    --qual-bg: #14532d; --qual-fg: #bbf7d0;
                  }
                }
                * { box-sizing: border-box; }
                body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: var(--bg); color: var(--text); font-size: 13px; line-height: 1.45; }
                .container { max-width: 1180px; margin: 0 auto; padding: 20px; }
                .hero { background: var(--surface); border: 1px solid var(--border); border-radius: 10px; padding: 18px 20px; margin-bottom: 14px; }
                .hero-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
                .eyebrow { font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: var(--accent); }
                h1 { margin: 4px 0 2px; font-size: 20px; }
                .filename { color: var(--muted); font-size: 12px; }
                .badge { padding: 4px 10px; border-radius: 999px; font-size: 12px; font-weight: 600; white-space: nowrap; }
                .badge-ok { background: var(--qual-bg); color: var(--qual-fg); }
                .badge-warn { background: #fef3c7; color: #92400e; }
                .metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: 10px; margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--border); }
                .metric-label { font-size: 11px; color: var(--muted); text-transform: uppercase; }
                .metric-value { font-size: 14px; font-weight: 600; margin-top: 2px; }
                .toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
                .toolbar input { flex: 1; padding: 7px 10px; border-radius: 6px; border: 1px solid var(--border); background: var(--surface); color: var(--text); }
                .toolbar button { padding: 7px 12px; border-radius: 6px; border: 1px solid var(--border); background: var(--surface); color: var(--text); cursor: pointer; font-weight: 500; }
                .card { background: var(--surface); border: 1px solid var(--border); border-radius: 8px; margin-bottom: 8px; }
                .card > summary { padding: 9px 12px; cursor: pointer; user-select: none; }
                .nested { padding: 0 10px 10px 14px; }
                .env-card { border-left: 3px solid #2563eb; }
                .grp-card { border-left: 3px solid #0891b2; }
                .tx-card { border-left: 3px solid #059669; }
                .loop-card { border-left: 3px solid #7c3aed; }
                .loop-tag { background: var(--loop-bg); color: var(--loop-fg); padding: 1px 6px; border-radius: 4px; font-size: 10px; font-weight: 700; }
                .seg-card { border: 1px solid var(--border); border-radius: 6px; margin-bottom: 6px; background: var(--surface); }
                .seg-card > summary { padding: 6px 10px; cursor: pointer; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
                .seg-tag { background: var(--tag-bg); color: var(--tag-fg); font-family: ui-monospace, SFMono-Regular, monospace; font-weight: 700; padding: 1px 6px; border-radius: 4px; }
                .seg-desc { font-weight: 500; }
                .seg-raw { color: var(--muted); font-size: 11px; margin-left: auto; max-width: 55%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
                .field-table { width: 100%; border-collapse: collapse; border-top: 1px solid var(--border); font-size: 12px; }
                .field-table th, .field-table td { padding: 5px 10px; text-align: left; border-bottom: 1px solid var(--border); }
                .field-table th { color: var(--muted); font-weight: 600; font-size: 11px; }
                .fid { font-family: ui-monospace, SFMono-Regular, monospace; white-space: nowrap; }
                .qual-pill { background: var(--qual-bg); color: var(--qual-fg); padding: 1px 6px; border-radius: 4px; font-size: 11px; }
                .comp-row { opacity: 0.9; }
                .issues-card { border-left: 3px solid #d97706; }
                .issue-list { margin: 0; padding: 0 14px 10px 28px; }
                .sev-pill { font-size: 10px; font-weight: 700; padding: 1px 5px; border-radius: 4px; }
                .sev-error .sev-pill { background: #fee2e2; color: #991b1b; }
                .sev-warn .sev-pill { background: #fef3c7; color: #92400e; }
                .sev-info .sev-pill { background: #dbeafe; color: #1e40af; }
                .muted { color: var(--muted); }
                .hidden { display: none !important; }
                footer { text-align: center; color: var(--muted); font-size: 11px; margin-top: 16px; }
                """;
    }

    private static String js() {
        return """
                function toggleAll(open) {
                  document.querySelectorAll('details').forEach(d => { d.open = open; });
                }
                function filterTree(query) {
                  const q = (query || '').trim().toLowerCase();
                  document.querySelectorAll('.seg-card').forEach(card => {
                    const hay = card.getAttribute('data-search') || '';
                    card.classList.toggle('hidden', q.length > 0 && !hay.includes(q));
                  });
                }
                """;
    }
}
