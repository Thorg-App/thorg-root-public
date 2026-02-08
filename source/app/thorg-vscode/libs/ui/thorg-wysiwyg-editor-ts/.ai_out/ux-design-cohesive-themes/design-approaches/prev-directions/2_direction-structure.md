# Direction 2: "Structure" - Documentation-First Design

## Design Thesis

The editor is a knowledge workbench. Information has structure, and that structure should be visible and navigable. Inspired by Notion, GitBook, and Stripe's documentation: content is organized into clear containers, relationships are explicit, and navigation is always available.

## Principles Emphasized

| Principle | Application |
|-----------|-------------|
| **Clarity of Affordance** | Every interactive element is visibly interactive |
| **Visual Hierarchy as Narrative** | Containers and backgrounds create explicit sections |
| **Consistency as Trust** | Uniform treatment of similar elements builds predictability |
| **Accommodate Expertise Range** | Structure aids novices; power users can scan quickly |

## Design Philosophy

### Core Metaphor: The Technical Manual
Imagine a well-organized engineering specification. Sections are clearly delineated. Cross-references are prominent. Tables summarize data. The structure aids understanding; you can jump to any section and immediately orient yourself.

### Key Differentiators from Current Design
1. **Transclusions as explicit containers**: Clear background, visible header, distinct boundaries
2. **Wiki-links as interactive chips**: Visible background even in resting state
3. **Tables as first-class citizens**: Enhanced visual treatment with clear header distinction
4. **Color coding for semantics**: Different colors mean different things (not just aesthetics)

---

## Color Palette

### Base Colors
```css
/* Structure theme: Cool grays with high contrast */
--struct-bg-primary: #0f1114;      /* Deep, true dark */
--struct-bg-surface: #1a1d21;      /* Content areas */
--struct-bg-elevated: #22262c;     /* Cards, containers */
--struct-bg-interactive: #2d333b;  /* Hover, active states */

--struct-text-primary: #ecf0f5;    /* Main content */
--struct-text-secondary: #8b949e;  /* Labels, metadata */
--struct-text-tertiary: #5c6570;   /* Disabled, hints */

--struct-border-default: #30363d;  /* Standard borders */
--struct-border-emphasis: #444d56; /* Emphasized borders */
--struct-border-muted: #21262d;    /* Subtle dividers */
```

### Semantic Accent Colors
Each color has a specific meaning in the Structure system:

```css
/* Link accent: Blue - navigation/connections */
--struct-accent-link: #58a6ff;
--struct-accent-link-hover: #79b8ff;
--struct-accent-link-muted: #1f4068;

/* Embed accent: Purple - transcluded/embedded content */
--struct-accent-embed: #a371f7;
--struct-accent-embed-secondary: #8957e5;
--struct-accent-embed-tertiary: #6e40c9;
--struct-accent-embed-muted: #2d1f4a;

/* Data accent: Green - tables, structured data */
--struct-accent-data: #56d364;
--struct-accent-data-muted: #1f3d2a;

/* State colors */
--struct-state-error: #f85149;
--struct-state-error-bg: #4d1f1f;
--struct-state-warning: #d29922;
--struct-state-warning-bg: #3d2f15;
--struct-state-loading: #484f58;
```

### Color Semantics Reference
| Color Family | Meaning | Usage |
|-------------|---------|-------|
| Blue | Connection/Link | Wiki-links, external links |
| Purple | Embedded/Referenced | Transclusions, source references |
| Green | Structured Data | Tables, data displays |
| Red | Error/Broken | Missing notes, failed operations |
| Yellow | Warning/Caution | Loop detection, alerts |

---

## Typography Scale

### Rationale
Use a more dramatic scale (1.25 ratio) to create clear section hierarchy. Headings should anchor sections visibly.

