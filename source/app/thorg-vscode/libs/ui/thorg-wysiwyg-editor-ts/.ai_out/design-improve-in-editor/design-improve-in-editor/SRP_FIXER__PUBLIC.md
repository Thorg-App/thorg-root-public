# SRP Analysis: Styling Files

## Verdict: No SRP Violations Found

## Files Analyzed

| File | Responsibility | Assessment |
|------|---------------|------------|
| `src/internal/styling/editor-variables.css` | Centralized CSS design tokens (theme variables) | Single responsibility |
| `src/internal/styling/editorContent.css` | ProseMirror markdown content element styling | Single responsibility |
| `src/internal/styling/index.css` | Styling entry point (imports + top-level ProseMirror rules) | Single responsibility |
| `src/internal/plugins/standard-transclusion/standardTransclusion.css` | Transclusion plugin visual presentation | Single responsibility |
| `src/internal/plugins/table-controls/tableControls.css` | Table hover control interaction UI | Single responsibility |

## Detailed Analysis

### editor-variables.css

Defines all CSS custom properties (design tokens) for the editor. Variables are organized by concern (base colors, headings, links, states, transclusion, typography, spacing, borders, transitions, table controls, table content). This is ONE responsibility: "centralized theme tokens." All tokens change together when the theme changes. The sectioned organization within the file is for readability, not a sign of mixed concerns.

### editorContent.css

Styles ProseMirror markdown content: tables, inline code, headings (h1-h6), blockquotes, horizontal rules, links, and lists. These are all **content-level styles** that share ONE axis of change: "how rendered markdown looks inside the editor." When the editor's content appearance changes, these rules change together. This is a cohesive unit, not a grab-bag.

### index.css

Thin orchestration layer: imports `editor-variables.css` and `editorContent.css`, applies two top-level `.ProseMirror` rules (content padding and table margin). Documents the class naming conventions for wiki-links and transclusions. Its single responsibility is "wire up and bootstrap editor styling."

### standardTransclusion.css

All rules serve the transclusion plugin's visual output: container, header (gradient lines + source pill), content area, state variants (loading, resolved, loop, not-found, error), tab bar for multi-note transclusions, placeholder, and nested transclusion compaction. All change for one reason: "transclusion visual design evolves."

### tableControls.css

All rules serve the table hover controls: positioning, visibility toggling, add-row/add-col bars, and the plus button. Single axis of change: "table control interaction design."

## Architecture Observation

The broader CSS organization follows a clean responsibility structure:

- **Global tokens** in `editor-variables.css` -- consumed everywhere via `var()`.
- **Content styles** in `editorContent.css` -- markdown element appearance.
- **Plugin styles** colocated with their plugins (`wikiLink.css`, `standardTransclusion.css`, `tableControls.css`, `htmlElements.css`, `mermaidDiagram.css`) -- each imported from its plugin's `index.ts`.
- **Entry point** `index.css` wires global concerns together.

Each CSS file has a clear owner (either a plugin or the global styling layer), a single axis of change, and no scattered responsibilities across files.
