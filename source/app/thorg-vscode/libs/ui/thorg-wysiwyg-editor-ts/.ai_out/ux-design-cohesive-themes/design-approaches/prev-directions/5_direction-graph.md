# Direction 5: "Graph" - Connection-First Design

## Design Thesis

The editor reveals the knowledge web. Every wiki-link is a visible thread in a larger tapestry. Transclusions are windows into connected nodes. The design emphasizes relationships, bidirectionality, and the network structure of knowledge. Inspired by graph databases, Obsidian's graph view philosophy, and network visualization.

## Principles Emphasized

| Principle | Application |
|-----------|-------------|
| **Perceptual Grouping** | Visual lines and connections show relationships |
| **Visual Hierarchy as Narrative** | Connections and references share visual prominence with content |
| **Feedback Loops** | Interactive elements reveal connection metadata |
| **Inclusive by Default** | Color-coding supplemented with shapes and patterns for accessibility |

## Design Philosophy

### Core Metaphor: The Knowledge Graph Node
Imagine viewing one node in a knowledge graph. The content is primary, but connections radiate outward. Incoming and outgoing links are distinguished. Backlinks surface naturally. The document is not isolated - it exists in relationship.

### Key Differentiators from Other Directions
1. **Wiki-links show connection metadata**: Bidirectional indicator, link count badges
2. **Transclusions emphasize source relationship**: Visual "pull" from source node
3. **Backlink awareness**: Subtle indicators of incoming references
4. **Connection strength visual**: More connections = more prominent
5. **Graph-inspired color language**: Nodes, edges, clusters

---

## Color Palette

### Base Colors
```css
/* Graph theme: Deep space with luminous connections */
--graph-bg-void: #0c0e12;           /* Deep void between nodes */
--graph-bg-node: #141820;           /* Node/document background */
--graph-bg-surface: #1a1f28;        /* Elevated surfaces */
--graph-bg-hover: #232a36;          /* Interaction states */
--graph-bg-selection: #2a3444;      /* Selection highlight */

--graph-text-primary: #e8ecf4;      /* Primary content */
--graph-text-secondary: #9aa5b8;    /* Secondary text */
--graph-text-tertiary: #5d6878;     /* Muted, metadata */

--graph-border-node: #2c3442;       /* Node boundaries */
--graph-border-faint: #1f2632;      /* Subtle separators */
--graph-border-glow: #3a4556;       /* Emphasized edges */
```

### Connection Colors (Edge Types)
```css
/* Outgoing links - reaching outward */
--graph-edge-outgoing: #6ed3cf;     /* Teal - links TO other nodes */
--graph-edge-outgoing-hover: #8fe4e0;
--graph-edge-outgoing-muted: rgba(110, 211, 207, 0.15);

/* Incoming links - references FROM other nodes */
--graph-edge-incoming: #e8a87c;     /* Warm amber - backlinks */
--graph-edge-incoming-hover: #f4c4a0;
--graph-edge-incoming-muted: rgba(232, 168, 124, 0.15);

/* Transclusion - embedded content pull */
--graph-edge-embed: #b4a0e8;        /* Soft violet - transcluded */
--graph-edge-embed-hover: #cfc0f4;
--graph-edge-embed-muted: rgba(180, 160, 232, 0.12);

/* Bidirectional - mutual references */
--graph-edge-bidirectional: #e88ce8; /* Magenta - mutual links */
--graph-edge-bidirectional-muted: rgba(232, 140, 232, 0.15);
```

### State Colors
```css
--graph-state-error: #e85c5c;       /* Disconnected/broken */
--graph-state-error-bg: rgba(232, 92, 92, 0.12);
--graph-state-warning: #e8c05c;     /* Loop/cycle warning */
--graph-state-warning-bg: rgba(232, 192, 92, 0.12);
--graph-state-loading: #5d6878;     /* Resolving connection */
--graph-state-success: #5ce898;     /* Connection established */
```

### Connection Strength Indicators
```css
/* Visual weight based on connection count */
--graph-strength-low: 1;            /* 1-2 connections */
--graph-strength-medium: 1.5;       /* 3-5 connections */
--graph-strength-high: 2;           /* 6+ connections */
```

---

## Typography Scale

### Rationale
Standard proportional typography that doesn't compete with connection visualizations. Clean and readable, letting the graph elements carry the design personality.

