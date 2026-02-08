# Theme Properties Analysis: Design Approach Support

This document analyzes whether the eight design approaches can be fully supported by the current `ThemeProperties.ts` interface.

---

## Context: What Was Analyzed

### Design Approach Files (HTML Showcases)

Location: `libs/ui/thorg-wysiwyg-editor-ts/.ai_out/ux-design-cohesive-themes/design-approaches/`

| File | Design Name | Philosophy |
|------|-------------|------------|
| `1_craft-design-showcase.html` | Craft | Artisanal Typography - digital book aesthetic |
| `2_terminal-design-showcase.html` | Terminal | Developer-First - IDE/GitHub inspired |
| `3_structure-design-showcase.html` | Structure | Documentation-First - Notion/GitBook inspired |
| `6_nord-design-showcase.html` | Nord | Arctic Calm - Scandinavian minimalism |
| `8_zen-design-showcase.html` | Zen | Japanese Aesthetics - Ma/negative space |
| `9_flow-design-showcase.html` | Flow | Writing-First - leather notebook metaphor |
| `graph-design-showcase.html` | Graph | Connection-First - knowledge network visualization |
| `z_7_synthwave-design-showcase.html` | Synthwave | Neon Dreams - 80s retrofuturism/cyberpunk |

### ThemeProperties Interface

Location: `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`

```typescript
// Root structure
interface ThemeProperties {
  core: CoreTheme;           // backgroundColor, textColor, textOpacity, highlightColors, borderColor
  typography: TypographyTheme;   // fontFamily, fontSize (s/m/l), fontWeight (m/b), lineHeightBase
  input: InputTheme;         // Input field styling
  spacing: SpacingTheme;     // small, medium, large, xLarge
  error: ErrorTheme;         // color, borderColor
  transitions: TransitionsTheme; // durationShort, timingFunctionDefault
  borders: BordersTheme;     // widthDefault, radiusDefault
  minimap: MinimapTheme;     // Minimap component styling
  edge: EdgeTheme;           // Graph edge styling
  editor: EditorTheme;       // WYSIWYG editor (see below)
}

// Editor-specific (47 CSS variables)
interface EditorTheme {
  background: string;
  surfaceDark: string;
  text: { color, secondary, muted };
  heading: { bright, secondary };
  link: { color, hoverColor };
  state: { loadingColor, errorColor, errorBackground };
  transclusion: { borderColor, backgroundColor, headerBackground, cardBackground, accent: { primary, secondary, tertiary } };
  table: { /* 19 properties for table styling */ };
  typography: { fontFamily, fontSizeSmall };
  spacing: { xs, sm, md, contentPadding };
  borders: { radius, width };
  transitions: { duration };
}
```

---

## Summary

| Design Approach | Fully Supported? | Missing Properties Count | Coverage |
|-----------------|------------------|-------------------------|----------|
| **Craft**       | No               | ~15 properties          | ~60% |
| **Terminal**    | No               | ~18 properties          | ~55% |
| **Structure**   | No               | ~14 properties          | ~60% |
| **Nord**        | No               | ~20 properties          | ~55% |
| **Zen**         | No               | ~22 properties          | ~50% |
| **Flow**        | No               | ~17 properties          | ~80% |
| **Graph**       | No               | ~25 properties          | ~45% |
| **Synthwave**   | No               | ~20 properties          | ~50% |

**Verdict:** None of the designs can be fully stood up from current `ThemeProperties`. Common gaps exist across all eight designs.

---

## Current ThemeProperties Coverage

### What Exists

| Category | Properties | Notes |
|----------|------------|-------|
| **Core** | backgroundColor, textColor, textOpacity (secondary/tertiary), highlightBackgroundColor, highlightTextColor, borderColor | Basic coverage |
| **Typography** | fontFamily, fontSize (small/medium/large), fontWeight (medium/bold), lineHeightBase | Single font family only |
| **Editor.text** | color, secondary, muted | Good text hierarchy |
| **Editor.heading** | bright, secondary | Basic heading colors |
| **Editor.link** | color, hoverColor | Standard link states |
| **Editor.state** | loadingColor, errorColor, errorBackground | Missing warning state |
| **Editor.transclusion** | borderColor, backgroundColor, headerBackground, cardBackground, accent (primary/secondary/tertiary) | Good transclusion support |
| **Editor.table** | Extensive (19 properties) | Well covered |
| **Error** | color, borderColor | Basic error state |
| **Transitions** | durationShort, timingFunctionDefault | Basic animation |
| **Borders** | widthDefault, radiusDefault | Basic borders |
| **Spacing** | small, medium, large, xLarge | Good coverage |

