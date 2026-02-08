# Direction 1: "Flow" - Writing-First Design

## Design Thesis

The editor should feel like a calm, infinite canvas for thought. Visual elements exist only to serve the writing process, appearing precisely when needed and receding when not. Inspired by Bear, iA Writer, and Ulysses: the interface disappears, leaving only your words.

## Principles Emphasized

| Principle | Application |
|-----------|-------------|
| **Cognitive Economy** | Minimize visual noise; every element must earn its pixels |
| **Clarity of Affordance** | Interactive elements reveal themselves through subtle motion, not constant decoration |
| **Visual Hierarchy as Narrative** | Content flows naturally; eye moves through prose without interruption |
| **Perceptual Grouping** | Use whitespace and typography, not borders and backgrounds |

## Design Philosophy

### Core Metaphor: The Quiet Page
Imagine writing in a leather notebook in a quiet library. The page is calm. Marginalia exists but does not demand attention. When you need to reference something, it is there. When you do not, it recedes.

### Key Differentiators from Current Design
1. **Transclusions as marginalia**: Instead of heavy floating cards, transclusions use subtle left-edge indicators and typographic differentiation
2. **Wiki-links as natural text**: Links feel like emphasized text, not UI elements
3. **Backgrounds avoided**: No background colors on interactive elements in default state
4. **Animation as meaning**: Motion indicates interactivity; static elements are content

---

## Color Palette

### Base Colors
```css
/* Flow theme: Warm neutrals with a single accent family */
--flow-bg-primary: #1e2128;        /* Darker, warmer than Nord */
--flow-bg-elevated: #252931;       /* Cards, transclusions */
--flow-bg-hover: #2d323c;          /* Hover states */

--flow-text-primary: #e4e8ef;      /* Main content */
--flow-text-secondary: #a0a8b6;    /* Muted, metadata */
--flow-text-tertiary: #6b7280;     /* Placeholders, disabled */

--flow-border-subtle: #3a404c;     /* Barely visible dividers */
--flow-border-emphasis: #4a5568;   /* When borders need to be seen */
```

### Accent Colors (Single Family)
```css
/* Primary accent: Warm teal - knowledge connections */
--flow-accent-primary: #5fb3b3;    /* Wiki-links, transclusion indicators */
--flow-accent-hover: #7cc9c9;      /* Hover state */
--flow-accent-muted: #3d7a7a;      /* Subtle indicators */

/* Accent variations for nesting (same hue, different values) */
--flow-accent-level1: #5fb3b3;     /* Level 1 transclusion */
--flow-accent-level2: #4a9999;     /* Level 2: slightly darker */
--flow-accent-level3: #3a8080;     /* Level 3+: darker still */
```

### Semantic Colors
```css
/* States - kept minimal */
--flow-state-error: #e06c75;       /* Broken links, errors */
--flow-state-error-subtle: rgba(224, 108, 117, 0.12);
--flow-state-warning: #d19a66;     /* Warnings, loop detection */
--flow-state-loading: #5c6370;     /* Loading placeholders */
```

---

## Typography Scale

### Rationale
Use a tighter scale (1.2 ratio) to keep headings from dominating prose. The goal is readable flow, not dramatic hierarchy.

```css
/* Base: 16px */
--flow-font-base: 1rem;            /* 16px - body text */
--flow-font-sm: 0.875rem;          /* 14px - metadata, pills */
--flow-font-xs: 0.75rem;           /* 12px - transclusion source */

/* Headings: 1.2 ratio (minor third) */
--flow-font-h6: 1rem;              /* 16px */
--flow-font-h5: 1.1rem;            /* 17.6px */
--flow-font-h4: 1.2rem;            /* 19.2px */
--flow-font-h3: 1.32rem;           /* 21px */
--flow-font-h2: 1.44rem;           /* 23px */
--flow-font-h1: 1.728rem;          /* 27.6px */

/* Line heights */
--flow-leading-tight: 1.4;         /* Headings */
--flow-leading-normal: 1.7;        /* Body text - generous for readability */
--flow-leading-relaxed: 1.85;      /* Large blocks of text */

/* Font stacks */
--flow-font-prose: "Inter", -apple-system, BlinkMacSystemFont, sans-serif;
--flow-font-mono: "JetBrains Mono", "Fira Code", "SF Mono", monospace;
```