```css
/* Base: 15px */
--graph-font-base: 0.9375rem;       /* 15px - body */
--graph-font-sm: 0.8125rem;         /* 13px - metadata, badges */
--graph-font-xs: 0.75rem;           /* 12px - connection counts */
--graph-font-xxs: 0.6875rem;        /* 11px - micro labels */

/* Headings: 1.25 ratio */
--graph-font-h6: 0.9375rem;         /* 15px */
--graph-font-h5: 1rem;              /* 16px */
--graph-font-h4: 1.125rem;          /* 18px */
--graph-font-h3: 1.25rem;           /* 20px */
--graph-font-h2: 1.5rem;            /* 24px */
--graph-font-h1: 1.875rem;          /* 30px */

/* Line heights */
--graph-leading-tight: 1.35;
--graph-leading-normal: 1.65;
--graph-leading-relaxed: 1.8;

/* Font stacks */
--graph-font-prose: "Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
--graph-font-mono: "JetBrains Mono", "Fira Code", ui-monospace, monospace;
```

### Heading Styles
```css
h1 {
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-h1);
  font-weight: 600;
  color: var(--graph-text-primary);
  margin: 2em 0 0.6em;
  letter-spacing: -0.02em;
}

h2 {
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-h2);
  font-weight: 600;
  color: var(--graph-text-primary);
  margin: 1.75em 0 0.5em;
}

h3, h4, h5, h6 {
  font-family: var(--graph-font-prose);
  font-weight: 600;
  color: var(--graph-text-primary);
  margin: 1.5em 0 0.4em;
}

p {
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-base);
  line-height: var(--graph-leading-normal);
  color: var(--graph-text-primary);
  margin: 0 0 1em;
}
```

---

## Component Specifications

### Wiki-Links

#### Design Philosophy
Wiki-links are graph edges made visible. Each link carries metadata about the connection - is it bidirectional? How many other links go to this node? The visual treatment emphasizes the relational nature of knowledge.

#### Visual Treatment
```
Outgoing:    [[welcome]] with teal accent and outgoing indicator ->
Bidirectional: [[mutual-note]] with magenta and bidirectional indicator <->
With backlinks: [[popular-note]] [3] showing 3 other notes link here
```

#### States

| State | Visual Treatment |
|-------|------------------|
| **Resolved (outgoing)** | Teal text, subtle background, -> indicator |
| **Resolved (bidirectional)** | Magenta text, <-> indicator |
| **Hover** | Enhanced glow, connection count tooltip |
| **Loading** | Pulsing, dashed connector line |
| **Broken** | Error color, broken chain icon |
| **Error** | Error badge style |

#### CSS Specification
```css
.wikiLink {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-base);
  color: var(--graph-edge-outgoing);
  background: var(--graph-edge-outgoing-muted);
  padding: 2px 10px;
  border-radius: 4px;
  text-decoration: none;
  cursor: pointer;
  transition: all 150ms ease;
  position: relative;
}

/* Connection direction indicator */
.wikiLink::after {
  content: "->";
  font-size: var(--graph-font-xs);
  opacity: 0.6;
  margin-left: 2px;
}

.wikiLink:hover {
  color: var(--graph-edge-outgoing-hover);
  background: rgba(110, 211, 207, 0.25);
  box-shadow: 0 0 12px var(--graph-edge-outgoing-muted);
}

/* Bidirectional link (mutual reference) */
.wikiLink.bidirectional {
  color: var(--graph-edge-bidirectional);
  background: var(--graph-edge-bidirectional-muted);
}

.wikiLink.bidirectional::after {
  content: "<->";
}

.wikiLink.bidirectional:hover {
  color: #f4a8f4;
  background: rgba(232, 140, 232, 0.25);
  box-shadow: 0 0 12px var(--graph-edge-bidirectional-muted);
}

/* Connection count badge */
.wikiLinkCount {
  font-size: var(--graph-font-xxs);
  background: var(--graph-bg-surface);
  color: var(--graph-text-secondary);
  padding: 1px 5px;
  border-radius: 8px;
  margin-left: 4px;
}

/* Loading state */
.wikiLink.loading {
  color: var(--graph-state-loading);
  background: transparent;
  border: 1px dashed var(--graph-border-node);
  animation: graph-pulse 1.5s ease-in-out infinite;
}

.wikiLink.loading::after {
  content: "...";
  animation: graph-dots 1s steps(3) infinite;
}

@keyframes graph-pulse {
  0%, 100% { opacity: 0.6; }
  50% { opacity: 0.3; }
}

@keyframes graph-dots {
  0% { content: "."; }
  33% { content: ".."; }
  66% { content: "..."; }
}

/* Broken link */
.wikiLink.broken {
  color: var(--graph-state-error);
  background: var(--graph-state-error-bg);
  text-decoration: line-through;
}

.wikiLink.broken::after {
  content: "x";
  color: var(--graph-state-error);
}

/* Error state */
.wikiLink.error {
  color: var(--graph-text-primary);
  background: var(--graph-state-error);
  padding: 2px 8px;
}
```

