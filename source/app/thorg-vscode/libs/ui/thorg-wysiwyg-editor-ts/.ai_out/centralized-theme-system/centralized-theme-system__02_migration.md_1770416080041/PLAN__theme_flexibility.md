# Plan: Theme Flexibility Extension for Tables & Transclusion

## Changes from Review (Revision 1)

1. **[BLOCKER FIX] Keep legacy transclusion CSS variables alive.** `wikiLink.css` and
   `mermaidDiagram.css` consume `--thorg-editor-transclusion-border`, `--thorg-editor-transclusion-background`,
   and `--thorg-editor-transclusion-header-background`. These are NOT transclusion-specific -- they serve as
   general-purpose "editor element" border/background variables for multiple components. The plan now
   **retains these old fields** in `EditorTransclusionTheme` alongside the new per-side fields, and keeps
   the corresponding lines in `useApplyThemeVariables`. Migration of wikiLink/mermaid to dedicated
   variables is deferred to a future task (added to Section 9).

2. **[BLOCKER FIX] `useApplyThemeVariables` lines 108-114 compilation.** Old fields (`borderColor`,
   `backgroundColor`, `headerBackground`, `cardBackground`) remain in the interface. Existing
   `useApplyThemeVariables` lines continue to compile. New lines are ADDED for the new per-side variables.

3. **[TEST FIX] `transclusion-table-cell.spec.ts` background assertion.** The Craft theme sets
   `background: 'transparent'` for transclusions. The table-cell context CSS overrides borders/shadow
   but does NOT override background, so the transclusion in table cells inherits transparent background.
   The test asserting "not transparent" will fail. Added to Section 6 change list and Section 15.

4. **[ACCEPTED] Nesting level `border-left-color` override.** The reviewer correctly notes this applies
   to ALL themes. However, for card-style themes: (a) all 4 borders are visible, (b) the left border
   color changing to match the accent per nesting level is actually desirable behavior even in card mode
   since it creates visual nesting distinction, and (c) the box-shadow is the primary visual container,
   so the border color change is subtle. **No change needed** -- this behavior is acceptable for all
   current theme designs. If a future theme needs static border colors across nesting levels, a
   theme-controlled `nestingBorderOverride` flag can be added then (YAGNI).

5. **[MINOR] `standardTransclusionHeaderLine` gradient reference.** Line 96 of `standardTransclusion.css`
   uses `--thorg-editor-transclusion-border` for the gradient color. Since the old variable is now
   retained, this continues to work. Documented in Section 4.3.

---

## 1. Overview

### Problem
The Craft theme preset defines colors and values, but the CSS hardcodes **layout structure**
(border-radius, box-shadow, per-side borders, source pill styling). This prevents the Craft
"scholarly" design from being achieved solely through theme configuration.