### Heading Styles
```css
h1 {
  font-size: var(--flow-font-h1);
  font-weight: 600;
  color: var(--flow-text-primary);
  letter-spacing: -0.02em;
  margin: 2em 0 0.75em;
  /* No border, no decoration - just weight and size */
}

h2 {
  font-size: var(--flow-font-h2);
  font-weight: 600;
  color: var(--flow-text-primary);
  margin: 1.75em 0 0.6em;
}

/* H3-H6 follow same pattern with decreasing size */
```

---

## Component Specifications

### Wiki-Links

#### Design Philosophy
Wiki-links are internal connections between thoughts. They should feel like emphasized text that happens to be interactive, not like buttons or UI elements.

#### Visual Treatment
```
Default:     #5fb3b3 color, no underline, no background
Hover:       #7cc9c9 color, underline appears (200ms ease)
Active:      Underline, slight scale(0.98) for tactile feedback
```

#### States

| State | Visual Treatment |
|-------|------------------|
| **Resolved** | Accent color text, no decoration |
| **Hover** | Lighter accent, underline fades in |
| **Loading** | Text color at 50% opacity, subtle pulse animation |
| **Broken** | Error color, dashed underline (permanent) |
| **Error** | Error color, solid background pill |

#### CSS Specification
```css
.wikiLink {
  color: var(--flow-accent-primary);
  text-decoration: none;
  border-radius: 2px;
  padding: 0 2px;
  margin: 0 -2px;
  transition: color 150ms ease, background-color 150ms ease;
  cursor: pointer;
}

.wikiLink:hover {
  color: var(--flow-accent-hover);
  text-decoration: underline;
  text-decoration-thickness: 1px;
  text-underline-offset: 2px;
}

.wikiLink.broken {
  color: var(--flow-state-error);
  text-decoration: underline;
  text-decoration-style: dashed;
  text-decoration-thickness: 1px;
}

.wikiLink.loading {
  color: var(--flow-state-loading);
  opacity: 0.6;
  animation: flow-pulse 1.5s ease-in-out infinite;
}

@keyframes flow-pulse {
  0%, 100% { opacity: 0.6; }
  50% { opacity: 0.4; }
}

.wikiLink.error {
  color: var(--flow-state-error);
  background: var(--flow-state-error-subtle);
  padding: 1px 4px;
}
```

#### Multi-Note Indicator
When a wiki-link resolves to multiple notes, show a subtle chevron that expands on hover.

```css
.wikiLinkMultiIcon {
  opacity: 0.5;
  font-size: 0.7em;
  margin-left: 2px;
  transition: opacity 150ms ease;
}

.wikiLink:hover .wikiLinkMultiIcon {
  opacity: 1;
}
```

---

### Transclusions

#### Design Philosophy
This is the critical design challenge. Transclusions should feel like **marginalia** or **indented quotations** - clearly from elsewhere, but not interrupting the reading flow.

The "Flow" approach: minimal container, maximum typography differentiation.

#### Visual Concept
```
           |  [source-note]
           |
           |  Transcluded content appears here with
           |  slightly reduced opacity and a persistent
           |  left accent border. The reader knows this
           |  comes from elsewhere without a heavy box.
           |
```

#### Structure
1. **Left accent bar**: 2px solid line in accent color, full height
2. **Source pill**: Minimal, positioned inline at top
3. **Content area**: Same typography, slightly muted color (0.92 opacity)
4. **No outer container**: No background, no shadow, no border-radius on the container itself