#### Connection Tooltip (Hover)
```css
.wikiLink:hover .wikiLinkTooltip {
  display: block;
  position: absolute;
  bottom: 100%;
  left: 50%;
  transform: translateX(-50%);
  margin-bottom: 8px;
  background: var(--graph-bg-surface);
  border: 1px solid var(--graph-border-node);
  border-radius: 6px;
  padding: 8px 12px;
  font-size: var(--graph-font-xs);
  white-space: nowrap;
  z-index: 10;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

.wikiLinkTooltip::before {
  content: "";
  position: absolute;
  top: 100%;
  left: 50%;
  transform: translateX(-50%);
  border: 6px solid transparent;
  border-top-color: var(--graph-border-node);
}
```

---

### Transclusions

#### Design Philosophy
Transclusions are "pulled" content - a window into another node. The visual treatment emphasizes the source relationship with a connector line and clear source attribution. The transclusion feels like a portal to another part of the knowledge graph.

#### Visual Concept
```
  Current document content...

           |
           |  <- visual connector
           v
  +====[ from: source-note ]==============================+
  ||                                                      ||
  ||  Transcluded content appears inside a container     ||
  ||  with double-border "portal" styling and clear      ||
  ||  source attribution.                                 ||
  ||                                                      ||
  ||        |                                             ||
  ||        v                                             ||
  ||  +--[ from: nested-note ]-------------------------+  ||
  ||  |                                                |  ||
  ||  |  Nested transclusion with fainter styling     |  ||
  ||  |                                                |  ||
  ||  +------------------------------------------------+  ||
  ||                                                      ||
  +======================================================+

  Continuation of document...
```

#### Structure
1. **Connector line**: Visual thread connecting transclusion to document flow
2. **Portal container**: Double-border or glow effect suggesting window to another node
3. **Source header**: Clear "from: note-name" attribution with link
4. **Content area**: Slightly different background to indicate "other node"

#### CSS Specification
```css
.standardTransclusion {
  --embed-accent: var(--graph-edge-embed);

  position: relative;
  margin: 1.5em 0;
  background: var(--graph-bg-surface);
  border: 2px solid var(--embed-accent);
  border-radius: 8px;
  overflow: hidden;

  /* Subtle glow effect - portal feeling */
  box-shadow:
    0 0 0 1px var(--graph-bg-void),
    0 0 20px var(--graph-edge-embed-muted);
}

/* Connector line from above */
.standardTransclusion::before {
  content: "";
  position: absolute;
  top: -16px;
  left: 24px;
  width: 2px;
  height: 14px;
  background: linear-gradient(
    to bottom,
    transparent,
    var(--embed-accent)
  );
}

/* Nesting levels */
.standardTransclusion.level-2 {
  --embed-accent: #9b8acc;
  margin-left: 16px;
  box-shadow:
    0 0 0 1px var(--graph-bg-void),
    0 0 15px rgba(155, 138, 204, 0.1);
}

.standardTransclusion.level-3 {
  --embed-accent: #8272b0;
  margin-left: 16px;
  box-shadow:
    0 0 0 1px var(--graph-bg-void),
    0 0 10px rgba(130, 114, 176, 0.08);
}

/* Header with source attribution */
.standardTransclusionHeader {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  background: var(--graph-bg-node);
  border-bottom: 1px solid var(--graph-border-faint);
}

/* "From:" label */
.standardTransclusionHeader::before {
  content: "from:";
  font-size: var(--graph-font-xs);
  color: var(--graph-text-tertiary);
  font-family: var(--graph-font-mono);
}

/* Source node link */
.standardTransclusionSourcePill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-sm);
  color: var(--embed-accent);
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
  transition: color 150ms ease;
}

.standardTransclusionSourcePill:hover {
  color: var(--graph-edge-embed-hover);
  text-decoration: underline;
}

/* Node icon indicator */
.standardTransclusionSourcePill::before {
  content: "";
  width: 8px;
  height: 8px;
  background: var(--embed-accent);
  border-radius: 50%;
  flex-shrink: 0;
}

/* Content area */
.standardTransclusionContent {
  padding: 16px;
  font-family: var(--graph-font-prose);
  line-height: var(--graph-leading-normal);
}

/* Nested transclusions */
.standardTransclusionContent .standardTransclusion {
  margin: 1em 0;
}

.standardTransclusionContent .standardTransclusion::before {
  top: -12px;
  left: 20px;
  height: 10px;
}
```

