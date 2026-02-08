# Direction 3: "Craft" - Artisanal Typography Design

## Design Thesis

The editor is a digital book. Typography is elevated to art form. Every character, every margin, every spacing decision honors centuries of typographic tradition. Inspired by Typora, LaTeX documents, and beautifully typeset books: the reader experiences craft in every line.

## Principles Emphasized

| Principle | Application |
|-----------|-------------|
| **Visual Hierarchy as Narrative** | Classical typographic hierarchy guides the eye through document structure |
| **Cognitive Economy** | Restrained decoration; ornament only where it serves meaning |
| **Perceptual Grouping** | Generous margins and careful spacing create natural sections |
| **Consistency as Trust** | Mathematical proportions create visual rhythm the reader can trust |

## Design Philosophy

### Core Metaphor: The Scholarly Manuscript
Imagine a beautifully typeset academic paper or a well-crafted technical book. The page has generous margins. The type is set with care. Footnotes and references exist but do not distract. The craft is evident but never shouts.

### Key Differentiators from Flow and Structure
1. **Transclusions as scholarly marginalia**: Sidebar-style or footnote-style treatment, not inline cards or simple borders
2. **Wiki-links as scholarly references**: Small-caps or understated styling, like citations
3. **Serif typography option**: Optimized for long-form reading (with mono alternative for code)
4. **Golden ratio proportions**: Spacing and sizing based on mathematical harmony
5. **Restrained color**: Near-monochrome with single accent for emphasis

---

## Color Palette

### Base Colors
```css
/* Craft theme: Warm paper-like backgrounds, ink-like text */
--craft-bg-page: #1a1b1e;           /* Deep charcoal, like quality paper in dark mode */
--craft-bg-margin: #15161a;         /* Margin areas, slightly darker */
--craft-bg-elevated: #222428;       /* Elevated surfaces, subtle lift */
--craft-bg-code: #1e1f23;           /* Code background, barely different */

--craft-text-body: #d8dce3;         /* Primary text, warm off-white */
--craft-text-heading: #f0f2f5;      /* Headings, slightly brighter */
--craft-text-secondary: #9ca3af;    /* Secondary, muted */
--craft-text-tertiary: #6b7280;     /* Footnotes, very subtle */

--craft-border-hairline: #2d2f35;   /* Barely visible rules */
--craft-border-rule: #3d4048;       /* Horizontal rules, visible but quiet */
--craft-border-ornament: #4a4d55;   /* Decorative borders when needed */
```

### Accent Colors (Restrained)
```css
/* Single accent: Deep scholarly blue - used sparingly */
--craft-accent-primary: #6b8cce;    /* Links, key references */
--craft-accent-hover: #8ba3db;      /* Hover state */
--craft-accent-muted: #3d4a66;      /* Subtle backgrounds */
--craft-accent-faint: rgba(107, 140, 206, 0.08);

/* Reference colors - for transclusion source attribution */
--craft-reference: #b8a07a;         /* Warm gold, like page numbers */
--craft-reference-hover: #d4bc96;
--craft-reference-muted: rgba(184, 160, 122, 0.15);
```

### Semantic Colors
```css
/* States - kept very subtle */
--craft-state-error: #cf6679;       /* Muted rose, not harsh red */
--craft-state-error-subtle: rgba(207, 102, 121, 0.1);
--craft-state-warning: #c9a962;     /* Amber, archival feel */
--craft-state-warning-subtle: rgba(201, 169, 98, 0.1);
--craft-state-loading: #5a5d66;
```

---

## Typography Scale

### Rationale
Use a classical scale based on the golden ratio (1.618) or augmented fourth (1.414). Headings are distinctly larger, creating clear document structure without decoration.