```css
/* Base: 15px - slightly smaller for denser information */
--struct-font-base: 0.9375rem;     /* 15px - body text */
--struct-font-sm: 0.8125rem;       /* 13px - metadata */
--struct-font-xs: 0.6875rem;       /* 11px - badges, pills */

/* Headings: 1.25 ratio (major third) */
--struct-font-h6: 0.9375rem;       /* 15px */
--struct-font-h5: 1rem;            /* 16px */
--struct-font-h4: 1.125rem;        /* 18px */
--struct-font-h3: 1.25rem;         /* 20px */
--struct-font-h2: 1.5rem;          /* 24px */
--struct-font-h1: 1.875rem;        /* 30px */

/* Line heights */
--struct-leading-tight: 1.3;       /* Headings */
--struct-leading-normal: 1.6;      /* Body text */
--struct-leading-relaxed: 1.75;    /* Long-form paragraphs */

/* Font stacks */
--struct-font-prose: -apple-system, BlinkMacSystemFont, "Segoe UI", Helvetica, Arial, sans-serif;
--struct-font-mono: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
```

### Heading Styles
```css
h1 {
  font-size: var(--struct-font-h1);
  font-weight: 700;
  color: var(--struct-text-primary);
  letter-spacing: -0.02em;
  margin: 2em 0 0.5em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid var(--struct-border-default);
}

h2 {
  font-size: var(--struct-font-h2);
  font-weight: 600;
  color: var(--struct-text-primary);
  margin: 1.5em 0 0.5em;
  padding-bottom: 0.2em;
  border-bottom: 1px solid var(--struct-border-muted);
}

h3 {
  font-size: var(--struct-font-h3);
  font-weight: 600;
  color: var(--struct-text-primary);
  margin: 1.25em 0 0.4em;
}

/* H4-H6: no border, just size/weight differentiation */
```

---

## Component Specifications

### Wiki-Links

#### Design Philosophy
Wiki-links are navigation elements. They should look interactive at all times, making the document's connection structure immediately visible.

#### Visual Treatment
Links appear as subtle chips with visible background, clearly distinguishing them from regular text.

```
Resolved:    [[ welcome ]]  <- Blue text on faint blue background
Hover:       [[ welcome ]]  <- Brighter background, cursor pointer
```

#### States

| State | Text Color | Background | Border |
|-------|-----------|------------|--------|
| **Resolved** | --struct-accent-link | 8% accent | none |
| **Hover** | --struct-accent-link-hover | 15% accent | none |
| **Loading** | --struct-text-tertiary | 5% gray | 1px dashed |
| **Broken** | --struct-state-error | 8% error | none |
| **Error** | white | solid error bg | none |

#### CSS Specification
```css
.wikiLink {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--struct-accent-link);
  background: rgba(88, 166, 255, 0.08);
  padding: 2px 8px;
  border-radius: 4px;
  font-size: var(--struct-font-sm);
  cursor: pointer;
  text-decoration: none;
  transition: background-color 120ms ease, color 120ms ease;
}

.wikiLink:hover {
  color: var(--struct-accent-link-hover);
  background: rgba(88, 166, 255, 0.15);
}

.wikiLink.loading {
  color: var(--struct-text-tertiary);
  background: rgba(88, 166, 255, 0.05);
  border: 1px dashed var(--struct-border-default);
}

.wikiLink.broken {
  color: var(--struct-state-error);
  background: rgba(248, 81, 73, 0.08);
}

/* Create indicator for broken links */
.wikiLink.broken::after {
  content: "+";
  font-size: 0.8em;
  opacity: 0.7;
  margin-left: 2px;
}

.wikiLink.error {
  color: var(--struct-text-primary);
  background: var(--struct-state-error-bg);
}
```

#### Link Icon (Optional)
Add a subtle icon to reinforce link nature:
```css
.wikiLink::before {
  content: "";
  width: 12px;
  height: 12px;
  background: currentColor;
  mask: url('data:image/svg+xml,...'); /* Link icon SVG */
  opacity: 0.6;
}
```

---

### Transclusions

#### Design Philosophy
Transclusions are embedded documents. They should look like distinct containers that have been "pulled in" from elsewhere. The purple accent family signals "this content lives elsewhere."

#### Visual Concept
```
+----------------------------------------------------------------------+
|  [embed]  source-note-name                                           |
+----------------------------------------------------------------------+
|                                                                      |
|  Transcluded content appears inside a clearly bounded container.     |
|  The header with purple accent clearly marks this as embedded        |
|  content from another note.                                          |
|                                                                      |
|  +------------------------------------------------------------------+|
|  |  [embed]  nested-note                                            ||
|  +------------------------------------------------------------------+|
|  |  Nested transclusions have darker purple accent and              ||
|  |  increased left margin.                                          ||
|  +------------------------------------------------------------------+|
|                                                                      |
+----------------------------------------------------------------------+
```