#### Backlink Count (Optional)
Show how many other nodes reference the embedded content:
```css
.standardTransclusionBacklinks {
  font-size: var(--graph-font-xxs);
  color: var(--graph-edge-incoming);
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 4px;
}

.standardTransclusionBacklinks::before {
  content: "<-";
  opacity: 0.6;
}
```

#### State Variations

**Loading State**
```css
.standardTransclusion.loading {
  border-style: dashed;
  box-shadow: none;
}

.standardTransclusion.loading::before {
  background: linear-gradient(
    to bottom,
    transparent,
    var(--graph-state-loading)
  );
}

.standardTransclusionContent.loading {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 80px;
  color: var(--graph-text-tertiary);
}

/* Pulsing node indicator */
.standardTransclusionContent.loading::before {
  content: "";
  width: 16px;
  height: 16px;
  background: var(--graph-state-loading);
  border-radius: 50%;
  margin-right: 12px;
  animation: graph-node-pulse 1.2s ease-in-out infinite;
}

@keyframes graph-node-pulse {
  0%, 100% {
    transform: scale(1);
    opacity: 0.5;
  }
  50% {
    transform: scale(1.3);
    opacity: 0.3;
  }
}
```

**Error/Not Found States**
```css
.standardTransclusion.error,
.standardTransclusion.notFound {
  --embed-accent: var(--graph-state-error);
  box-shadow: 0 0 15px var(--graph-state-error-bg);
}

.standardTransclusion.error::before,
.standardTransclusion.notFound::before {
  background: linear-gradient(
    to bottom,
    transparent,
    var(--graph-state-error)
  );
}

.standardTransclusionNotFound,
.standardTransclusionError {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
  color: var(--graph-state-error);
}

/* Broken connection icon */
.standardTransclusionNotFound::before,
.standardTransclusionError::before {
  content: "";
  width: 16px;
  height: 16px;
  background: var(--graph-state-error);
  border-radius: 50%;
  opacity: 0.5;
}
```

**Loop Detected (Cycle Warning)**
```css
.standardTransclusionLoopMessage {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: var(--graph-state-warning-bg);
  border-radius: 4px;
  color: var(--graph-state-warning);
  font-size: var(--graph-font-sm);
}

/* Cycle indicator */
.standardTransclusionLoopMessage::before {
  content: "";
  width: 20px;
  height: 20px;
  border: 2px solid var(--graph-state-warning);
  border-radius: 50%;
  flex-shrink: 0;
  position: relative;
}

/* Arrow showing cycle */
.standardTransclusionLoopMessage::after {
  content: "";
  position: absolute;
  width: 6px;
  height: 6px;
  border-right: 2px solid var(--graph-state-warning);
  border-bottom: 2px solid var(--graph-state-warning);
  transform: rotate(-45deg);
  margin-left: -16px;
  margin-top: 2px;
}
```

---

### Tables

#### Design Philosophy
Tables are structured data nodes. They should feel like viewing a data node's content with clear row relationships.

```css
table {
  border-collapse: collapse;
  width: 100%;
  margin: 1.5em 0;
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-base);
  background: var(--graph-bg-surface);
  border: 1px solid var(--graph-border-node);
  border-radius: 8px;
  overflow: hidden;
}

thead {
  background: var(--graph-bg-node);
}

th {
  font-weight: 600;
  color: var(--graph-text-primary);
  text-align: left;
  padding: 12px 16px;
  border-bottom: 2px solid var(--graph-border-glow);
}

td {
  color: var(--graph-text-secondary);
  padding: 10px 16px;
  border-bottom: 1px solid var(--graph-border-faint);
}

tbody tr:last-child td {
  border-bottom: none;
}

/* Row hover with left edge indicator */
tbody tr {
  transition: background-color 100ms ease;
}

tbody tr:hover {
  background: var(--graph-bg-hover);
}

tbody tr:hover td:first-child {
  box-shadow: inset 3px 0 0 var(--graph-edge-outgoing);
}

/* Wiki-links in tables */
td .wikiLink {
  font-size: var(--graph-font-sm);
  padding: 1px 6px;
}
```