---

## Missing Properties by Category

### 1. Wiki Link Styling (ALL DESIGNS)

All three designs have distinct wiki link styling that goes beyond basic link colors.

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Wiki link text color | `--craft-accent-primary` | `--term-accent-string` | `--struct-accent-link` | **MISSING** (uses generic link.color) |
| Wiki link hover color | `--craft-accent-hover` | highlight bg | `--struct-accent-link-hover` | **MISSING** |
| Wiki link background | transparent | transparent | `rgba(88,166,255,0.08)` | **MISSING** |
| Wiki link broken color | `--craft-state-error` | `--term-state-error` | `--struct-state-error` | **PARTIAL** (error.color exists) |
| Wiki link loading color | `--craft-state-loading` | `--term-state-loading` | `--struct-state-loading` | **PARTIAL** (state.loadingColor exists) |

**Recommendation:** Add `EditorWikiLinkTheme` interface with: `color`, `hoverColor`, `backgroundColor`, `hoverBackgroundColor`, `brokenColor`, `loadingColor`

---

### 2. Multiple Background Tiers (ALL DESIGNS)

All designs use 3-4 background color levels for visual depth.

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Primary/Page background | `--craft-bg-page` | `--term-bg-editor` | `--struct-bg-primary` | `editor.background` |
| Surface background | `--craft-bg-elevated` | `--term-bg-surface` | `--struct-bg-surface` | `editor.surfaceDark` |
| Elevated/Interactive | `--craft-bg-code` | `--term-bg-highlight` | `--struct-bg-elevated` | **MISSING** |
| Gutter/Panel | - | `--term-bg-gutter` | `--struct-bg-interactive` | **MISSING** |

**Recommendation:** Add to EditorTheme: `surfaceElevated`, `surfaceInteractive`, `gutterBackground`

---

### 3. Multiple Border Color Tiers (ALL DESIGNS)

All designs differentiate border emphasis levels.

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Default border | `--craft-border-rule` | `--term-border-default` | `--struct-border-default` | `core.borderColor` |
| Muted border | `--craft-border-hairline` | `--term-border-muted` | `--struct-border-muted` | **MISSING** |
| Emphasis border | `--craft-border-ornament` | `--term-border-emphasis` | `--struct-border-emphasis` | **MISSING** |

**Recommendation:** Expand border colors: `borderMuted`, `borderEmphasis`

---

### 4. Warning State (ALL DESIGNS)

Loop detection warnings use yellow/amber colors distinct from error.

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Warning text color | `--craft-state-warning` | `--term-state-warning` | `--struct-state-warning` | **MISSING** |
| Warning background | `--craft-state-warning-subtle` | `--term-state-warning-bg` | `--struct-state-warning-bg` | **MISSING** |

**Recommendation:** Add to EditorStateTheme: `warningColor`, `warningBackground`

---

### 5. Font Stack Differentiation

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Prose/Body font | `--craft-font-prose` (serif) | `--term-font-mono` | `--struct-font-prose` (sans) | `typography.fontFamily` |
| Heading font | `--craft-font-heading` (sans) | `--term-font-mono` | same as prose | **MISSING** |
| Monospace font | `--craft-font-mono` | `--term-font-mono` | `--struct-font-mono` | **MISSING** |

**Recommendation:** Add to TypographyTheme: `fontFamilyHeading`, `fontFamilyMono`

---

### 6. Code Block Styling (ALL DESIGNS)

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Code background | `--craft-bg-code` | `--term-bg-surface` | `--struct-bg-elevated` | **MISSING** |
| Inline code text | `--craft-text-body` | `--term-accent-string` | `--struct-accent-link` | **MISSING** |
| Inline code border | `--craft-border-hairline` | `--term-border-muted` | `--struct-border-muted` | **MISSING** |