#### Structure
1. **Container**: Rounded rectangle with subtle border and background
2. **Header bar**: Colored accent bar at top with embed icon and source name
3. **Content area**: Standard content with consistent padding
4. **Nesting**: Progressively darker purple for deeper levels

#### CSS Specification
```css
.standardTransclusion {
  --accent: var(--struct-accent-embed);

  display: block;
  background: var(--struct-bg-elevated);
  border: 1px solid var(--struct-border-default);
  border-radius: 6px;
  margin: 1em 0;
  overflow: hidden;
}

.standardTransclusion.level-2 {
  --accent: var(--struct-accent-embed-secondary);
  margin-left: 12px;
}

.standardTransclusion.level-3 {
  --accent: var(--struct-accent-embed-tertiary);
  margin-left: 12px;
}

/* Header bar with colored accent */
.standardTransclusionHeader {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: var(--struct-bg-interactive);
  border-bottom: 1px solid var(--struct-border-muted);
  border-left: 3px solid var(--accent);
}

/* Embed icon indicator */
.standardTransclusionHeader::before {
  content: "";
  width: 14px;
  height: 14px;
  background: var(--accent);
  mask: url('data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16"><path d="M4 4l8 4-8 4V4z"/></svg>');
  flex-shrink: 0;
}

/* Source name */
.standardTransclusionSourcePill {
  font-size: var(--struct-font-sm);
  font-family: var(--struct-font-mono);
  color: var(--struct-text-secondary);
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
  transition: color 120ms ease;
}

.standardTransclusionSourcePill:hover {
  color: var(--accent);
}

/* Content area */
.standardTransclusionContent {
  padding: 12px 16px;
}

/* Nested transclusions */
.standardTransclusionContent .standardTransclusion {
  margin: 0.75em 0;
}
```

#### Tab Bar (Multi-Note)
When a transclusion resolves to multiple vaults, show tabs:

```css
.standardTransclusionTabBar {
  display: flex;
  gap: 2px;
  padding: 0 12px;
  background: var(--struct-bg-surface);
  border-bottom: 1px solid var(--struct-border-muted);
}

.standardTransclusionTab {
  padding: 8px 12px;
  font-size: var(--struct-font-sm);
  color: var(--struct-text-secondary);
  background: transparent;
  border: none;
  border-bottom: 2px solid transparent;
  cursor: pointer;
  transition: color 120ms ease, border-color 120ms ease;
}

.standardTransclusionTab:hover {
  color: var(--struct-text-primary);
}

.standardTransclusionTab.active {
  color: var(--accent);
  border-bottom-color: var(--accent);
}
```

#### State Variations

**Loading State**
```css
.standardTransclusion.loading {
  border-style: dashed;
}

.standardTransclusion.loading .standardTransclusionContent {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60px;
  color: var(--struct-text-tertiary);
}

/* Skeleton loading animation */
.standardTransclusion.loading .standardTransclusionContent::before {
  content: "";
  width: 24px;
  height: 24px;
  border: 2px solid var(--struct-border-default);
  border-top-color: var(--accent);
  border-radius: 50%;
  animation: struct-spin 0.8s linear infinite;
}

@keyframes struct-spin {
  to { transform: rotate(360deg); }
}
```

**Error/Not Found States**
```css
.standardTransclusion.error,
.standardTransclusion.notFound {
  border-color: var(--struct-state-error);
}

.standardTransclusion.error .standardTransclusionHeader,
.standardTransclusion.notFound .standardTransclusionHeader {
  border-left-color: var(--struct-state-error);
  background: var(--struct-state-error-bg);
}

.standardTransclusionNotFound,
.standardTransclusionError {
  color: var(--struct-state-error);
  padding: 12px;
  text-align: center;
}
```

**Loop Detected**
```css
.standardTransclusionLoopMessage {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--struct-state-warning);
  padding: 12px;
  background: var(--struct-state-warning-bg);
  border-radius: 4px;
  font-size: var(--struct-font-sm);
}

.standardTransclusionLoopMessage::before {
  content: "!";
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--struct-state-warning);
  color: var(--struct-bg-primary);
  border-radius: 50%;
  font-weight: 700;
  font-size: 12px;
}
```

---