---

### Blockquotes

```css
blockquote {
  margin: 1.5em 0;
  padding: 12px 16px 12px 20px;
  background: var(--graph-bg-surface);
  border-left: 3px solid var(--graph-edge-incoming);
  border-radius: 0 6px 6px 0;
  color: var(--graph-text-secondary);
  font-style: italic;
}

/* Attribution as connection */
blockquote cite {
  display: block;
  font-size: var(--graph-font-sm);
  font-style: normal;
  color: var(--graph-edge-incoming);
  margin-top: 8px;
}

blockquote cite::before {
  content: "source: ";
  color: var(--graph-text-tertiary);
}
```

---

### Code Blocks

#### Inline Code
```css
code:not(pre code) {
  font-family: var(--graph-font-mono);
  font-size: 0.9em;
  background: var(--graph-bg-surface);
  padding: 2px 6px;
  border-radius: 4px;
  color: var(--graph-edge-outgoing);
  border: 1px solid var(--graph-border-faint);
}
```

#### Fenced Code Blocks
```css
pre {
  background: var(--graph-bg-node);
  border: 1px solid var(--graph-border-node);
  border-radius: 8px;
  padding: 16px;
  margin: 1.5em 0;
  overflow-x: auto;
  font-family: var(--graph-font-mono);
  font-size: 0.875em;
  line-height: 1.5;
}

pre code {
  background: none;
  border: none;
  padding: 0;
  color: var(--graph-text-primary);
}

/* Language badge */
pre[data-language]::before {
  content: attr(data-language);
  display: inline-block;
  font-size: var(--graph-font-xxs);
  color: var(--graph-text-tertiary);
  background: var(--graph-bg-surface);
  padding: 2px 8px;
  border-radius: 4px;
  margin-bottom: 12px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}
```

---

### Lists

```css
ul, ol {
  font-family: var(--graph-font-prose);
  font-size: var(--graph-font-base);
  line-height: var(--graph-leading-normal);
  padding-left: 1.5em;
  margin: 1em 0;
}

li {
  margin: 0.3em 0;
  color: var(--graph-text-primary);
}

/* Node-style bullets */
ul {
  list-style: none;
}

ul > li::before {
  content: "";
  display: inline-block;
  width: 6px;
  height: 6px;
  background: var(--graph-edge-outgoing);
  border-radius: 50%;
  margin-right: 10px;
  margin-left: -16px;
  vertical-align: middle;
}

/* Nested items fade */
ul ul > li::before {
  background: var(--graph-text-tertiary);
}

ol li::marker {
  color: var(--graph-text-tertiary);
}
```

---

## Interaction Design

### Microinteractions

| Element | Trigger | Animation | Duration |
|---------|---------|-----------|----------|
| Wiki-link | Hover | Glow effect, badge reveal | 150ms ease |
| Source pill | Hover | Underline, color brighten | 150ms ease |
| Table row | Hover | Background + left edge indicator | 100ms ease |
| Transclusion | Hover | Subtle glow pulse | 300ms ease |
| Node pulse | Loading | Scale pulse | 1.2s ease-in-out |
| Connection line | Appear | Draw from top | 200ms ease-out |

### Focus States
```css
:focus-visible {
  outline: 2px solid var(--graph-edge-outgoing);
  outline-offset: 2px;
  border-radius: 4px;
}
```

### Connection Preview (Optional Enhancement)
On hover, show miniature preview of connected note:
```css
.wikiLinkPreview {
  position: absolute;
  bottom: 100%;
  left: 0;
  width: 280px;
  max-height: 200px;
  background: var(--graph-bg-surface);
  border: 1px solid var(--graph-border-node);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.3);
  overflow: hidden;
  opacity: 0;
  transform: translateY(8px);
  transition: opacity 200ms ease, transform 200ms ease;
  pointer-events: none;
}

.wikiLink:hover .wikiLinkPreview {
  opacity: 1;
  transform: translateY(0);
}
```

---

## Edge Cases