**Recommendation:** Add `EditorCodeTheme`: `background`, `textColor`, `borderColor`

---

### 7. Blockquote Styling

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Border color | `--craft-border-rule` | `--term-border-emphasis` | `--struct-border-emphasis` | **MISSING** (specific) |
| Background | transparent | `--term-bg-surface` | `--struct-bg-elevated` | **MISSING** |
| Text color | `--craft-text-secondary` | `--term-accent-comment` | `--struct-text-secondary` | **PARTIAL** (text.secondary) |

**Recommendation:** Add `EditorBlockquoteTheme`: `borderColor`, `backgroundColor`

---

### 8. Line Height Variants

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Tight | `--craft-leading-tight` (1.3) | `--term-leading-tight` (1.25) | `--struct-leading-tight` (1.3) | **MISSING** |
| Normal/Body | `--craft-leading-body` (1.75) | `--term-leading-normal` (1.5) | `--struct-leading-normal` (1.6) | `typography.lineHeightBase` |
| Relaxed | `--craft-leading-relaxed` (1.9) | - | `--struct-leading-relaxed` (1.75) | **MISSING** |

**Recommendation:** Expand line heights: `lineHeightTight`, `lineHeightRelaxed`

---

### 9. Highlight/Mark Color

| Property Needed | Craft | Terminal | Structure | ThemeProperties |
|-----------------|-------|----------|-----------|-----------------|
| Highlight background | `--craft-reference-muted` | `rgba(255,166,87,0.3)` | `rgba(210,153,34,0.3)` | **MISSING** |

**Recommendation:** Add `EditorMarkTheme`: `backgroundColor`

---

### 10. Success State (Terminal Only)

| Property Needed | Terminal | ThemeProperties |
|-----------------|----------|-----------------|
| Success color | `--term-state-success` | **MISSING** |
| Success background | `--term-accent-class` | **MISSING** |

**Recommendation:** Consider adding to EditorStateTheme: `successColor`, `successBackground`

---

## Recommended ThemeProperties Additions

```typescript
// Wiki Link Theme
export interface EditorWikiLinkTheme {
  color: string;
  hoverColor: string;
  backgroundColor: string;
  hoverBackgroundColor: string;
  brokenColor: string;
}

// Additional backgrounds
export interface EditorTheme {
  // ... existing ...
  surfaceElevated: string;    // NEW
  surfaceInteractive: string; // NEW
  gutterBackground: string;   // NEW
}

// Expanded state colors
export interface EditorStateTheme {
  // ... existing ...
  warningColor: string;       // NEW
  warningBackground: string;  // NEW
  successColor?: string;      // NEW (optional)
  successBackground?: string; // NEW (optional)
}

// Border tiers
export interface EditorBordersTheme {
  // ... existing ...
  colorMuted: string;    // NEW
  colorEmphasis: string; // NEW
}

// Typography expansion
export interface TypographyTheme {
  // ... existing ...
  fontFamilyHeading?: string; // NEW
  fontFamilyMono: string;     // NEW
  lineHeightTight: string;    // NEW
  lineHeightRelaxed: string;  // NEW
}

// Code styling
export interface EditorCodeTheme {
  background: string;
  textColor: string;
  borderColor: string;
}

// Blockquote styling
export interface EditorBlockquoteTheme {
  borderColor: string;
  backgroundColor: string;
}

// Mark/highlight styling
export interface EditorMarkTheme {
  backgroundColor: string;
}
```

---

## Priority Ranking

| Priority | Category | Impact | Effort |
|----------|----------|--------|--------|
| **P0** | Wiki Link Theme | All designs need distinct wiki link styling | Medium |
| **P0** | Warning State | Loop detection is critical UX | Low |
| **P1** | Multiple Backgrounds | Visual depth consistency | Medium |
| **P1** | Border Tiers | Subtle visual hierarchy | Low |
| **P1** | Monospace Font | Code blocks need proper font | Low |
| **P2** | Code Block Theme | Important for technical users | Medium |
| **P2** | Line Height Variants | Reading comfort | Low |
| **P3** | Blockquote Theme | Minor visual element | Low |
| **P3** | Mark/Highlight | Specialized feature | Low |
| **P3** | Success State | Terminal-specific | Low |