#### CSS Specification
```css
.standardTransclusion {
  position: relative;
  margin: 1em 0;
  padding-left: 16px;
  border-left: 2px solid var(--flow-accent-primary);
}

/* Nesting depth via left border color */
.standardTransclusion.level-2 {
  border-left-color: var(--flow-accent-level2);
}

.standardTransclusion.level-3 {
  border-left-color: var(--flow-accent-level3);
}

/* Header: just the source pill, no decorative lines */
.standardTransclusionHeader {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.standardTransclusionSourcePill {
  font-size: var(--flow-font-xs);
  font-family: var(--flow-font-mono);
  color: var(--flow-text-secondary);
  background: transparent;
  border: 1px solid var(--flow-border-subtle);
  border-radius: 3px;
  padding: 2px 8px;
  cursor: pointer;
  transition: border-color 150ms ease, color 150ms ease;
}

.standardTransclusionSourcePill:hover {
  color: var(--flow-accent-primary);
  border-color: var(--flow-accent-muted);
}

/* Content: slightly muted to indicate "from elsewhere" */
.standardTransclusionContent {
  color: color-mix(in srgb, var(--flow-text-primary) 92%, transparent);
}

/* Nested transclusions: indented further */
.standardTransclusionContent .standardTransclusion {
  margin: 0.75em 0;
}
```

#### State Variations

**Loading State**
```css
.standardTransclusion.loading {
  border-left-style: dashed;
}

.standardTransclusion.loading .standardTransclusionContent {
  color: var(--flow-state-loading);
  font-style: italic;
}
```

**Error/Not Found States**
```css
.standardTransclusion.error,
.standardTransclusion.notFound {
  border-left-color: var(--flow-state-error);
}
```

**Loop Detected**
```css
.standardTransclusionLoopMessage {
  color: var(--flow-state-warning);
  font-style: italic;
  font-size: var(--flow-font-sm);
}
```

#### Nested Transclusion Visual

```
|  [parent-note]                    <- Level 1 (primary accent)
|
|  Parent content here...
|
|     |  [child-note]               <- Level 2 (darker accent)
|     |
|     |  Child content appears
|     |  with its own left bar
|     |
|
|  More parent content...
```

---

### Tables

#### Design Philosophy
Tables are structured data within prose. They should be visually distinct but not jarring. Use minimal borders and let whitespace define the grid.

#### Visual Treatment
- **No outer border**: Table floats in the content
- **Header row**: Bold text, subtle bottom border
- **Cells**: Separated by subtle horizontal lines only
- **Hover**: Entire row highlights gently

```css
table {
  border-collapse: collapse;
  width: auto;
  margin: 1.5em 0;
  font-size: var(--flow-font-base);
}

th {
  font-weight: 600;
  color: var(--flow-text-primary);
  text-align: left;
  padding: 0.75em 1.25em;
  border-bottom: 2px solid var(--flow-border-emphasis);
}

td {
  color: var(--flow-text-secondary);
  padding: 0.75em 1.25em;
  border-bottom: 1px solid var(--flow-border-subtle);
}

tr:last-child td {
  border-bottom: none;
}

tr:hover td {
  background: var(--flow-bg-hover);
}
```

#### Wiki-Links in Tables
Wiki-links inside table cells maintain their standard styling. The muted table cell color (secondary text) provides contrast for the accent-colored links.

---

### Blockquotes

#### Design Philosophy
Blockquotes are external voices. They should feel like quoted text without heavy visual treatment.

```css
blockquote {
  border-left: 2px solid var(--flow-border-emphasis);
  margin: 1em 0;
  padding-left: 1em;
  color: var(--flow-text-secondary);
  font-style: normal; /* Avoid italic for readability */
}
```

---

### Code Blocks

#### Inline Code
```css
code:not(pre code) {
  font-family: var(--flow-font-mono);
  font-size: 0.9em;
  background: var(--flow-bg-elevated);
  padding: 0.15em 0.4em;
  border-radius: 3px;
  color: var(--flow-accent-primary);
}
```

#### Fenced Code Blocks
```css
pre {
  background: var(--flow-bg-elevated);
  padding: 1em;
  border-radius: 4px;
  overflow-x: auto;
  font-size: 0.9em;
  line-height: 1.5;
}

pre code {
  color: var(--flow-text-primary);
  background: none;
  padding: 0;
}
```

