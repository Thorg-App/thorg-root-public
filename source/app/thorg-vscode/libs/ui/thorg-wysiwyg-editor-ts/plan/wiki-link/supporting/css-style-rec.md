# CSS/Styling Strategy Recommendation

**Context**: Addressing the Phase 1 gap identified in `review.md` - defining where styles live and how they integrate with VSCode.

---

## Summary

Use **CSS Modules** with **CSS custom properties (variables)** that the consumer can override. The library provides sensible defaults; VSCode integration maps `--vscode-*` variables to editor variables.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│ thorg-wysiwyg-editor-ts (Library)                                   │
│                                                                     │
│  src/                                                               │
│  ├── styling/                                                       │
│  │   ├── editor-variables.css    ← CSS variable definitions         │
│  │   └── index.css               ← Global editor styles (minimal)   │
│  │                                                                  │
│  └── components/                                                    │
│      └── wiki-link/                                                 │
│          ├── WikiLinkView.tsx                                       │
│          └── WikiLinkView.module.css  ← Component-scoped styles     │
└─────────────────────────────────────────────────────────────────────┘
                              │
                              │ CSS variables can be overridden
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ thorg-vscode/webview (Consumer)                                     │
│                                                                     │
│  Sets CSS variables to map VSCode theme:                            │
│  --thorg-editor-link-color: var(--vscode-textLink-foreground);      │
│  --thorg-editor-error-color: var(--vscode-errorForeground);         │
│  etc.                                                               │
└─────────────────────────────────────────────────────────────────────┘
```

---

## CSS Variable Definitions

### File: `src/styling/editor-variables.css`

Define all themeable properties as CSS variables with sensible defaults (Nord-derived, matching Milkdown's default theme):

```css
:root {
  /* ===========================================
   * THORG EDITOR - CSS Variables
   * Override these to customize the editor theme
   * =========================================== */

  /* Base Colors */
  --thorg-editor-text-color: #d8dee9;
  --thorg-editor-text-secondary: #8fbcbb;
  --thorg-editor-background: #2e3440;

  /* Link Colors */
  --thorg-editor-link-color: #88c0d0;
  --thorg-editor-link-hover-color: #8fbcbb;

  /* State Colors */
  --thorg-editor-loading-color: #4c566a;
  --thorg-editor-error-color: #bf616a;
  --thorg-editor-error-background: rgba(191, 97, 106, 0.1);

  /* Transclusion Colors */
  --thorg-editor-transclusion-border: #4c566a;
  --thorg-editor-transclusion-background: rgba(46, 52, 64, 0.5);
  --thorg-editor-transclusion-header-background: #3b4252;

  /* Typography */
  --thorg-editor-font-family: inherit;
  --thorg-editor-font-size-small: 0.85em;

  /* Spacing */
  --thorg-editor-spacing-xs: 4px;
  --thorg-editor-spacing-sm: 8px;
  --thorg-editor-spacing-md: 12px;

  /* Borders */
  --thorg-editor-border-radius: 3px;
  --thorg-editor-border-width: 1px;

  /* Transitions */
  --thorg-editor-transition-duration: 150ms;
}
```

---

## Class Naming Convention

Use **BEM-style naming** with `thorg-` prefix for global classes, and standard CSS modules naming for scoped styles.

### Wiki Link Classes

| Class | State | Description |
|-------|-------|-------------|
| `.wikiLink` | default | Base wiki link styling |
| `.wikiLink.loading` | loading | While `getMetadataForWikiLink` resolves |
| `.wikiLink.resolved` | resolved | Link target exists |
| `.wikiLink.broken` | broken | Link target does not exist (null returned) |
| `.wikiLink.error` | error | Resolution failed (exception) |

### Standard Transclusion Classes (`![[note]]`)

Named `standardTransclusion` to differentiate from future transclusion types (e.g., `c![[childrenTransclusion]]`).

| Class | State | Description |
|-------|-------|-------------|
| `.standardTransclusion` | default | Base transclusion container |
| `.standardTransclusion.block` | context | Block-level (own line) |
| `.standardTransclusion.inline` | context | Inline within paragraph |
| `.standardTransclusion.loading` | loading | Content being fetched |
| `.standardTransclusion.loopDetected` | error | Circular reference detected |
| `.standardTransclusion.error` | error | Content fetch failed |
| `.standardTransclusionHeader` | - | Header bar with note title |
| `.standardTransclusionContent` | - | Content container |

---

## CSS Module Example

### File: `src/components/wiki-link/WikiLinkView.module.css`

```css
.wikiLink {
  color: var(--thorg-editor-link-color);
  text-decoration: none;
  cursor: pointer;
  border-radius: var(--thorg-editor-border-radius);
  padding: 0 2px;
  transition: color var(--thorg-editor-transition-duration),
              background-color var(--thorg-editor-transition-duration);
}

.wikiLink:hover {
  color: var(--thorg-editor-link-hover-color);
  text-decoration: underline;
}

/* Loading: subtle opacity reduction */
.wikiLink.loading {
  color: var(--thorg-editor-loading-color);
  opacity: 0.7;
}

/* Resolved: normal link appearance */
.wikiLink.resolved {
  /* Default styling applies */
}

/* Broken: indicate "create note" affordance */
.wikiLink.broken {
  color: var(--thorg-editor-text-secondary);
  opacity: 0.6;
  font-style: italic;
}

.wikiLink.broken::after {
  content: " (create)";
  font-size: var(--thorg-editor-font-size-small);
  opacity: 0.7;
}