---

## Additional Design Analyses

### Nord Design (Arctic Calm)

**Philosophy:** Serene, focused workspace using the official Nord 16-color palette. Cool blues and teals reduce eye strain while maintaining semantic clarity.

| Property Needed | Nord Variable | ThemeProperties Status |
|-----------------|---------------|------------------------|
| Heading color hierarchy | `--text-heading` | MISSING - only generic text colors |
| Link visited state | `--link-visited` | MISSING |
| Code background (semi-transparent) | `--bg-code` | MISSING |
| Border hierarchy (3 levels) | `--border-subtle/normal/strong` | MISSING - single borderColor |
| Warning state | `--state-warning`, `--state-warning-bg` | MISSING |
| Success state | `--state-success` | MISSING |
| Blockquote border | uses `--nord9` | MISSING |
| Mark/Highlight background | `rgba(235, 203, 139, 0.25)` | MISSING |
| Line heights (semantic) | `--leading-tight/normal/relaxed` | MISSING - single lineHeightBase |
| Font sizes (6 heading + 4 body) | `--font-h1` through `--font-h6` | MISSING - only 3 sizes |

**Unique:** Multi-tier border opacity system (4%, 8%, 12% white) for visual hierarchy.

---

### Zen Design (Japanese Minimalism)

**Philosophy:** "Ma" (negative space) principle - warm grays, single sage-green accent, generous whitespace. Interface fades into background.

| Property Needed | Zen Variable | ThemeProperties Status |
|-----------------|--------------|------------------------|
| Line height scale | `--zen-leading-tight/normal/relaxed` | MISSING |
| Heading font sizes | `--zen-font-h1` through `--zen-h6` | MISSING |
| Extra-small spacing | `--zen-space-1`, `--zen-space-2` | MISSING - no 0.25rem/0.5rem |
| Border radius variants | `--zen-radius-sm/md/lg` | MISSING - only radiusDefault |
| Border opacity variants | `--zen-border-whisper/subtle/visible` | MISSING |
| Accent color opacity | `--zen-accent-muted/subtle` | MISSING |
| Transition slow duration | `--zen-transition-slow` | MISSING |
| Warning state | `--zen-warning`, `--zen-warning-muted` | MISSING |
| Paper/Surface colors (3 levels) | `--zen-paper-base/elevated/highlight` | MISSING |
| Monospace font | `--zen-font-mono` | MISSING |
| Letter spacing | semantic values | MISSING |

**Unique:** Opacity-based borders (4%, 8%, 12%) and granular spacing scale (10 values vs 4).

---

### Flow Design (Writing-First)

**Philosophy:** Leather notebook metaphor - marginalia exists but doesn't demand attention. "Quiet page" reading experience.

| Property Needed | Flow Variable | ThemeProperties Status |
|-----------------|---------------|------------------------|
| Line heights (prose) | `--flow-leading-tight/normal/relaxed` | MISSING |
| Font size scale | `--flow-font-base` through `--flow-font-h6` | MISSING |
| Monospace font | `--flow-font-mono` | MISSING |
| Transition normal | `--flow-transition-normal` | MISSING |
| Extra-small spacing | `--flow-spacing-xs` | MISSING |
| Border emphasis | `--flow-border-emphasis` | MISSING |
| Elevated background | `--flow-bg-elevated` | MISSING |
| Accent hover/muted | `--flow-accent-hover/muted` | MISSING |
| Warning state | `--flow-state-warning` | MISSING |
| Error background subtle | `--flow-state-error-subtle` | MISSING |

**Unique:** Transclusions use pure left-border + text opacity (92%) instead of card backgrounds. Rejects "card with background" model.

---

### Graph Design (Connection-First)

**Philosophy:** Documents as nodes in a network. Wiki links are visible threads, transclusions are portals. Deep space theme with connection semantics.

