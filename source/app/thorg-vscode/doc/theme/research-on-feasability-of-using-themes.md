# Research: Feasibility of Using Themes in WYSIWYG Editor

**Date**: 2026-02-05  
**Status**: Research Complete  
**Conclusion**: Themes ARE feasible with current architecture

---

## Executive Summary

The WYSIWYG editor's styling architecture is **well-suited for theming**. CSS variables provide the theming contract, processing logic is cleanly separated from styling, and components use semantic class names. Full preset themes (like "Craft" or "Terminal" design directions) are achievable through CSS architecture expansion, not fundamental restructuring.

---

## Current State: CSS Variables Foundation ✅

The editor already has a **well-structured CSS variable system** in `src/internal/styling/editor-variables.css`:

| Category | Variables |
|----------|-----------|
| Base colors | `--thorg-editor-text-color`, `--thorg-editor-background`, `--thorg-editor-surface-dark` |
| Heading colors | `--thorg-editor-heading-bright`, `--thorg-editor-heading-secondary` |
| Link colors | `--thorg-editor-link-color`, `--thorg-editor-link-hover-color` |
| State colors | `--thorg-editor-loading-color`, `--thorg-editor-error-color`, `--thorg-editor-error-background` |
| Transclusion | `--thorg-editor-transclusion-border`, `--thorg-editor-transclusion-background`, `--thorg-editor-transclusion-accent` (with tier colors for nesting depth) |
| Table controls | `--thorg-table-control-color`, `--thorg-table-*` variables |
| Typography/Spacing | `--thorg-editor-font-*`, `--thorg-editor-spacing-*` |
| Borders/Transitions | `--thorg-editor-border-radius`, `--thorg-editor-transition-duration` |

---

## Separation of Concerns: CLEAN ✅

**Good news: There are NO significant "tentacles" between styling and processing logic.**

### Processing Logic (NOT coupled to styling)

| Component | Location | Coupling to Style |
|-----------|----------|-------------------|
| Wiki-link parsing | `remarkWikiLink.ts` | None |
| Wiki-link node | `wikiLinkNode.ts` | None |
| Transclusion parsing | `remarkStandardTransclusion.ts` | None |
| Transclusion node | `standardTransclusionNode.ts` | None |
| Loop detection | `loopDetection.ts` | None |
| Tab building | `buildTabNotes.ts` | None |
| Table navigation | `tableNavigationPlugin.ts` | None |
| Table controls | `tableControlsPlugin.ts` | None |
| Mermaid parsing | `remarkMermaid.ts` | None |
| Mermaid rendering | `mermaidRenderer.ts` | None |
| Nesting level | `getNestingLevelClass.ts` | Returns class names only (CSS handles visuals) |

### Styling (Isolated in CSS files)

| File | Purpose |
|------|---------|
| `styling/editor-variables.css` | CSS variable definitions (theme contract) |
| `styling/editorContent.css` | Content styling (headings, tables, code, etc.) |
| `plugins/wiki-link/wikiLink.css` | Wiki-link appearance and states |
| `plugins/standard-transclusion/standardTransclusion.css` | Transclusion card styling |
| `plugins/table-controls/tableControls.css` | Table add row/column controls |
| `plugins/mermaid/mermaidDiagram.css` | Mermaid diagram container styling |
| `plugins/html-elements/htmlElements.css` | HTML inline elements (kbd, mark, etc.) |

### Key Architectural Decision

Components use **semantic class names** (`.wikiLink.resolved`, `.standardTransclusion.level-2`, `.mermaidDiagram.error`) - visual appearance is entirely in CSS, not React component code.

Example from `StandardTransclusionView.tsx`:
```tsx
<div className={['standardTransclusion', state, nestingLevelClass].filter(Boolean).join(' ')}>
```

---

## What Makes Theme Switching Possible Now

### Option A: Override CSS variables at `:root`
Immediate color/spacing changes by redefining variables.

### Option B: Scoped theme class on container
```css
.thorg-theme-craft {
  --thorg-editor-link-color: #6b8cce;
  --thorg-editor-transclusion-accent: #5eb3d1;
  /* ... */
}

.thorg-theme-terminal {
  --thorg-editor-link-color: #a5d6ff;
  --thorg-editor-transclusion-accent: #d2a8ff;
  /* ... */
}
```