/* Error: clear visual indication */
.wikiLink.error {
  color: var(--thorg-editor-error-color);
  text-decoration: wavy underline;
}
```

### File: `src/components/standard-transclusion/StandardTransclusionView.module.css`

```css
.standardTransclusion {
  margin: var(--thorg-editor-spacing-md) 0;
  border: var(--thorg-editor-border-width) solid var(--thorg-editor-transclusion-border);
  border-radius: var(--thorg-editor-border-radius);
  background: var(--thorg-editor-transclusion-background);
}

/* Block transclusion (on own line) */
.standardTransclusion.block {
  display: block;
}

/* Inline transclusion (within paragraph) - V2 */
.standardTransclusion.inline {
  display: inline;
  border: none;
  background: none;
  padding: 0 var(--thorg-editor-spacing-xs);
}

.standardTransclusion.inline:hover {
  background: var(--thorg-editor-transclusion-background);
}

/* Header bar */
.standardTransclusionHeader {
  display: flex;
  justify-content: flex-end;
  padding: var(--thorg-editor-spacing-xs) var(--thorg-editor-spacing-sm);
  background: var(--thorg-editor-transclusion-header-background);
  border-bottom: var(--thorg-editor-border-width) solid var(--thorg-editor-transclusion-border);
  font-size: var(--thorg-editor-font-size-small);
}

.standardTransclusionHeader a {
  color: var(--thorg-editor-link-color);
  text-decoration: none;
}

.standardTransclusionHeader a:hover {
  text-decoration: underline;
}

/* Content area */
.standardTransclusionContent {
  padding: var(--thorg-editor-spacing-sm) var(--thorg-editor-spacing-md);
}

/* Loading state */
.standardTransclusion.loading .standardTransclusionContent {
  opacity: 0.5;
}

/* Loop detected */
.standardTransclusion.loopDetected {
  border-color: var(--thorg-editor-error-color);
}

.standardTransclusion.loopDetected .standardTransclusionContent {
  color: var(--thorg-editor-error-color);
  font-style: italic;
  text-align: center;
  padding: var(--thorg-editor-spacing-md);
}

/* Error state */
.standardTransclusion.error {
  border-color: var(--thorg-editor-error-color);
  background: var(--thorg-editor-error-background);
}
```

---

## VSCode Integration

### In webview entry point (e.g., `webview/editor/index.tsx`)

Map VSCode CSS variables to editor variables:

```css
:root {
  /* Map VSCode theme to editor variables */
  --thorg-editor-text-color: var(--vscode-foreground);
  --thorg-editor-text-secondary: var(--vscode-descriptionForeground);
  --thorg-editor-background: var(--vscode-editor-background);

  --thorg-editor-link-color: var(--vscode-textLink-foreground);
  --thorg-editor-link-hover-color: var(--vscode-textLink-activeForeground);

  --thorg-editor-loading-color: var(--vscode-descriptionForeground);
  --thorg-editor-error-color: var(--vscode-errorForeground);
  --thorg-editor-error-background: var(--vscode-inputValidation-errorBackground);

  --thorg-editor-transclusion-border: var(--vscode-panel-border);
  --thorg-editor-transclusion-background: var(--vscode-editor-inactiveSelectionBackground);
  --thorg-editor-transclusion-header-background: var(--vscode-sideBarSectionHeader-background);

  --thorg-editor-font-family: var(--vscode-font-family);
}
```

This approach allows the library to work standalone with Nord-like defaults, while seamlessly adopting VSCode's theme when integrated.

---

## Relationship with Milkdown Nord Theme

The editor currently uses `@milkdown/theme-nord`. The wiki-link and transclusion styles **layer on top** of Milkdown's base styling:

1. **Milkdown Nord** handles: editor container, prose styling (headings, lists, code blocks, etc.)
2. **Our CSS** handles: wiki-link nodes, transclusion containers (Milkdown doesn't know about these)

The CSS variable system ensures our custom nodes match the surrounding theme.

---

## File Organization Summary

```
src/
├── styling/
│   ├── editor-variables.css     # CSS variable definitions (themeable)
│   └── index.css                # Imports variables + minimal global styles
│
└── components/
    ├── wiki-link/
    │   ├── WikiLinkView.tsx
    │   ├── WikiLinkView.module.css
    │   └── index.ts
    │
    └── standard-transclusion/
        ├── StandardTransclusionView.tsx
        ├── StandardTransclusionView.module.css
        └── index.ts
```

**Note**: Named `standard-transclusion` (not just `transclusion`) to allow future transclusion types like `children-transclusion` for `c![[note]]` syntax.

---

## Decision Summary

| Aspect | Decision | Rationale |
|--------|----------|-----------|
| Style location | CSS Modules (`.module.css`) | Scoped, avoids conflicts, matches thorg-presentation |
| Theming | CSS custom properties | Consumer-overridable, VSCode integration via variable mapping |
| Naming | BEM-style in modules | Clear, predictable, consistent with team conventions |
| Defaults | Nord-derived colors | Matches Milkdown's default theme, works standalone |
| VSCode integration | Variable override in webview | Clean separation, library stays VSCode-agnostic |

---

## Future Extension: Prose Styling (Out of V1 Scope)

The current recommendation covers **wiki-link and transclusion styling only**. Milkdown's Nord theme handles base prose styling (headings, paragraphs, code blocks).

When needed, the system can be extended to expose prose customization:
- Add `--thorg-editor-h1-*`, `--thorg-editor-h2-*` variables
- Write CSS overrides targeting `.ProseMirror h1`, `.ProseMirror h2`, etc.
- Map to VSCode variables like `--vscode-editor-font-family`

This is deferred to keep V1 simple (80/20 principle).

---

## Implementation Checklist

Phase 1 should deliver:
- [ ] `src/styling/editor-variables.css` with all themeable variables
- [ ] `src/styling/index.css` that imports variables
- [ ] CSS module pattern established for wiki-link component
- [ ] Document VSCode variable mapping for integration guide