```css
/* Golden ratio scale from 16px base */
--craft-font-base: 1rem;            /* 16px - body text */
--craft-font-sm: 0.875rem;          /* 14px - captions, source references */
--craft-font-xs: 0.75rem;           /* 12px - footnotes, marginal notes */

/* Headings: Augmented fourth (1.414) for restrained elegance */
--craft-font-h6: 1rem;              /* 16px */
--craft-font-h5: 1.125rem;          /* 18px */
--craft-font-h4: 1.266rem;          /* 20.3px */
--craft-font-h3: 1.414rem;          /* 22.6px */
--craft-font-h2: 1.602rem;          /* 25.6px */
--craft-font-h1: 2rem;              /* 32px */

/* Special sizes */
--craft-font-title: 2.25rem;        /* 36px - document title only */
--craft-font-small-caps: 0.875rem;  /* For wiki-links */

/* Line heights - generous for readability */
--craft-leading-tight: 1.3;         /* Headings */
--craft-leading-body: 1.75;         /* Body text - very generous */
--craft-leading-relaxed: 1.9;       /* Extended reading */

/* Letter spacing */
--craft-tracking-tight: -0.02em;    /* Large headings */
--craft-tracking-normal: 0;         /* Body */
--craft-tracking-caps: 0.05em;      /* Small caps, uppercase */

/* Font stacks */
--craft-font-prose: "Charter", "Georgia", "Cambria", serif;
--craft-font-heading: "Inter", -apple-system, BlinkMacSystemFont, sans-serif;
--craft-font-mono: "JetBrains Mono", "Fira Code", "Source Code Pro", monospace;
```

### Heading Styles
```css
/* Document title - special treatment */
.document-title {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-title);
  font-weight: 700;
  color: var(--craft-text-heading);
  letter-spacing: var(--craft-tracking-tight);
  line-height: var(--craft-leading-tight);
  margin: 0 0 0.5em;
  text-align: center; /* Optional: centered titles */
}

h1 {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-h1);
  font-weight: 600;
  color: var(--craft-text-heading);
  letter-spacing: var(--craft-tracking-tight);
  line-height: var(--craft-leading-tight);
  margin: 2.5em 0 0.75em;
  /* No underlines or decorations - size alone creates hierarchy */
}

h2 {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-h2);
  font-weight: 600;
  color: var(--craft-text-heading);
  margin: 2em 0 0.6em;
}

h3 {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-h3);
  font-weight: 600;
  color: var(--craft-text-heading);
  margin: 1.75em 0 0.5em;
}

/* h4-h6: Same font but smaller sizes */
h4, h5, h6 {
  font-family: var(--craft-font-heading);
  font-weight: 600;
  color: var(--craft-text-body);
  margin: 1.5em 0 0.4em;
}

/* Body paragraphs */
p {
  font-family: var(--craft-font-prose);
  font-size: var(--craft-font-base);
  line-height: var(--craft-leading-body);
  color: var(--craft-text-body);
  margin: 0 0 1em;
  /* First line indent for subsequent paragraphs (optional) */
}

p + p {
  text-indent: 1.5em;
  margin-top: -0.25em; /* Tighten gap when indented */
}
```

---

## Component Specifications

### Wiki-Links

#### Design Philosophy
Wiki-links are scholarly references. They should feel like citations or cross-references in an academic work - present but not flashy. Small-caps treatment provides distinction without color overload.

#### Visual Treatment
```
Default:     [[welcome]] appears as WELCOME in small-caps, accent-colored
Hover:       Underline appears, color brightens slightly
```

#### States

| State | Visual Treatment |
|-------|------------------|
| **Resolved** | Small-caps in accent color, letter-spacing: 0.05em |
| **Hover** | Underline appears, color brightens |
| **Loading** | Tertiary color, no small-caps, subtle pulse |
| **Broken** | Error color, strikethrough decoration |
| **Error** | Error color, subtle error background |