| Property Needed | Graph Variable | ThemeProperties Status |
|-----------------|----------------|------------------------|
| Outgoing link color | `--graph-edge-outgoing` (teal) | MISSING |
| Incoming link color | `--graph-edge-incoming` (amber) | MISSING |
| Embed/transclusion color | `--graph-edge-embed` (violet) | PARTIAL |
| Bidirectional link color | `--graph-edge-bidirectional` (magenta) | MISSING |
| 5-level background depth | void/node/surface/hover/selection | MISSING |
| Border glow | `--graph-border-glow` | MISSING |
| Loading state | `--graph-state-loading` | MISSING |
| Success state | `--graph-state-success` | MISSING |
| Warning background | `--graph-state-warning-bg` | MISSING |
| Transclusion portal glow | box-shadow variants | MISSING |
| Dual font families | prose + mono | MISSING |

**Unique:** Four edge types (outgoing→, incoming←, embed◇, bidirectional↔) each with base+hover+muted variants. Requires semantic color differentiation per connection type.

---

### Synthwave Design (Neon Dreams)

**Philosophy:** 1980s retrofuturism meets cyberpunk. Deep purple backgrounds with bright neon accents (cyan, magenta, pink). Electric, immersive aesthetic.

| Property Needed | Synthwave Variable | ThemeProperties Status |
|-----------------|-------------------|------------------------|
| 5-level background hierarchy | `--synth-bg-deep/base/elevated/surface/hover` | MISSING |
| 6 neon accent colors | cyan/magenta/pink/purple/blue/yellow | MISSING |
| Glow effects (4 colors) | `--synth-glow-cyan/magenta/pink/purple` | MISSING |
| Warning color + glow | `--synth-warning`, `--synth-warning-glow` | MISSING |
| Success color | `--synth-success` | MISSING |
| Heading font sizes (h1-h6) | `--synth-font-h1` through `--synth-font-h6` | MISSING |
| Line height variants | `--synth-leading-tight/normal/relaxed` | MISSING |
| 7+ spacing scale | `--synth-space-1` through `--synth-space-12` | MISSING |
| Border radius variants | `--synth-radius-sm/md/lg` | MISSING |
| Transition glow duration | `--synth-transition-glow` | MISSING |
| 3 border styles | subtle/normal/neon | MISSING |
| Display font family | `--synth-font-display` | MISSING |

**Unique:** Glow paired with base colors for all neon accents. Animation keyframes for pulse effects. Requires shadow/glow theme system.

---

## Cross-Design Gap Analysis

Properties missing across **ALL 8 DESIGNS**:

| Gap | Designs Affected | Severity |
|-----|------------------|----------|
| **Warning State** | All 8 | P0 - Critical for loop detection |
| **Line Height Variants** (tight/normal/relaxed) | All 8 | P1 |
| **Monospace Font Family** | All 8 | P1 |
| **Heading Font Sizes** (h1-h6 scale) | All 8 | P1 |
| **Border Color Tiers** (muted/default/emphasis) | All 8 | P1 |
| **Background Tiers** (3-5 levels) | All 8 | P1 |
| **Extra-Small Spacing** | 6 of 8 | P2 |
| **Border Radius Variants** | 5 of 8 | P2 |
| **Success State** | 5 of 8 | P2 |
| **Glow/Shadow Colors** | 3 of 8 (Graph, Synthwave, Nord) | P3 |

---

## Conclusion

The current `ThemeProperties` interface provides a foundation (~50-80% coverage depending on design) but cannot fully support any of the eight design directions without additions.

### Critical Gaps (All Designs)

1. **Warning state colors** - Required for loop detection UX
2. **Line height variants** - All designs use tight/normal/relaxed
3. **Monospace font family** - Essential for code rendering
4. **Heading font size scale** - All designs define h1-h6 sizes
5. **Border color tiers** - All designs use 2-3 border intensity levels
6. **Background elevation tiers** - All designs use 3-5 background levels

### Design-Specific Unique Requirements

| Design | Unique Need |
|--------|-------------|
| Graph | 4 edge types with directional semantics |
| Synthwave | Glow/shadow color system |
| Zen | Opacity-based borders |
| Flow | No-background transclusion model |
| Nord | Semi-transparent code backgrounds |

**Estimated additions:** **20-25 new properties** across existing interfaces to achieve full design flexibility for all 8 approaches.