### Tables

#### Design Philosophy
Tables are first-class data displays. They should look like proper data tables, not afterthoughts. Green accent associates tables with "structured data."

#### Visual Treatment
```css
table {
  border-collapse: separate;
  border-spacing: 0;
  width: 100%;
  margin: 1.5em 0;
  font-size: var(--struct-font-base);
  border: 1px solid var(--struct-border-default);
  border-radius: 6px;
  overflow: hidden;
}

thead {
  background: var(--struct-bg-elevated);
}

th {
  font-weight: 600;
  color: var(--struct-text-primary);
  text-align: left;
  padding: 10px 16px;
  border-bottom: 2px solid var(--struct-accent-data);
  font-size: var(--struct-font-sm);
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

td {
  color: var(--struct-text-secondary);
  padding: 10px 16px;
  border-bottom: 1px solid var(--struct-border-muted);
  vertical-align: top;
}

tr:last-child td {
  border-bottom: none;
}

/* Row hover with left accent indicator */
tr:hover td {
  background: var(--struct-bg-interactive);
}

tr:hover td:first-child {
  box-shadow: inset 3px 0 0 var(--struct-accent-data);
}

/* Wiki-links in tables */
td .wikiLink {
  font-size: inherit;
}
```

#### Table with Mixed Content
```
+----------------------+------------------------+------------------+
| TOPIC                | OWNER                  | STATUS           |
+----------------------+------------------------+------------------+
| [[ auth-system ]]    | Alice                  | In Progress      |
+----------------------+------------------------+------------------+
| [[ api-design ]]     | Bob                    | Complete         |
+----------------------+------------------------+------------------+
```

---

### Blockquotes

```css
blockquote {
  margin: 1em 0;
  padding: 12px 16px;
  background: var(--struct-bg-elevated);
  border-left: 3px solid var(--struct-border-emphasis);
  border-radius: 0 4px 4px 0;
  color: var(--struct-text-secondary);
}
```

---

### Code Blocks

#### Inline Code
```css
code:not(pre code) {
  font-family: var(--struct-font-mono);
  font-size: 0.85em;
  background: var(--struct-bg-elevated);
  border: 1px solid var(--struct-border-muted);
  padding: 2px 6px;
  border-radius: 3px;
  color: var(--struct-accent-link);
}
```

#### Fenced Code Blocks
```css
pre {
  background: var(--struct-bg-surface);
  border: 1px solid var(--struct-border-default);
  border-radius: 6px;
  padding: 16px;
  overflow-x: auto;
  font-size: 0.875em;
  line-height: 1.5;
}

pre code {
  color: var(--struct-text-primary);
  background: none;
  border: none;
  padding: 0;
}

/* Optional: Language label */
pre[data-language]::before {
  content: attr(data-language);
  display: block;
  font-size: var(--struct-font-xs);
  color: var(--struct-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--struct-border-muted);
}
```

---

## Interaction Design

### Microinteractions

| Element | Trigger | Animation | Duration |
|---------|---------|-----------|----------|
| Wiki-link | Hover | Background intensity increase | 120ms ease |
| Source pill | Hover | Color to accent | 120ms ease |
| Table row | Hover | Background + left accent bar | 150ms ease |
| Transclusion tab | Hover | Color shift | 120ms ease |
| Loading spinner | Continuous | Rotation | 0.8s linear |
| Error/warning icons | Appear | Scale from 0.8 to 1 | 200ms ease-out |

### Focus States
Visible focus rings for accessibility:
```css
:focus-visible {
  outline: 2px solid var(--struct-accent-link);
  outline-offset: 2px;
  border-radius: 4px;
}
```

---

## Edge Cases

| Scenario | Design Response |
|----------|-----------------|
| **Empty transclusion** | Loading spinner centered in container, minimum height 60px |
| **Very long note name** | Ellipsis truncation, full name in tooltip |
| **3+ nesting levels** | Darkest purple continues; depth counter shown in header |
| **Transclusion in table cell** | Compact variant: no outer border, reduced padding, header inline |
| **Many wiki-links in paragraph** | Chips stack naturally; provides visual rhythm |
| **Broken link in transclusion** | Red border on header, clear error message in content area |
| **Very wide table** | Horizontal scroll with sticky first column |