#### CSS Specification
```css
.wikiLink {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-small-caps);
  font-variant: small-caps;
  letter-spacing: var(--craft-tracking-caps);
  color: var(--craft-accent-primary);
  text-decoration: none;
  cursor: pointer;
  transition: color 200ms ease, text-decoration-color 200ms ease;
}

.wikiLink:hover {
  color: var(--craft-accent-hover);
  text-decoration: underline;
  text-decoration-thickness: 1px;
  text-underline-offset: 3px;
  text-decoration-color: var(--craft-accent-muted);
}

.wikiLink.loading {
  font-variant: normal;
  text-transform: none;
  color: var(--craft-state-loading);
  animation: craft-pulse 2s ease-in-out infinite;
}

@keyframes craft-pulse {
  0%, 100% { opacity: 0.7; }
  50% { opacity: 0.4; }
}

.wikiLink.broken {
  color: var(--craft-state-error);
  text-decoration: line-through;
  text-decoration-thickness: 1px;
}

.wikiLink.error {
  color: var(--craft-state-error);
  background: var(--craft-state-error-subtle);
  padding: 0 4px;
  border-radius: 2px;
}
```

#### Alternative: Footnote-Style Reference Numbers
For a more scholarly feel, wiki-links can display as superscript reference numbers:
```css
.wikiLink.footnote-style {
  font-variant: normal;
  font-size: var(--craft-font-xs);
  vertical-align: super;
  color: var(--craft-accent-primary);
}

.wikiLink.footnote-style::before {
  content: "[";
}
.wikiLink.footnote-style::after {
  content: "]";
}
```

---

### Transclusions

#### Design Philosophy
Transclusions are like extended quotations or marginalia in scholarly works. They should be clearly distinguished but feel like part of the document's scholarly apparatus, not foreign UI elements.

Two treatment options:

**Option A: Block Quote Style** - Indented with ornamental rule
**Option B: Marginal Note Style** - In the margin with connecting line (requires wider viewport)

This specification uses Option A as the primary approach with Option B as enhancement.

#### Visual Concept (Option A: Block Quote Style)
```
    _______________________________________________________________
   |
   |     SOURCE: parent-note
   |  _____________________________________________________________
   |
   |     Transcluded content appears with a subtle left ornament,
   |     distinguished by a slightly different background and
   |     refined typographic treatment. The content feels like
   |     an extended quotation from another work.
   |  _____________________________________________________________
   |
```

#### Structure
1. **Left ornament**: Vertical hairline with optional terminal marks
2. **Source attribution**: Small, positioned above content like a header note
3. **Content area**: Very subtle background, same typography slightly dimmed
4. **Bottom rule**: Optional hairline to close the quotation

#### CSS Specification
```css
.standardTransclusion {
  position: relative;
  margin: 1.5em 0;
  padding: 1em 0 1em 1.5em;

  /* Left ornamental border */
  border-left: 1px solid var(--craft-border-rule);
}

/* Optional: Terminal marks on border */
.standardTransclusion::before,
.standardTransclusion::after {
  content: "";
  position: absolute;
  left: -1px;
  width: 8px;
  height: 1px;
  background: var(--craft-border-rule);
}

.standardTransclusion::before {
  top: 0;
}

.standardTransclusion::after {
  bottom: 0;
}

/* Nesting: deeper indentation, darker left border */
.standardTransclusion.level-2 {
  margin-left: 1.5em;
  border-left-color: var(--craft-border-ornament);
}

.standardTransclusion.level-3 {
  margin-left: 1.5em;
  border-left-color: var(--craft-border-hairline);
}

/* Header: Source attribution */
.standardTransclusionHeader {
  margin-bottom: 0.75em;
}

.standardTransclusionSourcePill {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-xs);
  font-variant: small-caps;
  letter-spacing: var(--craft-tracking-caps);
  color: var(--craft-reference);
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
  transition: color 200ms ease;
}

.standardTransclusionSourcePill::before {
  content: "source: ";
  color: var(--craft-text-tertiary);
}

.standardTransclusionSourcePill:hover {
  color: var(--craft-reference-hover);
}

/* Content area */
.standardTransclusionContent {
  font-family: var(--craft-font-prose);
  color: var(--craft-text-secondary);
  font-size: var(--craft-font-base);
  line-height: var(--craft-leading-body);
}

/* Nested transclusions */
.standardTransclusionContent .standardTransclusion {
  margin: 1em 0;
}
```