### Goal
**OCP (Open-Closed Principle)**: Make the editor CSS **open for configuration** (different designs
achieved via ThemeProperties) and **closed for modification** (CSS doesn't change for new designs).

Expose fine-grained control at the ThemeProperties level so that designers can configure:
- Per-side borders (width + color independently for each side)
- Border-radius
- Box-shadow
- Visual mode (card vs scholarly vs any future style)

### Approach
- Extend `ThemeProperties` interfaces with per-side border control and new appearance properties
- Add corresponding CSS variables
- Update CSS rules to consume new variables instead of hardcoded values
- Update Craft theme preset to use new properties
- **No React component changes** -- all achieved via CSS

### Scope

**In scope:**
- Table: per-side border control (header + cell)
- Transclusion: per-side borders, border-radius, box-shadow, background, padding
- Transclusion: source pill full styling control
- Transclusion: terminal marks (diamond decorations) via CSS pseudo-elements
- Transclusion: header line display toggle
- Craft theme preset update

- Blockquote: decouple border from removed transclusion variable (clean break)
- Inline code: decouple border from removed transclusion variable (clean break)
- Table controls: migrate `--thorg-editor-transclusion-header-background` usage (clean break)

**Out of scope (future extension opportunities, see Section 9):**
- Heading border customization
- Per-corner border-radius (single value per element is sufficient)

---

## 2. New Shared Type: `BorderEdge`

**File:** `thorg-core-data-only-ts/src/theme/ThemeProperties.ts`

```typescript
/**
 * Defines one side of a border (width + color).
 * Used for per-side border control in tables and transclusions.
 */
export interface BorderEdge {
  readonly width: string;   // e.g., '1px', '2px', '0'
  readonly color: string;   // e.g., '#3d4048', 'transparent'
}
```

This type is reused across table and transclusion theme interfaces.

---

## 3. Table Theme Extension

### 3.1 ThemeProperties Changes

**Replace** `borderColor` and `cellBorderColor` with per-side `BorderEdge` properties.

In tables, only **bottom** and **right** borders are meaningful:
- Bottom borders = row separators (horizontal rules)
- Right borders = column separators (vertical rules)
- Top/Left are handled by the adjacent cell's bottom/right

```typescript
export interface EditorTableTheme {
  // === Control styling (unchanged) ===
  readonly controlColor: string;
  readonly controlHoverColor: string;
  readonly controlSize: string;
  readonly controlBtnSize: string;
  readonly controlBorderRadius: string;

  // === Layout (unchanged) ===
  readonly marginRight: string;
  readonly borderRadius: string;
  readonly outerBorderWidth: string;
  readonly outerBorderColor: string;

  // === Header styling (unchanged) ===
  readonly headerBackground: string;
  readonly headerColor: string;
  readonly headerWeight: string;

  // === Header borders (NEW - replaces `borderColor` for th) ===
  readonly headerBorderBottom: BorderEdge;  // Header-to-body separator
  readonly headerBorderRight: BorderEdge;   // Header column separator

  // === Cell styling (unchanged) ===
  readonly cellColor: string;
  readonly cellPaddingVertical: string;
  readonly cellPaddingHorizontal: string;

  // === Cell borders (NEW - replaces `cellBorderColor` for td) ===
  readonly cellBorderBottom: BorderEdge;    // Row separator
  readonly cellBorderRight: BorderEdge;     // Column separator

  // === Interaction (unchanged) ===
  readonly rowHoverBackground: string;

  // === Typography (unchanged) ===
  readonly fontSize: string;
}
```

**Properties removed:**
- `borderColor` -> split into `headerBorderBottom.color` + `headerBorderRight.color`
- `cellBorderColor` -> split into `cellBorderBottom.color` + `cellBorderRight.color`

### 3.2 New CSS Variables

| CSS Variable | Maps From | Purpose |
|---|---|---|
| `--thorg-table-header-border-bottom-width` | `headerBorderBottom.width` | Header bottom border width |
| `--thorg-table-header-border-bottom-color` | `headerBorderBottom.color` | Header bottom border color |
| `--thorg-table-header-border-right-width` | `headerBorderRight.width` | Header column separator width |
| `--thorg-table-header-border-right-color` | `headerBorderRight.color` | Header column separator color |
| `--thorg-table-cell-border-bottom-width` | `cellBorderBottom.width` | Row separator width |
| `--thorg-table-cell-border-bottom-color` | `cellBorderBottom.color` | Row separator color |
| `--thorg-table-cell-border-right-width` | `cellBorderRight.width` | Column separator width |
| `--thorg-table-cell-border-right-color` | `cellBorderRight.color` | Column separator color |

**Variables removed:**
- `--thorg-table-border-color` (replaced by header-border-bottom-color + header-border-right-color)
- `--thorg-table-cell-border-color` (replaced by cell-border-bottom-color + cell-border-right-color)

### 3.3 CSS Rule Changes (`editorContent.css`)

**Header cells (th):**
```css
/* BEFORE */
border-bottom: 1px solid var(--thorg-table-border-color);

/* AFTER */
border-bottom: var(--thorg-table-header-border-bottom-width) solid var(--thorg-table-header-border-bottom-color);
```

```css
/* BEFORE */
th:not(:last-child) { border-right: 1px solid var(--thorg-table-border-color); }

/* AFTER */
th:not(:last-child) { border-right: var(--thorg-table-header-border-right-width) solid var(--thorg-table-header-border-right-color); }
```

**Body cells (td):**
```css
/* BEFORE */
border-bottom: 1px solid var(--thorg-table-cell-border-color);

/* AFTER */
border-bottom: var(--thorg-table-cell-border-bottom-width) solid var(--thorg-table-cell-border-bottom-color);
```

```css
/* BEFORE */
td:not(:last-child) { border-right: 1px solid var(--thorg-table-cell-border-color); }

/* AFTER */
td:not(:last-child) { border-right: var(--thorg-table-cell-border-right-width) solid var(--thorg-table-cell-border-right-color); }
```

### 3.4 Craft Theme Values

```typescript
// Craft: scholarly tables (horizontal rules only, no vertical borders)
table: {
  // ... unchanged control/layout/header/cell fields ...
  headerBorderBottom: { width: '2px', color: '#3d4048' },   // Emphasized header rule
  headerBorderRight:  { width: '0', color: 'transparent' },  // No column separators in header
  cellBorderBottom:   { width: '1px', color: '#2d2f35' },   // Subtle row separators
  cellBorderRight:    { width: '0', color: 'transparent' },  // No column separators in body
}
```

### 3.5 Default Theme Values (`EditorThemeDefaults.ts`)

```typescript
// Default: card/grid style (all borders visible)
headerBorderBottom: { width: '1px' },  // Color is theme-specific
headerBorderRight:  { width: '1px' },
cellBorderBottom:   { width: '1px' },
cellBorderRight:    { width: '1px' },
```

---

## 4. Transclusion Theme Extension

### 4.1 ThemeProperties Changes

**Extend** the interface with per-side borders, appearance controls, source pill theme,
and terminal marks theme. **Legacy fields are retained** for wikiLink/mermaid consumers.

```typescript
export interface EditorTransclusionTheme {
  // === Legacy fields (KEPT for wikiLink.css, mermaidDiagram.css consumers) ===
  // These set the old --thorg-editor-transclusion-* CSS variables that wikiLink
  // and mermaid diagrams still consume. They act as general-purpose "editor element"
  // border/background variables. Future task: migrate wikiLink/mermaid to dedicated
  // variables and remove these fields.
  readonly borderColor: string;        // -> --thorg-editor-transclusion-border
  readonly backgroundColor: string;    // -> --thorg-editor-transclusion-background
  readonly headerBackground: string;   // -> --thorg-editor-transclusion-header-background
  readonly cardBackground: string;     // -> --thorg-editor-transclusion-card-bg

  // === Per-side borders (NEW - used by transclusion container CSS) ===
  readonly borderTop: BorderEdge;
  readonly borderRight: BorderEdge;
  readonly borderBottom: BorderEdge;
  readonly borderLeft: BorderEdge;

  // === Appearance (NEW) ===
  readonly borderRadius: string;       // e.g., '8px' or '0'
  readonly boxShadow: string;          // Full box-shadow value or 'none'
  readonly background: string;         // Direct background value
  readonly padding: string;            // Container padding, e.g., '12px 14px'

  // === Accent tiers (unchanged) ===
  readonly accent: EditorTransclusionAccentTheme;

  // === Header decoration (NEW) ===
  /** Controls visibility of gradient line decorations. 'flex' to show, 'none' to hide. */
  readonly headerLineDisplay: string;

  // === Source pill styling (NEW) ===
  readonly sourcePill: TransclusionSourcePillTheme;

  // === Terminal marks - decorative marks at border endpoints (NEW) ===
  readonly terminalMarks: TransclusionTerminalMarksTheme;
}

/**
 * Full styling control for the transclusion source pill (note title badge/label).
 * Enables designs ranging from bordered badges to plain scholarly text.
 */
export interface TransclusionSourcePillTheme {
  readonly fontFamily: string;       // e.g., 'monospace' or '"Inter", sans-serif'
  readonly fontSize: string;         // e.g., '0.65rem' or '0.75rem'
  readonly fontVariant: string;      // 'normal' or 'small-caps'
  readonly letterSpacing: string;    // e.g., '0' or '0.05em'
  readonly color: string;            // Text color
  readonly hoverColor: string;       // Hover text color
  readonly background: string;       // e.g., '#2e3440' or 'transparent'
  readonly border: string;           // Full border shorthand: '1px solid #color' or 'none'
  readonly borderRadius: string;     // e.g., '3px' or '0'
  readonly padding: string;          // e.g., '2px 8px' or '0'
  readonly prefix: string;           // CSS content for ::before, e.g., '"source: "' or 'none'
  readonly prefixColor: string;      // Color for the ::before prefix text
}

/**
 * Terminal marks: decorative diamonds/squares at the top and bottom of
 * the transclusion left border. Used in the Craft scholarly design.
 */
export interface TransclusionTerminalMarksTheme {
  /** 'block' to show, 'none' to hide. Default: 'none'. */
  readonly display: string;
  /** Size of each mark (width = height). e.g., '7px'. */
  readonly size: string;
  /** Background color (typically page background for "cut-through" effect). */
  readonly background: string;
  /** Border width of each mark. e.g., '1px'. */
  readonly borderWidth: string;
}
```

**Properties kept (legacy, for wikiLink/mermaid consumers):**
- `borderColor` -- still sets `--thorg-editor-transclusion-border` (consumed by wikiLink.css, mermaidDiagram.css)
- `backgroundColor` -- still sets `--thorg-editor-transclusion-background` (consumed by mermaidDiagram.css)
- `headerBackground` -- still sets `--thorg-editor-transclusion-header-background` (consumed by wikiLink.css, mermaidDiagram.css, tableControls.css)
- `cardBackground` -- still sets `--thorg-editor-transclusion-card-bg` (no longer consumed by standardTransclusion.css, but kept for backward compat)

**Properties added:**
- Per-side borders: `borderTop`, `borderRight`, `borderBottom`, `borderLeft` (used by transclusion container CSS)
- Appearance: `borderRadius`, `boxShadow`, `background`, `padding`
- `headerLineDisplay`, `sourcePill`, `terminalMarks`

### 4.2 New CSS Variables

#### Container appearance:
| CSS Variable | Maps From | Purpose |
|---|---|---|
| `--thorg-transclusion-border-top-width` | `borderTop.width` | Top border width |
| `--thorg-transclusion-border-top-color` | `borderTop.color` | Top border color |
| `--thorg-transclusion-border-right-width` | `borderRight.width` | Right border width |
| `--thorg-transclusion-border-right-color` | `borderRight.color` | Right border color |
| `--thorg-transclusion-border-bottom-width` | `borderBottom.width` | Bottom border width |
| `--thorg-transclusion-border-bottom-color` | `borderBottom.color` | Bottom border color |
| `--thorg-transclusion-border-left-width` | `borderLeft.width` | Left border width |
| `--thorg-transclusion-border-left-color` | `borderLeft.color` | Left border color |
| `--thorg-transclusion-border-radius` | `borderRadius` | Container border radius |
| `--thorg-transclusion-box-shadow` | `boxShadow` | Container box shadow |
| `--thorg-transclusion-background` | `background` | Container background |
| `--thorg-transclusion-padding` | `padding` | Container padding |

#### Header decoration:
| CSS Variable | Maps From | Purpose |
|---|---|---|
| `--thorg-transclusion-header-line-display` | `headerLineDisplay` | Show/hide gradient lines |

#### Source pill:
| CSS Variable | Maps From | Purpose |
|---|---|---|
| `--thorg-transclusion-pill-font-family` | `sourcePill.fontFamily` | Pill font |
| `--thorg-transclusion-pill-font-size` | `sourcePill.fontSize` | Pill text size |
| `--thorg-transclusion-pill-font-variant` | `sourcePill.fontVariant` | normal/small-caps |
| `--thorg-transclusion-pill-letter-spacing` | `sourcePill.letterSpacing` | Letter spacing |
| `--thorg-transclusion-pill-color` | `sourcePill.color` | Pill text color |
| `--thorg-transclusion-pill-hover-color` | `sourcePill.hoverColor` | Pill hover color |
| `--thorg-transclusion-pill-background` | `sourcePill.background` | Pill background |
| `--thorg-transclusion-pill-border` | `sourcePill.border` | Pill border shorthand |
| `--thorg-transclusion-pill-border-radius` | `sourcePill.borderRadius` | Pill border radius |
| `--thorg-transclusion-pill-padding` | `sourcePill.padding` | Pill padding |
| `--thorg-transclusion-pill-prefix` | `sourcePill.prefix` | ::before content |
| `--thorg-transclusion-pill-prefix-color` | `sourcePill.prefixColor` | ::before color |

#### Terminal marks:
| CSS Variable | Maps From | Purpose |
|---|---|---|
| `--thorg-transclusion-terminal-display` | `terminalMarks.display` | Show/hide marks |
| `--thorg-transclusion-terminal-size` | `terminalMarks.size` | Mark dimensions |
| `--thorg-transclusion-terminal-background` | `terminalMarks.background` | Mark fill color |
| `--thorg-transclusion-terminal-border-width` | `terminalMarks.borderWidth` | Mark border width |

**Variables retained (legacy, for wikiLink/mermaid consumers):**
- `--thorg-editor-transclusion-border` -- still set by `useApplyThemeVariables`, consumed by `wikiLink.css`, `mermaidDiagram.css`, `standardTransclusion.css` (header gradient)
- `--thorg-editor-transclusion-background` -- still set, consumed by `mermaidDiagram.css`
- `--thorg-editor-transclusion-header-background` -- still set, consumed by `wikiLink.css`, `mermaidDiagram.css`
- `--thorg-editor-transclusion-card-bg` -- still set for backward compat (no longer consumed by standardTransclusion.css)

**NOTE:** The transclusion container CSS (`standardTransclusion.css`) migrates to the new per-side
variables. The old variables remain exclusively for other plugin consumers (wikiLink, mermaid).
Future task: migrate wikiLink/mermaid to dedicated variables and remove old ones.

### 4.3 CSS Rule Changes (`standardTransclusion.css`)

#### Container:
```css
/* BEFORE */
.standardTransclusion {
  display: block;
  border-radius: 8px;                                               /* hardcoded */
  padding: 12px 14px;                                               /* hardcoded */
  background: color-mix(in srgb, var(--thorg-editor-transclusion-card-bg) 40%, transparent); /* hardcoded mix */
  box-shadow: 0 0 0 1px color-mix(...), 0 4px 16px -4px rgba(...); /* hardcoded */
  margin: var(--thorg-editor-spacing-md) 0;
}

/* AFTER */
.standardTransclusion {
  display: block;
  position: relative;  /* needed for terminal marks positioning */
  border-top:    var(--thorg-transclusion-border-top-width) solid var(--thorg-transclusion-border-top-color);
  border-right:  var(--thorg-transclusion-border-right-width) solid var(--thorg-transclusion-border-right-color);
  border-bottom: var(--thorg-transclusion-border-bottom-width) solid var(--thorg-transclusion-border-bottom-color);
  border-left:   var(--thorg-transclusion-border-left-width) solid var(--thorg-transclusion-border-left-color);
  border-radius: var(--thorg-transclusion-border-radius);
  padding:       var(--thorg-transclusion-padding);
  background:    var(--thorg-transclusion-background);
  box-shadow:    var(--thorg-transclusion-box-shadow);
  margin: var(--thorg-editor-spacing-md) 0;
  overflow: hidden;
}
```

#### Header gradient lines:
```css
/* BEFORE */
.standardTransclusionLineLeft {
  height: 1px;
  width: 20px;
  flex-shrink: 0;
  background: linear-gradient(90deg, transparent, var(--accent));
}

/* AFTER: add display control */
.standardTransclusionLineLeft {
  display: var(--thorg-transclusion-header-line-display);
  height: 1px;
  width: 20px;
  flex-shrink: 0;
  background: linear-gradient(90deg, transparent, var(--accent));
}

/* Same for .standardTransclusionHeaderLine */
.standardTransclusionHeaderLine {
  display: var(--thorg-transclusion-header-line-display);
  /* ... rest unchanged ... */
  /* NOTE: The gradient still references --thorg-editor-transclusion-border (legacy variable).
     This is intentional -- the legacy variable is retained and continues to be set.
     Line 96: background: linear-gradient(90deg, var(--thorg-editor-transclusion-border), transparent); */
}
```

#### Source pill:
```css
/* BEFORE */
.standardTransclusionSourcePill {
  font-size: 0.65rem;                                                  /* hardcoded */
  color: var(--thorg-editor-text-secondary);
  padding: 2px 8px;                                                    /* hardcoded */
  border: 1px solid color-mix(in srgb, var(--accent) 40%, transparent); /* hardcoded */
  border-radius: 3px;                                                   /* hardcoded */
  font-family: monospace;                                               /* hardcoded */
  background: var(--thorg-editor-background);
  cursor: pointer;
  transition: color var(--thorg-editor-transition-duration);
}

/* AFTER */
.standardTransclusionSourcePill {
  font-family:    var(--thorg-transclusion-pill-font-family);
  font-size:      var(--thorg-transclusion-pill-font-size);
  font-variant:   var(--thorg-transclusion-pill-font-variant);
  letter-spacing: var(--thorg-transclusion-pill-letter-spacing);
  color:          var(--thorg-transclusion-pill-color);
  background:     var(--thorg-transclusion-pill-background);
  border:         var(--thorg-transclusion-pill-border);
  border-radius:  var(--thorg-transclusion-pill-border-radius);
  padding:        var(--thorg-transclusion-pill-padding);
  cursor: pointer;
  transition: color var(--thorg-editor-transition-duration);
}

.standardTransclusionSourcePill:hover {
  color: var(--thorg-transclusion-pill-hover-color);
}

/* NEW: prefix pseudo-element */
.standardTransclusionSourcePill::before {
  content: var(--thorg-transclusion-pill-prefix);
  color: var(--thorg-transclusion-pill-prefix-color);
}
```

#### Terminal marks (NEW):
```css
/* Diamond decorations at border endpoints (Craft scholarly design) */
.standardTransclusion::before,
.standardTransclusion::after {
  content: "";
  display: var(--thorg-transclusion-terminal-display);
  position: absolute;
  left: calc(-1 * var(--thorg-transclusion-terminal-size) / 2);
  width: var(--thorg-transclusion-terminal-size);
  height: var(--thorg-transclusion-terminal-size);
  background: var(--thorg-transclusion-terminal-background);
  border: var(--thorg-transclusion-terminal-border-width) solid var(--accent);
  transform: rotate(45deg);
}

.standardTransclusion::before {
  top: calc(-1 * var(--thorg-transclusion-terminal-size) / 2);
}

.standardTransclusion::after {
  bottom: calc(-1 * var(--thorg-transclusion-terminal-size) / 2);
}
```

#### Table cell context:
The existing table-cell overrides need updating for new variables:
```css
/* Transclusion in table cell - remove card appearance */
.ProseMirror td .standardTransclusion,
.milkdown-theme-nord td .standardTransclusion {
  border-radius: 0;
  box-shadow: none;
  margin: 0;
  padding: 8px 10px;
  /* Reset per-side borders for table context */
  border-top: none;
  border-right: none;
  border-bottom: none;
  border-left: none;
}

/* Hide terminal marks in table context */
.ProseMirror td .standardTransclusion::before,
.ProseMirror td .standardTransclusion::after,
.milkdown-theme-nord td .standardTransclusion::before,
.milkdown-theme-nord td .standardTransclusion::after {
  display: none;
}
```

### 4.4 Craft Theme Values

```typescript
// Craft: scholarly left-border transclusion
transclusion: {
  // Legacy fields (kept for wikiLink/mermaid consumers)
  borderColor: '#3d4048',
  backgroundColor: 'rgba(46, 52, 64, 0.5)',
  headerBackground: '#3b4252',
  cardBackground: '#2a2f3a',

  // Per-side borders: left border only
  borderTop:    { width: '0', color: 'transparent' },
  borderRight:  { width: '0', color: 'transparent' },
  borderBottom: { width: '0', color: 'transparent' },
  borderLeft:   { width: '1px', color: '#3d4048' },

  // Appearance: no card
  borderRadius: '0',
  boxShadow: 'none',
  background: 'transparent',
  padding: '1em 0 1em 1.5em',

  // Accent tiers (unchanged)
  accent: {
    primary: '#3d4048',
    secondary: '#4a4d55',
    tertiary: '#2d2f35',
  },

  // Header: no gradient lines
  headerLineDisplay: 'none',

  // Source pill: scholarly text with "source:" prefix
  sourcePill: {
    fontFamily: '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
    fontSize: '0.75rem',
    fontVariant: 'small-caps',
    letterSpacing: '0.05em',
    color: '#b8a07a',           // warm gold (reference color)
    hoverColor: '#d4bc96',
    background: 'transparent',
    border: 'none',
    borderRadius: '0',
    padding: '0',
    prefix: '"source: "',      // CSS content value (note the outer quotes)
    prefixColor: '#6b7280',    // muted text
  },

  // Terminal marks: diamond decorations
  terminalMarks: {
    display: 'block',
    size: '7px',
    background: '#1a1b1e',     // page background (punch-through effect)
    borderWidth: '1px',
  },
}
```

### 4.5 Default Theme Values (`EditorThemeDefaults.ts`)

```typescript
// Default: card-style transclusion (preserves current appearance)
transclusion: {
  borderRadius: '8px',
  padding: '12px 14px',
  headerLineDisplay: 'flex',

  sourcePill: {
    fontSize: '0.65rem',
    fontVariant: 'normal',
    letterSpacing: '0',
    borderRadius: '3px',
    padding: '2px 8px',
    prefix: 'none',           // CSS content 'none' = no content
  },

  terminalMarks: {
    display: 'none',
    size: '7px',
    borderWidth: '1px',
  },
}
```

Note: `EditorThemeDefaults` only provides layout/structural defaults. Color values
are always theme-specific and must be set in each preset.

---

## 5. Nesting Level Behavior

The `--accent` scoped variable pattern remains unchanged:
```css
.standardTransclusion          { --accent: var(--thorg-editor-transclusion-accent); }
.standardTransclusion.level-2  { --accent: var(--thorg-editor-transclusion-accent-secondary); }
.standardTransclusion.level-3  { --accent: var(--thorg-editor-transclusion-accent-tertiary); }
```

- Terminal marks use `var(--accent)` for their border color (adapts per level)
- For the scholarly design, `borderLeft` uses a static color from the theme, while
  nesting levels can override it via the existing level-2/level-3 CSS:

```css
/* Scholarly nesting: override left border color per level */
.standardTransclusion.level-2 {
  --accent: var(--thorg-editor-transclusion-accent-secondary);
  border-left-color: var(--thorg-editor-transclusion-accent-secondary);
}

.standardTransclusion.level-3 {
  --accent: var(--thorg-editor-transclusion-accent-tertiary);
  border-left-color: var(--thorg-editor-transclusion-accent-tertiary);
}
```

NOTE: This works for the craft design because left-border color should match the accent
per nesting level. For designs where per-side border colors should NOT follow the accent
(e.g., a design with static border colors), the level-specific overrides only affect
`border-left-color`, which is acceptable.

---

## 6. Complete File Change List

| File | Library | Changes |
|---|---|---|
| `ThemeProperties.ts` | thorg-core-data-only-ts | Add `BorderEdge`, update `EditorTableTheme`, rewrite `EditorTransclusionTheme`, add `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme`, extend `EditorBlockquoteTheme` with `borderWidth` |
| `EditorThemeDefaults.ts` | thorg-core-data-only-ts | Add defaults for new layout properties |
| `PreSetThemes.ts` | thorg-react-primitives | Update Craft theme with per-side borders, scholarly transclusion values |
| `useApplyThemeVariables.ts` | thorg-react-primitives | Map new ThemeProperties fields to CSS variables; add blockquote + code border variables |
| `editor-variables.css` | thorg-wysiwyg-editor-ts | Update fallback defaults, add new CSS variables, remove old shared variables |
| `editorContent.css` | thorg-wysiwyg-editor-ts | Use per-side border variables for table th/td; migrate blockquote to own variables; migrate inline code to `code.borderColor` |
| `standardTransclusion.css` | thorg-wysiwyg-editor-ts | Replace hardcoded values with CSS variables, add terminal marks, add source pill prefix |
| `tableControls.css` | thorg-wysiwyg-editor-ts | Replace `--thorg-editor-transclusion-header-background` with `--thorg-editor-surface-dark` |
| `test-fixtures.ts` | thorg-wysiwyg-editor-ts | Add focused fixtures: `craft-table`, `craft-transclusion`, `craft-transclusion-nested` |
| `craft-table-design.spec.ts` | thorg-wysiwyg-editor-ts (e2e) | Playwright E2E: Craft table scholarly appearance with screenshots |
| `craft-transclusion-design.spec.ts` | thorg-wysiwyg-editor-ts (e2e) | Playwright E2E: Craft transclusion scholarly appearance with screenshots |
| `transclusion-table-cell.spec.ts` | thorg-wysiwyg-editor-ts (e2e) | Update "keeps background color" assertion for Craft transparent background |

**NOT changed:**
- `StandardTransclusionView.tsx` -- No React component changes. Gradient lines are hidden/shown via CSS `display` variable.
- `wikiLink.css` -- Continues to consume legacy `--thorg-editor-transclusion-border` and `--thorg-editor-transclusion-header-background` variables (unchanged, future migration task).
- `mermaidDiagram.css` -- Continues to consume legacy `--thorg-editor-transclusion-*` variables (unchanged, future migration task).

---

## 7. Considerations

### 7.1 `border-collapse` Mode
The current table uses `border-collapse: separate; border-spacing: 0;` (needed for rounded
corners in card-style themes). With `border-spacing: 0`, this is visually identical to
`collapse` for non-rounded tables. No change needed.

### 7.2 Error/NotFound State Override
The transclusion error/notFound states currently override `box-shadow`. With the new
architecture, they should override the relevant per-side borders instead:
```css
.standardTransclusion.notFound,
.standardTransclusion.error {
  /* Override: change left border to error color for scholarly mode */
  border-left-color: var(--thorg-editor-error-color);
  /* Override: change box-shadow ring to error for card mode */
  /* Theme controls which borders exist, error just recolors them */
}
```

The implementor should determine the cleanest approach -- likely overriding border colors
and box-shadow to error variants, so that whichever mode is active gets error styling.

### 7.3 Nested Transclusion Padding
Currently hardcoded at `padding: 8px 10px` for nested transclusions. This should use
a CSS calc or the same padding variable with a tighter value. The implementor should
decide whether nested transclusions need a separate padding variable or can use the
container padding variable directly. PARETO: use the same variable; nesting just gets
slightly less padding via CSS override if needed.

### 7.4 Source Pill `border` -- Single Shorthand (NOT Per-Side)
The `sourcePill.border` property is a **single CSS border shorthand** for ALL sides
(e.g., `'1px solid #3d4048'` or `'none'`). Unlike the transclusion container which needs
per-side control (left-only for Craft scholarly), the source pill is a small inline element
that either has a uniform border or none. Per-side control would be over-engineering here.

The theme author computes the final color value rather than referencing dynamic CSS
variables. This is a deliberate simplification -- the current accent-based `color-mix`
behavior for the pill border is not preserved. Theme presets define the exact border
appearance.

---

## 8. Clean Breaks & Variable Migration

### 8.0 Variable Lifecycle Summary

| Variable | Status | Reason |
|---|---|---|
| `--thorg-table-border-color` | **REMOVED** | All consumers migrated (editorContent.css) |
| `--thorg-table-cell-border-color` | **REMOVED** | All consumers migrated (editorContent.css) |
| `--thorg-editor-transclusion-border` | **RETAINED** | Still consumed by `wikiLink.css`, `mermaidDiagram.css`, `standardTransclusion.css` (header gradient). Blockquote and inline code migrated away (see 8.1, 8.2). |
| `--thorg-editor-transclusion-background` | **RETAINED** | Still consumed by `mermaidDiagram.css`. |
| `--thorg-editor-transclusion-header-background` | **RETAINED** | Still consumed by `wikiLink.css`, `mermaidDiagram.css`. `tableControls.css` migrated away (see 8.3). |
| `--thorg-editor-transclusion-card-bg` | **RETAINED** | No longer consumed by `standardTransclusion.css`, but kept for backward compat in `useApplyThemeVariables`. |

Table variables are cleanly removed (all consumers migrated):

| Removed Variable | Consumers | Clean Break Migration |
|---|---|---|
| `--thorg-table-border-color` | `editorContent.css` (th) | Replaced by `--thorg-table-header-border-bottom-color` + `--thorg-table-header-border-right-color` |
| `--thorg-table-cell-border-color` | `editorContent.css` (td) | Replaced by `--thorg-table-cell-border-bottom-color` + `--thorg-table-cell-border-right-color` |

Transclusion variables that are decoupled (consumers migrated to dedicated variables, but old variable retained):

### 8.1 Blockquote: New dedicated theme properties

Currently: `border-left: 3px solid var(--thorg-editor-transclusion-border)` (wrong coupling)

Add to `EditorTheme`:
```typescript
readonly blockquote: EditorBlockquoteTheme;
```

```typescript
export interface EditorBlockquoteTheme {
  readonly borderColor: string;
  readonly borderWidth: string;
  readonly textColor: string;   // already exists as hardcoded `--thorg-editor-text-muted`
}
```

New CSS variables:
- `--thorg-editor-blockquote-border-color` (from `blockquote.borderColor`)
- `--thorg-editor-blockquote-border-width` (from `blockquote.borderWidth`)
- `--thorg-editor-blockquote-text-color` (from `blockquote.textColor`)

CSS migration in `editorContent.css`:
```css
/* BEFORE */
.ProseMirror blockquote {
  border-left: 3px solid var(--thorg-editor-transclusion-border);
  color: var(--thorg-editor-text-muted);
}

/* AFTER */
.ProseMirror blockquote {
  border-left: var(--thorg-editor-blockquote-border-width) solid var(--thorg-editor-blockquote-border-color);
  color: var(--thorg-editor-blockquote-text-color);
}
```

Craft theme values (already defined in existing `blockquote` section of PreSetThemes):
```typescript
blockquote: {
  borderColor: '#3d4048',
  borderWidth: '3px',
  textColor: '#9ca3af',
}
```

NOTE: The existing `EditorBlockquoteTheme` interface already has `borderColor` and `textColor`.
Only `borderWidth` needs to be added. Check the current interface and extend minimally.

### 8.2 Inline code: New dedicated theme properties

Currently: `border: 1px solid color-mix(in srgb, var(--thorg-editor-transclusion-border) 50%, transparent)`

Add to `EditorTheme` (or extend existing `EditorCodeTheme`):
```typescript
readonly code: EditorCodeTheme;
```

The existing `EditorCodeTheme` already has `background`, `textColor`, `borderColor`.
Use `code.borderColor` for the inline code border.

CSS migration in `editorContent.css`:
```css
/* BEFORE */
.ProseMirror :not(pre) > code {
  border: 1px solid color-mix(in srgb, var(--thorg-editor-transclusion-border) 50%, transparent);
}

/* AFTER */
.ProseMirror :not(pre) > code {
  border: 1px solid var(--thorg-editor-code-border-color);
}
```

New CSS variable:
- `--thorg-editor-code-border-color` (from `code.borderColor`)

Craft theme: `code.borderColor` already exists as `'#2d2f35'` in PreSetThemes.
Just need to wire it through useApplyThemeVariables and CSS.

### 8.3 Table controls: migrate from transclusion variable

Currently: `background: var(--thorg-editor-transclusion-header-background)`

Migration: Use `--thorg-editor-surface-dark` (the editor surface color) instead,
which is already set and is the semantically correct variable for button backgrounds.

```css
/* BEFORE */
.thorg-table-add-btn {
  background: var(--thorg-editor-transclusion-header-background);
}

/* AFTER */
.thorg-table-add-btn {
  background: var(--thorg-editor-surface-dark);
}
```

---

## 9. Future Extension Opportunities (Out of Scope)

These areas would benefit from similar theme-variable treatment in future iterations:

| Area | Current State | Recommendation |
|---|---|---|
| **Wiki-link/Mermaid variable migration** | `wikiLink.css` and `mermaidDiagram.css` consume legacy `--thorg-editor-transclusion-*` variables | Migrate to dedicated `--thorg-editor-element-border`, `--thorg-editor-element-background` variables (or per-component variables). Then remove legacy transclusion fields from `EditorTransclusionTheme`. |
| **Heading borders** | h1/h2 have hardcoded `border-bottom` | Add optional heading underline control |
| **Inline code padding/radius** | `border-radius: 4px`, `padding: 0.15em 0.4em` hardcoded | Add to `EditorCodeTheme` |
| **Table cell padding for transclusion** | Hardcoded `8px 10px` | Consider table-context transclusion padding variable |
| **Per-corner border-radius** | Not needed currently | Add if a future design requires different corner radii |

---

## 10. Focused Test Fixtures

The dev bootstrap already applies `PreSetThemes.Craft` via `useApplyThemeVariables(PreSetThemes.Craft)`,
so changes to ThemeProperties + CSS variables will immediately render in the Craft style. To verify
each element in isolation, we need **focused fixtures** that show only the element under test.

### 10.1 Current Fixtures (unchanged)

| Fixture ID | Content | Purpose |
|---|---|---|
| `simple-table` | 2x2 table with plain text | Table navigation tests |
| `mermaid-with-paragraphs` | Mermaid + surrounding paragraphs | Mermaid entry tests |

### 10.2 New Fixtures

Add to `src/internal/dev/test-fixtures.ts`:

#### `craft-table` -- Focused table fixture for Craft scholarly design

```typescript
const CRAFT_TABLE_FIXTURE: TestFixture = {
  id: 'craft-table',
  description: 'Multi-column table for verifying Craft scholarly table design',
  markdown: `# Craft Table Design

| Category | Topic | Status |
| -------- | ----- | ------ |
| Philosophy | Epistemology | Active |
| Philosophy | Ethics | Active |
| Science | Physics | Review |
| Science | Biology | Draft |
`,
};
```

Why 3 columns + 4 rows: verifies both horizontal rules (row separators) and absence of vertical
borders (column separators), plus header-to-body separator emphasis.

#### `craft-transclusion` -- Focused transclusion fixture for Craft scholarly design

```typescript
const CRAFT_TRANSCLUSION_FIXTURE: TestFixture = {
  id: 'craft-transclusion',
  description: 'Single transclusion for verifying Craft scholarly transclusion design',
  markdown: `# Craft Transclusion Design

Some introductory paragraph before the transclusion.

![[tips-and-tricks]]

Some paragraph after the transclusion.
`,
};
```

Why: isolates a single transclusion to verify left-border-only, diamond marks, scholarly source
pill with "source:" prefix, transparent background, no card styling.

#### `craft-transclusion-nested` -- Nested transclusions for nesting level verification

```typescript
const CRAFT_TRANSCLUSION_NESTED_FIXTURE: TestFixture = {
  id: 'craft-transclusion-nested',
  description: 'Nested transclusions for verifying nesting level accent colors',
  markdown: `# Nested Transclusion Design

![[features]]
`,
};
```

Why: `features` contains nested transclusions, allowing verification that accent colors
change per nesting level and left-border color adapts accordingly.

Update the `FixtureId` type:
```typescript
export type FixtureId =
  | 'simple-table'
  | 'mermaid-with-paragraphs'
  | 'craft-table'
  | 'craft-transclusion'
  | 'craft-transclusion-nested';
```

---

## 11. Implementation Order & Playwright Verification

Implementation follows a **build-up, then verify** approach. Each step builds toward the Craft
look-and-feel, with Playwright screenshots as the concrete verification mechanism.

### Phase A: Type & Variable Foundation (no visual change yet)

| Step | What | Files | Verification |
|---|---|---|---|
| A1 | Add `BorderEdge` type, update `EditorTableTheme`, `EditorTransclusionTheme`, add `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme`, extend `EditorBlockquoteTheme` | `ThemeProperties.ts` | Compiles (`npm run compile:core`) |
| A2 | Add structural defaults in `EditorThemeDefaults.ts` | `EditorThemeDefaults.ts` | Compiles |
| A3 | Update `PreSetThemes.Craft` with per-side borders, scholarly values | `PreSetThemes.ts` | Compiles |
| A4 | Wire new ThemeProperties to CSS variables in `useApplyThemeVariables`. **KEEP existing lines 108-114** (legacy transclusion variables for wikiLink/mermaid). **ADD new lines** for per-side borders, appearance, source pill, terminal marks, blockquote, and code variables. | `useApplyThemeVariables.ts` | Compiles; unit test verifies BOTH legacy and new variables are set |

**Commit milestone:** "Add theme flexibility types and wire CSS variables"

### Phase B: CSS Migration (visual changes appear)

| Step | What | Files | Verification |
|---|---|---|---|
| B1 | Update `editor-variables.css`: add new variable fallbacks. **KEEP old transclusion variable fallbacks** (`--thorg-editor-transclusion-border`, `--thorg-editor-transclusion-background`, `--thorg-editor-transclusion-header-background`). **REMOVE only** `--thorg-table-border-color` and `--thorg-table-cell-border-color` (all consumers migrated). | `editor-variables.css` | Dev server renders without broken styles |
| B2 | Migrate table CSS to per-side border variables | `editorContent.css` | `npm run dev` → `/?fixture=simple-table` shows Craft table |
| B3 | Migrate transclusion CSS: container, source pill, header lines, terminal marks | `standardTransclusion.css` | `npm run dev` → default page shows Craft transclusion |
| B4 | Migrate blockquote to own variables (clean break from transclusion) | `editorContent.css` | Blockquote renders with correct border |
| B5 | Migrate inline code border to `code.borderColor` (clean break) | `editorContent.css` | Inline code renders with correct border |
| B6 | Migrate table controls from transclusion variable | `tableControls.css` | Table add-button background correct |

**After B2:** Take Playwright screenshot of `/?fixture=simple-table` -- table should show:
- No vertical borders (column separators)
- 2px header-to-body separator
- 1px row separators between data rows
- No outer border, no rounded corners

**After B3:** Take Playwright screenshot of default page -- transclusion should show:
- Left-border only (no top/right/bottom borders)
- Diamond marks at top and bottom of left border
- Scholarly source pill: "source: <title>" in small-caps
- No gradient lines
- Transparent background, no box-shadow, no border-radius

**Commit milestone:** "Migrate CSS to theme-controlled variables for Craft scholarly design"

### Phase C: Focused Fixtures & Playwright Verification

| Step | What | Files | Verification |
|---|---|---|---|
| C1 | Add focused test fixtures (`craft-table`, `craft-transclusion`, `craft-transclusion-nested`) | `test-fixtures.ts` | Fixtures load in dev server |
| C2 | Add `e2e/craft-table-design.spec.ts` with Playwright screenshot tests | `craft-table-design.spec.ts` | Tests pass, screenshots match Craft design |
| C3 | Add `e2e/craft-transclusion-design.spec.ts` with Playwright screenshot tests | `craft-transclusion-design.spec.ts` | Tests pass, screenshots match Craft design |
| C4 | Run existing E2E suite to verify no regressions | All existing `e2e/*.spec.ts` | All pass |
| C5 | Update existing `table-styling.spec.ts` for new CSS variable names | `table-styling.spec.ts` | Tests pass with updated variable references |

**Commit milestone:** "Add focused fixtures and Playwright visual verification for Craft design"

---

## 12. Playwright E2E Test Specs (Concrete)

### 12.1 `e2e/craft-table-design.spec.ts`

```typescript
import { test, expect } from '@playwright/test';
import { gotoWithFixture, waitForEditorReady, waitForTable } from './helpers/editor-helpers';

test.describe('Craft Table Design', () => {
  test.describe('GIVEN a table rendered with the Craft theme', () => {
    test('THEN it should display Craft scholarly style (screenshot)', async ({ page }) => {
      // GIVEN
      await gotoWithFixture(page, 'craft-table');
      await waitForEditorReady(page);
      const table = await waitForTable(page);

      // THEN: visual verification via screenshot
      await expect(table).toHaveScreenshot('craft-table-scholarly.png');
    });

    test('THEN header cells should have 2px bottom border and no right border', async ({ page }) => {
      await gotoWithFixture(page, 'craft-table');
      await waitForEditorReady(page);
      const table = await waitForTable(page);

      // WHEN: inspect header cell computed styles
      const headerCell = table.locator('th').first();
      const borderBottom = await headerCell.evaluate(
        (el) => getComputedStyle(el).borderBottomWidth
      );
      const borderRight = await headerCell.evaluate(
        (el) => getComputedStyle(el).borderRightWidth
      );

      // THEN: scholarly horizontal rule, no vertical border
      expect(borderBottom).toBe('2px');
      expect(borderRight).toBe('0px');
    });

    test('THEN body cells should have 1px bottom border and no right border', async ({ page }) => {
      await gotoWithFixture(page, 'craft-table');
      await waitForEditorReady(page);
      const table = await waitForTable(page);

      // WHEN: inspect first body cell (not in last row)
      const bodyCell = table.locator('td').first();
      const borderBottom = await bodyCell.evaluate(
        (el) => getComputedStyle(el).borderBottomWidth
      );
      const borderRight = await bodyCell.evaluate(
        (el) => getComputedStyle(el).borderRightWidth
      );

      // THEN
      expect(borderBottom).toBe('1px');
      expect(borderRight).toBe('0px');
    });

    test('THEN table should have no outer border and no border-radius', async ({ page }) => {
      await gotoWithFixture(page, 'craft-table');
      await waitForEditorReady(page);
      const table = await waitForTable(page);

      const borderRadius = await table.evaluate(
        (el) => getComputedStyle(el).borderRadius
      );

      // THEN: Craft sets outerBorderWidth: '0' and borderRadius: '0'
      expect(borderRadius).toBe('0px');
    });
  });
});
```

### 12.2 `e2e/craft-transclusion-design.spec.ts`

```typescript
import { test, expect } from '@playwright/test';
import { gotoWithFixture, waitForEditorReady } from './helpers/editor-helpers';

test.describe('Craft Transclusion Design', () => {
  test.describe('GIVEN a transclusion rendered with the Craft theme', () => {
    test('THEN it should display Craft scholarly style (screenshot)', async ({ page }) => {
      // GIVEN
      await gotoWithFixture(page, 'craft-transclusion');
      await waitForEditorReady(page);

      // Wait for transclusion to resolve
      const transclusion = page.locator('.standardTransclusion').first();
      await transclusion.waitFor({ state: 'visible' });

      // THEN: visual verification via screenshot
      await expect(transclusion).toHaveScreenshot('craft-transclusion-scholarly.png');
    });

    test('THEN container should have only a left border', async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
      await waitForEditorReady(page);
      const transclusion = page.locator('.standardTransclusion').first();
      await transclusion.waitFor({ state: 'visible' });

      // WHEN: inspect computed styles
      const styles = await transclusion.evaluate((el) => {
        const cs = getComputedStyle(el);
        return {
          borderLeftWidth: cs.borderLeftWidth,
          borderTopWidth: cs.borderTopWidth,
          borderRightWidth: cs.borderRightWidth,
          borderBottomWidth: cs.borderBottomWidth,
          borderRadius: cs.borderRadius,
          boxShadow: cs.boxShadow,
        };
      });

      // THEN: left-border only, no card styling
      expect(styles.borderLeftWidth).toBe('1px');
      expect(styles.borderTopWidth).toBe('0px');
      expect(styles.borderRightWidth).toBe('0px');
      expect(styles.borderBottomWidth).toBe('0px');
      expect(styles.borderRadius).toBe('0px');
      expect(styles.boxShadow).toBe('none');
    });

    test('THEN source pill should show "source:" prefix in small-caps', async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
      await waitForEditorReady(page);
      const pill = page.locator('.standardTransclusionSourcePill').first();
      await pill.waitFor({ state: 'visible' });

      // WHEN: inspect pill styles
      const styles = await pill.evaluate((el) => {
        const cs = getComputedStyle(el);
        const beforeContent = getComputedStyle(el, '::before').content;
        return {
          fontVariant: cs.fontVariant,
          background: cs.backgroundColor,
          border: cs.borderStyle,
          prefix: beforeContent,
        };
      });

      // THEN: scholarly text pill
      expect(styles.fontVariant).toContain('small-caps');
      expect(styles.background).toBe('rgba(0, 0, 0, 0)'); // transparent
      expect(styles.border).toBe('none');
      expect(styles.prefix).toContain('source:');
    });

    test('THEN gradient header lines should be hidden', async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
      await waitForEditorReady(page);
      const headerLine = page.locator('.standardTransclusionHeaderLine').first();

      // The line element exists in DOM but should be display:none
      const display = await headerLine.evaluate(
        (el) => getComputedStyle(el).display
      );
      expect(display).toBe('none');
    });

    test('THEN terminal diamond marks should be visible', async ({ page }) => {
      await gotoWithFixture(page, 'craft-transclusion');
      await waitForEditorReady(page);
      const transclusion = page.locator('.standardTransclusion').first();
      await transclusion.waitFor({ state: 'visible' });

      // WHEN: inspect ::before pseudo-element (top diamond)
      const beforeDisplay = await transclusion.evaluate(
        (el) => getComputedStyle(el, '::before').display
      );

      // THEN: diamonds are visible
      expect(beforeDisplay).toBe('block');
    });
  });
});
```

### 12.3 Updating Existing `e2e/table-styling.spec.ts`

The existing tests reference `--thorg-table-border-color` and `--thorg-table-cell-border-color`.
After migration, update these to reference the new per-side variables. Existing assertions about
border structure (th has borders, td has borders) remain valid; only the CSS variable names change.

---

## 13. Unit Tests

### 13.1 `useApplyThemeVariables` tests

Verify that the hook correctly maps new ThemeProperties fields to CSS variables:

```typescript
describe('useApplyThemeVariables - table theme', () => {
  it('should set per-side header border variables from BorderEdge', () => {
    // GIVEN Craft theme with headerBorderBottom: { width: '2px', color: '#3d4048' }
    // WHEN useApplyThemeVariables is called
    // THEN --thorg-table-header-border-bottom-width === '2px'
    // AND --thorg-table-header-border-bottom-color === '#3d4048'
  });

  it('should set transparent right borders for Craft scholarly style', () => {
    // GIVEN Craft theme with headerBorderRight: { width: '0', color: 'transparent' }
    // WHEN useApplyThemeVariables is called
    // THEN --thorg-table-header-border-right-width === '0'
    // AND --thorg-table-header-border-right-color === 'transparent'
  });
});

describe('useApplyThemeVariables - transclusion theme', () => {
  it('should set per-side border variables', () => { /* ... */ });
  it('should set source pill variables', () => { /* ... */ });
  it('should set terminal marks variables', () => { /* ... */ });
  it('should set header line display variable', () => { /* ... */ });
});

describe('useApplyThemeVariables - clean break variables', () => {
  it('should set blockquote border variables', () => { /* ... */ });
  it('should set code border-color variable', () => { /* ... */ });
});

describe('useApplyThemeVariables - legacy transclusion variables', () => {
  it('should still set --thorg-editor-transclusion-border from legacy borderColor', () => { /* ... */ });
  it('should still set --thorg-editor-transclusion-background from legacy backgroundColor', () => { /* ... */ });
  it('should still set --thorg-editor-transclusion-header-background from legacy headerBackground', () => { /* ... */ });
  it('should still set --thorg-editor-transclusion-card-bg from legacy cardBackground', () => { /* ... */ });
});
```

---

## 14. Implementation Verification Workflow (Playwright MCP)

During implementation, use the Playwright MCP to take screenshots at key milestones.
This provides the **fast feedback loop** for confirming Craft look-and-feel.

### Verification Steps (done by implementor, not automated tests)

| After Step | Navigate To | What To Verify (Screenshot) |
|---|---|---|
| B2 | `http://localhost:5174/?fixture=craft-table` | Table: horizontal rules only, no vertical borders, 2px header rule |
| B3 | `http://localhost:5174/?fixture=craft-transclusion` | Transclusion: left border, diamonds, scholarly pill, no card |
| B3 | `http://localhost:5174` (default page) | Full page: tables + transclusions + blockquotes + code all Craft-styled |
| B4 | `http://localhost:5174` (default page) | Blockquote: left border decoupled from transclusion |
| B5 | `http://localhost:5174` (default page) | Inline code: border decoupled from transclusion |
| C1 | `http://localhost:5174/?fixture=craft-transclusion-nested` | Nested transclusion: accent colors change per level |

The implementor should:
1. Start dev server: `npm run dev -- --port 5174`
2. After each phase, use Playwright MCP `browser_navigate` + `browser_take_screenshot`
3. Compare screenshot against expected Craft design
4. If visual mismatch: fix CSS/theme values before proceeding to next step

### Screenshot Naming Convention

E2E test screenshots are stored in `e2e/` alongside the spec files (Playwright default).
Use descriptive names:
- `craft-table-scholarly.png`
- `craft-transclusion-scholarly.png`
- `craft-transclusion-nested-levels.png`

---

## 15. Regression & Existing Test Updates

| Test File | Action | Reason |
|---|---|---|
| `e2e/table-styling.spec.ts` | Update CSS variable references | Old `--thorg-table-border-color` replaced by per-side variables |
| `e2e/transclusion-table-cell.spec.ts` | **Update "keeps background color" assertion** | Craft theme sets `background: 'transparent'` for transclusions. The table-cell context CSS removes card styling (borders, shadow) but does NOT override background, so the transclusion inherits transparent background. The test at line 102-114 asserts `bg !== 'rgba(0, 0, 0, 0)' && bg !== 'transparent'`, which will fail. **Fix:** Change the assertion to verify the transclusion has valid styling rather than checking for non-transparent background. For example, assert that borders are removed and layout is correct (which is what the test truly cares about). |
| All existing `e2e/*.spec.ts` | Run full suite | Regression check |
| All vitest tests | Run `npm run test` | Unit/integration regression check |

---

## 16. Acceptance Criteria

1. **Craft table** renders scholarly: horizontal rules only, no vertical borders,
   2px header separator, no outer border, no rounded corners
   -- **Verified by:** `craft-table-design.spec.ts` screenshot + computed style assertions
2. **Craft transclusion** renders scholarly: left border with diamond marks,
   scholarly source pill with "source:" prefix, no card styling
   -- **Verified by:** `craft-transclusion-design.spec.ts` screenshot + computed style assertions
3. **Default theme** preserves current card-style appearance (visual regression-free)
   -- **Verified by:** existing E2E tests pass without screenshot changes
4. **All new properties** are theme-controlled via ThemeProperties (no CSS hardcoding)
   -- **Verified by:** unit tests on `useApplyThemeVariables`
5. **No React component changes** -- all styling achieved via CSS variables
6. **All existing tests pass** -- `npm run test` + `npx playwright test`
7. **New Playwright tests pass** with screenshot baselines for Craft design
8. **Focused fixtures render correctly** in dev server (`craft-table`, `craft-transclusion`, `craft-transclusion-nested`)
9. **Compile passes** (`./compile.sh`)
10. **Implementor verified visually** via Playwright MCP screenshots during implementation (Section 14)