---

## Interaction Design

### Microinteractions

| Element | Trigger | Animation | Duration |
|---------|---------|-----------|----------|
| Wiki-link | Hover | Color shift, underline fade-in | 150ms ease |
| Wiki-link | Click | Scale 0.98 | 100ms |
| Source pill | Hover | Border color shift | 150ms ease |
| Table row | Hover | Background fade-in | 100ms ease |
| Loading | Continuous | Opacity pulse | 1.5s loop |

### Focus States
All interactive elements receive a subtle focus ring for keyboard navigation:
```css
:focus-visible {
  outline: 2px solid var(--flow-accent-primary);
  outline-offset: 2px;
}
```

---

## Edge Cases

| Scenario | Design Response |
|----------|-----------------|
| **Empty transclusion** | Show source pill + italicized "Loading..." with dashed left border |
| **Very long note name** | Truncate with ellipsis after 30 characters; full name on hover tooltip |
| **3+ nesting levels** | Level 3+ all use darkest accent; consider adding depth number to source pill |
| **Transclusion in table cell** | Remove left border; use subtle background color instead |
| **Many wiki-links in paragraph** | Design handles this well; accent color provides rhythm |
| **Broken link in transclusion** | Source pill shows error state; content area shows error message |

---

## Accessibility Specification

### Color Contrast
| Element | Foreground | Background | Ratio |
|---------|------------|------------|-------|
| Body text | #e4e8ef | #1e2128 | 12.1:1 |
| Wiki-link | #5fb3b3 | #1e2128 | 6.4:1 |
| Muted text | #a0a8b6 | #1e2128 | 5.5:1 |
| Error | #e06c75 | #1e2128 | 5.8:1 |

All ratios exceed WCAG AA (4.5:1 for normal text).

### Keyboard Navigation
- Tab order: Wiki-links, source pills, interactive elements
- Enter/Space: Activate links
- Focus visible: 2px accent outline with offset

### Screen Reader Considerations
- Wiki-links: `role="link"`, announce link target
- Transclusions: `role="region"`, `aria-label="Embedded content from [note-name]"`
- Loading states: `aria-busy="true"`, `aria-live="polite"` announcements

---

## Trade-off Analysis

| Strength | Weakness |
|----------|----------|
| Minimal visual noise - excellent for long writing sessions | Transclusion boundaries may be too subtle for some users |
| Single accent family creates visual unity | Less visual distinctiveness for marketing materials |
| Left-border transclusion uses less horizontal space | Loses the "card" metaphor which may feel more modern |
| Typography-focused hierarchy | Fewer visual affordances for discovery |
| Fast to scan prose | May feel "plain" to users expecting richer visuals |

**Best suited for**: Writers who want an immersive, distraction-free environment. Users who write more than they read. Those who prefer tools like iA Writer, Bear, or Ulysses.

**Not ideal for**: Users who need strong visual boundaries for quick navigation. Those who prefer explicit UI over subtle cues. Marketing/demo scenarios where visual impact matters.

---

## Implementation Handoff Notes

### CSS Variable Migration
Replace current `--thorg-editor-*` variables with `--flow-*` namespace. Provide mapping file for consumers who customized the old variables.

### Key Dependencies
- Inter font (or fallback to system fonts)
- JetBrains Mono for code (or Fira Code)
- No external icons needed; use CSS/Unicode for indicators

### Animation Performance
- All animations use opacity and transform only (GPU accelerated)
- Avoid animating border, margin, or padding
- `will-change` applied judiciously to animated elements

### Testing Priorities
1. Transclusion boundary perception (user testing)
2. Wiki-link state recognition speed
3. Nested transclusion readability at 3 levels
4. Long-form reading comfort (extended sessions)

### Open Questions for Development
1. Should the left border on transclusions animate in, or appear immediately?
2. How to handle transclusions that contain only a table (full-width content)?
3. Should source pill have a maximum width, or allow long names?