#### Option B: Marginal Note Style (Wide Viewport Enhancement)
For viewports > 1200px, transclusions can appear in the margin:
```css
@media (min-width: 1200px) {
  .standardTransclusion.marginal {
    position: absolute;
    right: -280px;
    width: 250px;
    margin: 0;
    padding: 0.75em;
    border-left: none;
    border-top: 1px solid var(--craft-border-hairline);
    font-size: var(--craft-font-sm);
  }

  .standardTransclusion.marginal::before,
  .standardTransclusion.marginal::after {
    display: none;
  }

  /* Connecting line to main text */
  .standardTransclusion.marginal .standardTransclusionConnector {
    position: absolute;
    left: -30px;
    top: 50%;
    width: 28px;
    height: 1px;
    background: var(--craft-border-hairline);
  }
}
```

#### State Variations

**Loading State**
```css
.standardTransclusion.loading {
  border-left-style: dashed;
}

.standardTransclusion.loading .standardTransclusionContent {
  color: var(--craft-text-tertiary);
  font-style: italic;
}

.standardTransclusion.loading .standardTransclusionContent::after {
  content: "...";
  animation: craft-ellipsis 1.5s steps(3, end) infinite;
}

@keyframes craft-ellipsis {
  0% { content: ""; }
  33% { content: "."; }
  66% { content: ".."; }
  100% { content: "..."; }
}
```

**Error/Not Found States**
```css
.standardTransclusion.error,
.standardTransclusion.notFound {
  border-left-color: var(--craft-state-error);
}

.standardTransclusion.error::before,
.standardTransclusion.error::after,
.standardTransclusion.notFound::before,
.standardTransclusion.notFound::after {
  background: var(--craft-state-error);
}

.standardTransclusionNotFound,
.standardTransclusionError {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-sm);
  font-style: italic;
  color: var(--craft-state-error);
}
```

**Loop Detected**
```css
.standardTransclusionLoopMessage {
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-sm);
  font-style: italic;
  color: var(--craft-state-warning);
}

.standardTransclusionLoopMessage::before {
  content: "circular reference";
  font-variant: small-caps;
  letter-spacing: var(--craft-tracking-caps);
  margin-right: 0.5em;
}
```

---

### Tables

#### Design Philosophy
Tables are scholarly apparatus - data presented with clarity and restraint. Clean lines, careful alignment, no excessive borders. The table should feel like it belongs in a well-typeset journal.

#### Visual Treatment
```css
table {
  border-collapse: collapse;
  width: auto;
  margin: 2em 0;
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-sm);
}

/* Caption (if supported) */
caption {
  font-family: var(--craft-font-prose);
  font-size: var(--craft-font-sm);
  font-style: italic;
  color: var(--craft-text-secondary);
  margin-bottom: 0.75em;
  text-align: left;
}

thead {
  border-bottom: 2px solid var(--craft-border-rule);
}

th {
  font-weight: 600;
  color: var(--craft-text-heading);
  text-align: left;
  padding: 0.5em 1.5em 0.5em 0;
  vertical-align: bottom;
  white-space: nowrap;
}

td {
  color: var(--craft-text-body);
  padding: 0.6em 1.5em 0.6em 0;
  vertical-align: top;
  border-bottom: 1px solid var(--craft-border-hairline);
}

/* Remove bottom border from last row */
tbody tr:last-child td {
  border-bottom: none;
}

/* Subtle hover */
tbody tr:hover td {
  background: var(--craft-accent-faint);
}

/* Numeric columns right-aligned */
td[data-type="number"],
th[data-type="number"] {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
```

#### Table Notes (Footnotes Below Table)
```css
.table-notes {
  font-family: var(--craft-font-prose);
  font-size: var(--craft-font-xs);
  color: var(--craft-text-tertiary);
  margin-top: 0.5em;
  padding-top: 0.5em;
  border-top: 1px solid var(--craft-border-hairline);
}
```

---

### Blockquotes