### Transclusion in Table Cell (Compact Variant)
```css
td .standardTransclusion {
  background: transparent;
  border: none;
  border-radius: 0;
  margin: 0;
  padding: 0;
}

td .standardTransclusionHeader {
  padding: 4px 0;
  background: transparent;
  border: none;
  border-left: 2px solid var(--accent);
  padding-left: 8px;
  margin-bottom: 4px;
}

td .standardTransclusionContent {
  padding: 0 0 0 10px;
}
```

---

## Accessibility Specification

### Color Contrast
| Element | Foreground | Background | Ratio |
|---------|------------|------------|-------|
| Body text | #ecf0f5 | #0f1114 | 15.2:1 |
| Wiki-link | #58a6ff | #0f1114 | 6.8:1 |
| Secondary text | #8b949e | #0f1114 | 5.2:1 |
| Error text | #f85149 | #0f1114 | 5.1:1 |

All ratios exceed WCAG AA requirements.

### Keyboard Navigation
- Clear tab order through interactive elements
- Enter activates links and buttons
- Escape closes dropdowns/selectors
- Arrow keys navigate multi-note tab bars

### Screen Reader Considerations
- Wiki-links: `role="link"` with target announcement
- Transclusions: `role="region"`, `aria-labelledby` pointing to header
- Loading states: `aria-busy="true"`
- Tabs: `role="tablist"`, `role="tab"`, `role="tabpanel"` pattern

---

## Trade-off Analysis

| Strength | Weakness |
|----------|----------|
| Clear visual boundaries - excellent for quick scanning | More visual noise than minimal designs |
| Color semantics aid comprehension | Requires learning the color language |
| Container design is familiar (Notion, docs sites) | May feel "heavy" for casual writing |
| Excellent for documentation and reference | Less suited for freeform thought capture |
| Interactive elements are obviously interactive | Chips on wiki-links add visual weight |
| Strong information hierarchy | Busy appearance with many elements |

**Best suited for**: Users who create structured documentation. Those who frequently navigate between notes. Teams who value clear organization. Users coming from Notion, Confluence, or GitBook.

**Not ideal for**: Writers who want minimal distraction. Those who prefer their notes to feel like plain text. Users sensitive to visual complexity.

---

## Implementation Handoff Notes

### CSS Variable Migration
Replace current `--thorg-editor-*` variables with `--struct-*` namespace. Consider supporting both namespaces during transition.

### Key Dependencies
- System font stack (no external fonts required)
- SVG icons for embed indicator and loading spinner
- Consider shipping icon as data URLs to avoid external requests

### Icon Specifications
```svg
<!-- Embed/Transclusion Icon -->
<svg viewBox="0 0 16 16" fill="currentColor">
  <path d="M4 4l8 4-8 4V4z"/>
</svg>

<!-- Link Icon (optional for wiki-links) -->
<svg viewBox="0 0 16 16" fill="currentColor">
  <path d="M7.775 3.275a.75.75 0 001.06 1.06l1.25-1.25a2 2 0 112.83 2.83l-2.5 2.5a2 2 0 01-2.83 0 .75.75 0 00-1.06 1.06 3.5 3.5 0 004.95 0l2.5-2.5a3.5 3.5 0 00-4.95-4.95l-1.25 1.25z"/>
  <path d="M8.225 12.725a.75.75 0 01-1.06-1.06l-1.25 1.25a2 2 0 11-2.83-2.83l2.5-2.5a2 2 0 012.83 0 .75.75 0 001.06-1.06 3.5 3.5 0 00-4.95 0l-2.5 2.5a3.5 3.5 0 104.95 4.95l1.25-1.25z"/>
</svg>
```

### Animation Performance
- Spinner uses transform (GPU accelerated)
- Hover states use background-color and color (efficient)
- Avoid layout-triggering animations

### Testing Priorities
1. Color semantic comprehension (does purple = embedded register?)
2. Navigation efficiency with chip-style wiki-links
3. Transclusion boundary clarity at various nesting depths
4. Table readability with mixed content
5. Information density tolerance

### Open Questions for Development
1. Should wiki-link chips have the link icon, or is it visual noise?
2. Tab bar keyboard navigation: left/right arrows or tab key?
3. How to handle transclusion header when note name is very long (>50 chars)?
4. Should there be a "collapse transclusion" affordance?
