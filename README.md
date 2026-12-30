# EDI Scope for IntelliJ IDEA

Read, format, inspect, validate, and preview **X12**, **HIPAA**, **UN/EDIFACT**, and **VDA** EDI documents directly inside JetBrains IDEs.

## Features

### Core Language & Editing
- **File type & content-based dialect detection**: supports `.edi`, `.x12`, `.ansi`, `.edifact`, `.vda`, `.VDA`, plus header sniffing for `ISA`, `UNA:`, `UNB+`, `UNH+`, `511`, and `711`.
- **Multi-dialect parser**:
  - **X12 / HIPAA**: dynamic delimiter detection from `ISA`, envelope/group/transaction hierarchy (`ISA..IEA`, `GS..GE`, `ST..SE`), loop nesting, and control count checks.
  - **UN/EDIFACT**: optional `UNA` service string advice header, `?` release/escape handling, composite elements, `UNB..UNZ`, `UNG..UNE`, `UNH..UNT`, and loop nesting.
  - **VDA**: fixed-width 128-character record slicing (`511–519` VDA 4905, `711–719` VDA 4913).
- **Syntax highlighting & semantic coloring**: distinct customizable colors (under *Settings → Editor → Color Scheme → EDI Scope*) for segment tags, separators, terminators, comments, qualifiers, dates/times, numbers, and values.
- **Line comments**: `Ctrl+/` / `Cmd+/` toggle using `//`.
- **Prettify & Minify**: format into one-segment-per-line with optional loop indentation (also wired to `Ctrl+Alt+L` Reformat Code), or compact into a single-line payload.

### Editor Intelligence & Inline Visuals
- **Real-time diagnostics & Quick Fixes**: flags missing required values, min/max length violations, invalid numeric formats, unknown qualifier codes, unrecognized segments, max occurrence limits, and control count / control number mismatches. Includes an Intention Quick Fix to register unknown qualifier codes in custom schema settings.
- **Hover documentation**: shows segment descriptions, purposes, occurrence limits, element types, lengths, required status, and resolved qualifier meanings.
- **Code completion**: suggests valid segment tags and qualifier codes from the active schema.
- **Code folding**: folds interchanges, functional groups, transaction sets, and nested loops.
- **Inline inlay hints & annotations**: segment name hints, qualifier description hints, trailing end-of-line summaries, loop header annotations, visual loop indentation, VDA positional field indexes, and active segment/field highlight under the caret.
- **Top editor action bar**: one-click `Prettify`, `Minify`, `Preview`, `Export HTML`, and hint toggles.

### Navigation, Preview & Settings
- **Structure View (`Alt+7`)**: Interchange → Group → Transaction → Loop → Segment → Element → Component with jump-to-source.
- **EDI Scope Tool Window**: searchable sidebar explorer with toolbar actions and click-to-select navigation.
- **Interactive HTML Preview & Export**: rich overview summary card, collapsible hierarchy, search filter, Expand/Collapse All, validation issue panel, JCEF browser rendering (with Swing fallback), Open in System Browser, and standalone HTML export.
- **Settings (`Settings → Tools → EDI Scope`)**: configure trailing annotations, loop indentation, header action bar, loop annotations, hover docs, inlay hints, VDA field indexes, custom qualifier JSON overrides, and an optional external JSON schema directory (`<dir>/{x12,edifact,vda}/<release>.json`).

## Building

```bash
# Standard Gradle build (requires network for IntelliJ Platform Gradle Plugin)
./gradlew buildPlugin

# Build against a local JetBrains IDE installation
./gradlew buildPlugin -PlocalIdePath=/opt/idea-IC-243.23654.189
```

## License Note on Schemas

EDI Scope ships with original, concise starter schemas for common X12, EDIFACT, and VDA segments, qualifiers, and message descriptors. No third-party restricted schema bundles are included. Users may supply additional full release definitions via *Settings → Tools → EDI Scope → External schema directory*.