#### Design Philosophy
Blockquotes are borrowed words. They should be clearly attributed and visually distinct but not overwhelming. A restrained left border and subtle styling.

```css
blockquote {
  font-family: var(--craft-font-prose);
  font-size: var(--craft-font-base);
  line-height: var(--craft-leading-body);
  color: var(--craft-text-secondary);
  margin: 1.5em 0;
  padding: 0 0 0 1.5em;
  border-left: 3px solid var(--craft-border-rule);
  font-style: italic;
}

/* Attribution */
blockquote cite {
  display: block;
  font-style: normal;
  font-size: var(--craft-font-sm);
  color: var(--craft-text-tertiary);
  margin-top: 0.5em;
}

blockquote cite::before {
  content: "-- ";
}
```

---

### Code Blocks

#### Inline Code
```css
code:not(pre code) {
  font-family: var(--craft-font-mono);
  font-size: 0.9em;
  background: var(--craft-bg-code);
  padding: 0.1em 0.35em;
  border-radius: 2px;
  color: var(--craft-text-body);
  border: 1px solid var(--craft-border-hairline);
}
```

#### Fenced Code Blocks
```css
pre {
  font-family: var(--craft-font-mono);
  font-size: 0.875em;
  line-height: 1.6;
  background: var(--craft-bg-code);
  padding: 1.25em;
  margin: 1.5em 0;
  border: 1px solid var(--craft-border-hairline);
  border-radius: 3px;
  overflow-x: auto;
}

pre code {
  background: none;
  border: none;
  padding: 0;
  color: var(--craft-text-body);
}

/* Language label - understated */
pre[data-language]::before {
  content: attr(data-language);
  display: block;
  font-family: var(--craft-font-heading);
  font-size: var(--craft-font-xs);
  font-variant: small-caps;
  letter-spacing: var(--craft-tracking-caps);
  color: var(--craft-text-tertiary);
  margin-bottom: 1em;
}
```

---

### Lists

#### Design Philosophy
Lists should feel like well-formatted prose, not UI elements. Careful indentation and typographic bullets.

```css
ul, ol {
  font-family: var(--craft-font-prose);
  font-size: var(--craft-font-base);
  line-height: var(--craft-leading-body);
  padding-left: 1.5em;
  margin: 1em 0;
}

li {
  margin: 0.25em 0;
  color: var(--craft-text-body);
}

/* Typographic bullet for unordered lists */
ul {
  list-style-type: none;
}

ul > li::before {
  content: "--";
  color: var(--craft-text-tertiary);
  display: inline-block;
  width: 1.5em;
  margin-left: -1.5em;
}

/* Ordered lists use oldstyle numerals if available */
ol {
  list-style-type: decimal;
}

ol li::marker {
  color: var(--craft-text-tertiary);
  font-variant-numeric: oldstyle-nums;
}

/* Nested lists */
ul ul, ol ul, ul ol, ol ol {
  margin: 0.25em 0;
}
```

---

## Interaction Design

### Microinteractions

| Element | Trigger | Animation | Duration |
|---------|---------|-----------|----------|
| Wiki-link | Hover | Underline fade-in, color brighten | 200ms ease |
| Source pill | Hover | Color to reference-hover | 200ms ease |
| Table row | Hover | Very subtle background | 150ms ease |
| Loading | Continuous | Opacity pulse | 2s ease-in-out |

### Focus States
Focus rings that feel crafted, not default:
```css
:focus-visible {
  outline: 1px solid var(--craft-accent-primary);
  outline-offset: 3px;
}
```

---

## Edge Cases

| Scenario | Design Response |
|----------|-----------------|
| **Empty transclusion** | Italic "Loading..." with dashed left border |
| **Very long note name** | Truncate with ellipsis; full name in tooltip |
| **3+ nesting levels** | Continue indentation; consider collapsing deeply nested content |
| **Transclusion in table cell** | Simplified: left border only, no terminal marks, reduced padding |
| **Many wiki-links in paragraph** | Small-caps provide visual rhythm without overwhelming |
| **Broken link in transclusion** | Left border turns to error color; subtle error message |