---

## Gaps for Full Design Approach Support

Based on analysis of design showcases:
- `.ai_out/ux-design-cohesive-themes/design-approaches/1_craft-design-showcase.html`
- `.ai_out/ux-design-cohesive-themes/design-approaches/2_terminal-design-showcase.html`

| Gap | Example | Required Change |
|-----|---------|-----------------|
| **Typography scale** | Craft uses serif prose fonts (Charter/Georgia); Terminal uses monospace (JetBrains Mono) | Add `--thorg-editor-font-prose`, `--thorg-editor-font-heading`, `--thorg-editor-font-mono` variables |
| **Structural CSS** | Craft wiki-links use small-caps; Terminal shows visible `[[brackets]]` via `::before`/`::after` | Theme-specific CSS rules using `:where(.thorg-theme-X) .wikiLink::before {}` |
| **Ornamental elements** | Craft has diamond border terminal marks on transclusions; Terminal has gutter depth indicators (`-`, `--`, `---`) | CSS-only decorations via pseudo-elements, or optional DOM elements |
| **Component skins** | Different transclusion card styles per theme (Craft: block quote with ornaments; Terminal: file-path header with gutter) | Theme class triggers alternate CSS rule sets |
| **Line height/spacing** | Craft: generous 1.75 line height; Terminal: tighter 1.5 | Typography variables expansion |

---

## The "Transclusion in Table" Case

The most complex CSS is in `editorContent.css` for transclusions inside table cells:
- Uses `:has()` selectors to detect context
- Applies flexbox chain for height-filling
- Hides ProseMirror cursor elements (`br`, `img`)

**Verdict**: This is **CSS-only complexity**, not processing logic. Themes would inherit this behavior - the transclusion fills the cell regardless of visual style. No processing changes needed.

---

## Recommended Architecture for Themes

```
ThemeProperties.ts (data-only)     <- Already exists in thorg-core-data-only-ts
       ↓
Theme Definitions/
  ├── craftTheme.ts               <- Implements ThemeProperties + extra CSS vars
  ├── terminalTheme.ts
  └── nordTheme.ts (current default)
       ↓
CSS Variable Generation (runtime or build-time)
       ↓
Apply to :root or .thorg-theme-X container class
```

### Implementation Approaches

**Approach 1: Pure CSS Theme Sheets**
- Create separate CSS files per theme
- Import the desired theme at build or runtime
- Pros: Simple, no JS overhead
- Cons: Requires rebuild or dynamic CSS loading

**Approach 2: CSS-in-JS / Runtime Variables**
- Generate CSS variable values from TypeScript theme objects
- Apply via style attribute on container or inject stylesheet
- Pros: Dynamic theme switching, TypeScript type safety
- Cons: Runtime overhead, requires plumbing

**Approach 3: CSS Custom Properties + Theme Class**
- Define all themes in one CSS file with scoped selectors
- Switch themes by changing container class
- Pros: Zero JS for switching, all themes available
- Cons: Larger CSS bundle

---

## Conclusion

| Question | Answer |
|----------|--------|
| **Can styling be isolated into modules?** | **Yes** - CSS variables provide the contract |
| **Are there tentacles into processing?** | **No** - Processing and styling are cleanly separated |
| **Can preset themes be applied?** | **Yes** - Override CSS variables for color themes |
| **What about Craft vs Terminal structural differences?** | Requires theme-specific CSS rules (achievable via theme class selectors) |
| **Will mermaid/tables/transclusion still work?** | **Yes** - Functionality is independent of visual styling |
| **What's the effort level?** | CSS architecture expansion, NOT a rewrite |

---

## Next Steps (When Ready to Implement)

1. **Expand CSS variable surface** - Add typography, font family, and structural variables
2. **Define theme interface** - TypeScript interface for theme configuration
3. **Create theme CSS modules** - Craft theme, Terminal theme as separate files
4. **Add theme provider** - React context or CSS class switching mechanism
5. **Test with existing features** - Verify mermaid, tables, transclusion work across themes

---

## Related Files

- `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/` - Current styling system
- `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts` - Existing theme interface
- `.ai_out/ux-design-cohesive-themes/design-approaches/` - Design direction showcases