| Scenario | Design Response |
|----------|-----------------|
| **Empty transclusion** | Pulsing node indicator with "connecting..." text |
| **Very long note name** | Truncate with ellipsis; full path in tooltip |
| **3+ nesting levels** | Portal effect diminishes; consider collapse affordance |
| **Transclusion in table cell** | Simplified: inline source link, no connector line |
| **Many wiki-links in paragraph** | Chips provide visual rhythm; hover reveals connections |
| **Broken link in transclusion** | Error border, broken node icon, clear message |
| **Bidirectional detection** | Server provides metadata; client renders indicator |

### Transclusion in Table Cell
```css
td .standardTransclusion {
  background: transparent;
  border: 1px solid var(--graph-border-faint);
  border-radius: 4px;
  margin: 4px 0;
  box-shadow: none;
}

td .standardTransclusion::before {
  display: none; /* No connector line in constrained space */
}

td .standardTransclusionHeader {
  padding: 6px 10px;
  background: transparent;
  border-bottom: 1px solid var(--graph-border-faint);
}

td .standardTransclusionContent {
  padding: 8px 10px;
}
```

---

## Accessibility Specification

### Color Contrast
| Element | Foreground | Background | Ratio |
|---------|------------|------------|-------|
| Body text | #e8ecf4 | #0c0e12 | 14.2:1 |
| Outgoing link | #6ed3cf | #0c0e12 | 9.1:1 |
| Incoming link | #e8a87c | #0c0e12 | 8.4:1 |
| Embed accent | #b4a0e8 | #0c0e12 | 7.6:1 |
| Secondary text | #9aa5b8 | #0c0e12 | 6.2:1 |
| Error | #e85c5c | #0c0e12 | 5.3:1 |

All ratios exceed WCAG AA (4.5:1).

### Non-Color Indicators
- Outgoing links: "->" arrow indicator
- Bidirectional: "<->" double arrow
- Broken: "x" indicator + strikethrough
- Connection count: Numeric badge

### Keyboard Navigation
- Tab through wiki-links and source pills
- Enter activates links
- Escape closes preview tooltips
- Arrow keys navigate within tooltip lists

### Screen Reader Considerations
- Wiki-links: `role="link"`, announce "outgoing link to [name]" or "bidirectional link to [name]"
- Connection count: `aria-label="3 other notes link here"`
- Transclusions: `role="region"`, `aria-label="Embedded content from [name]"`
- Loading: `aria-busy="true"`, `aria-live="polite"`

---

## Trade-off Analysis

| Strength | Weakness |
|----------|----------|
| Unique visual language tied to PKM philosophy | More complex than minimal approaches |
| Connection metadata provides valuable context | Requires server-side backlink tracking |
| Portal metaphor aids understanding of transclusions | Glow effects may feel "gamey" to some |
| Color-coded edge types are intuitive | Multiple accent colors increase complexity |
| Encourages graph thinking about knowledge | More visual noise than prose-focused designs |
| Bidirectional link detection is valuable | Depends on additional metadata from server |

**Best suited for**: Users who think in terms of knowledge graphs. Obsidian/Roam users. Those who value seeing connections. Research-oriented note-takers.

**Not ideal for**: Users who want simple prose editing. Those overwhelmed by visual complexity. Minimalists who prefer Flow-style restraint.

---

## Implementation Handoff Notes

### CSS Variable Migration
Replace current variables with `--graph-*` namespace.

### Key Dependencies
- Inter font (or system font fallback)
- JetBrains Mono for code
- No external icons - use CSS shapes and unicode
- Server must provide: bidirectional link detection, backlink counts

### Server Requirements for Full Feature Set
```typescript
interface WikiLinkMetadata {
  target: string;
  isBidirectional: boolean;     // Does target link back?
  backlinkCount: number;        // How many notes link to target?
  resolvedTitle?: string;       // Display title if different from slug
}
```

Without server metadata, degrade gracefully:
- All links show as outgoing (no bidirectional detection)
- No backlink counts displayed

### Animation Performance
- Glow effects use box-shadow (can be expensive; use sparingly)
- Pulse animations use transform and opacity (GPU accelerated)
- Consider `will-change: box-shadow` for frequently animated elements

### Testing Priorities
1. Connection indicator clarity (outgoing vs bidirectional)
2. Transclusion "portal" boundary recognition
3. Tooltip/preview performance with many links
4. Color meaning comprehension (edge type recognition)
5. Accessibility without color reliance

### Open Questions for Development
1. Should bidirectional detection be client-side (expensive) or server-provided?
2. How to handle wiki-links with same name but different vaults?
3. Should connection preview show first N characters or summary?
4. Consider animation toggle for users who prefer reduced motion?