### Transclusion in Table Cell
```css
td .standardTransclusion {
  margin: 0.25em 0;
  padding: 0.25em 0 0.25em 0.75em;
}

td .standardTransclusion::before,
td .standardTransclusion::after {
  display: none; /* Remove ornamental marks in constrained space */
}

td .standardTransclusionHeader {
  margin-bottom: 0.25em;
}

td .standardTransclusionSourcePill {
  font-size: var(--craft-font-xs);
}
```

---

## Accessibility Specification

### Color Contrast
| Element | Foreground | Background | Ratio |
|---------|------------|------------|-------|
| Body text | #d8dce3 | #1a1b1e | 10.4:1 |
| Wiki-link | #6b8cce | #1a1b1e | 5.2:1 |
| Secondary text | #9ca3af | #1a1b1e | 5.8:1 |
| Reference | #b8a07a | #1a1b1e | 6.1:1 |
| Error | #cf6679 | #1a1b1e | 5.5:1 |

All ratios exceed WCAG AA (4.5:1 for normal text).

### Keyboard Navigation
- Tab order follows document flow: links, source pills, interactive elements
- Enter/Space activates links
- Focus ring is subtle but visible (1px accent outline with offset)

### Screen Reader Considerations
- Wiki-links: `role="link"`, announce link target
- Transclusions: `role="region"`, `aria-label="Embedded content from [note-name]"`
- Loading states: `aria-busy="true"`, `aria-live="polite"`
- Small-caps rendering: Ensure text is still announced correctly (CSS small-caps, not uppercase text)

---

## Trade-off Analysis

| Strength | Weakness |
|----------|----------|
| Beautiful typography creates pleasant reading experience | Serif fonts may feel less "technical" to some engineers |
| Restrained color palette is calming and professional | Limited color coding means less semantic differentiation |
| Scholarly metaphor fits knowledge management well | May feel "old-fashioned" compared to modern UI |
| Small-caps wiki-links are distinctive without color overload | Small-caps can be harder to scan quickly |
| Mathematical proportions create visual harmony | Less flexible for rapid prototyping or theming |
| Excellent for long-form reading and writing | May feel "fancy" for quick note-taking |

**Best suited for**: Users who value beautiful typography and extended reading comfort. Writers creating polished documents. Those who prefer understated elegance. Academic or research-focused users.

**Not ideal for**: Users who want bright, colorful interfaces. Quick note-takers who prioritize speed over aesthetics. Those who find serif fonts harder to read on screens.

---

## Implementation Handoff Notes

### CSS Variable Migration
Replace current variables with `--craft-*` namespace. Key architectural notes:

1. **Font loading**: Charter is the primary serif; provide fallbacks (Georgia, Cambria)
2. **System font usage**: Sans-serif headings use system fonts (Inter or system stack)
3. **Monospace**: JetBrains Mono preferred; Fira Code as alternative

### Font Loading Strategy
```css
/* Recommend self-hosting or using system fonts as fallback */
@font-face {
  font-family: 'Charter';
  src: local('Charter'), local('XCharter');
  /* If not available, Georgia provides similar feel */
}
```

### Key Dependencies
- No external icons required
- Fonts: Charter (or Georgia fallback), Inter (or system fallback), JetBrains Mono
- CSS features: `font-variant: small-caps`, `font-variant-numeric: oldstyle-nums`

### Animation Performance
- All animations use opacity only (GPU accelerated)
- Transitions are 200ms ease - slightly longer than other themes for refined feel
- Avoid animating layout properties

### Testing Priorities
1. Typography readability across different viewport sizes
2. Wiki-link small-caps recognition speed
3. Transclusion boundary clarity with minimal decoration
4. Long-form reading comfort (extended sessions)

### Open Questions for Development
1. Should the optional paragraph indentation be enabled by default?
2. How to handle note names that are all-caps (double small-caps)?
3. Should marginal note transclusions (Option B) be implemented initially or deferred?
4. Consider a toggle for serif vs sans-serif body text preference?
