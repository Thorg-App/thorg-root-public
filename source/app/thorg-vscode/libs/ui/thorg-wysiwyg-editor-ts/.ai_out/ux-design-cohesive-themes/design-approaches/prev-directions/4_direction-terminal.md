# Direction 4: "Terminal" - Developer-First Design

## Design Thesis

The editor is a developer's workspace. Code and prose coexist. Monospace typography unifies all content. Visual patterns borrow from terminals, IDEs, and GitHub. Inspired by VSCode, GitHub's markdown rendering, and terminal-based editors: efficiency and information density for technical users.

## Principles Emphasized

| Principle | Application |
|-----------|-------------|
| **Accommodate Expertise Range** | Power-user features visible; shortcuts discoverable |
| **Consistency as Trust** | Patterns match VSCode and terminal conventions users already know |
| **Feedback Loops** | Clear state indicators; verbose status for operations |
| **Visual Hierarchy as Narrative** | Monospace creates uniform grid; color and weight create hierarchy |

## Design Philosophy

### Core Metaphor: The IDE Markdown Pane
Imagine the markdown preview in VSCode, but evolved. Line numbers available. Syntax-highlighted code native. Links look like code references. The boundary between documentation and code dissolves.

### Key Differentiators from Flow, Structure, and Craft
1. **Monospace primary typography**: All text in monospace creates uniform visual grid
2. **Line-number-style indicators**: Transclusion depth shown via gutter indicators
3. **Wiki-links as code references**: Bracket syntax visible, styled like file paths
4. **Explicit status badges**: State indicators use developer-familiar patterns
5. **High information density**: More content per viewport

---

## Color Palette

### Base Colors
```css
/* Terminal theme: Pure dark with high-contrast accents */
--term-bg-editor: #0d1117;        /* GitHub-dark inspired */
--term-bg-gutter: #0a0c10;        /* Line number area */
--term-bg-surface: #161b22;       /* Cards, containers */
--term-bg-selection: #1f3a5f;     /* Selection highlight */
--term-bg-highlight: #1c2128;     /* Hover, active states */

--term-text-primary: #e6edf3;     /* Main content */
--term-text-secondary: #8b949e;   /* Comments, secondary */
--term-text-tertiary: #484f58;    /* Line numbers, muted */
--term-text-link: #58a6ff;        /* Links */

--term-border-default: #30363d;   /* Standard borders */
--term-border-muted: #21262d;     /* Subtle separators */
--term-border-emphasis: #3d444d;  /* Emphasized borders */
```

### Syntax-Inspired Accent Colors
```css
/* Developer-familiar colors from syntax highlighting */
--term-accent-string: #a5d6ff;    /* Wiki-links (like strings) */
--term-accent-keyword: #ff7b72;   /* Errors, important (like keywords) */
--term-accent-function: #d2a8ff;  /* Transclusions (like functions) */
--term-accent-comment: #8b949e;   /* Metadata (like comments) */
--term-accent-variable: #79c0ff;  /* Interactive elements */
--term-accent-number: #ffa657;    /* Warnings, counts */
--term-accent-class: #7ee787;     /* Success states, tables */
```

### State Colors
```css
--term-state-error: #f85149;      /* Red - errors */
--term-state-error-bg: #301c1c;
--term-state-warning: #d29922;    /* Orange - warnings */
--term-state-warning-bg: #2a2315;
--term-state-success: #3fb950;    /* Green - success */
--term-state-info: #58a6ff;       /* Blue - info */
--term-state-loading: #6e7681;    /* Gray - loading */
```

### Status Badge Colors
```css
--term-badge-neutral: #30363d;
--term-badge-neutral-text: #8b949e;
--term-badge-blue: #1f4068;
--term-badge-blue-text: #58a6ff;
--term-badge-purple: #2e1f4a;
--term-badge-purple-text: #d2a8ff;
--term-badge-red: #3d1c1c;
--term-badge-red-text: #f85149;
--term-badge-orange: #3d2a1c;
--term-badge-orange-text: #d29922;
```

---

## Typography Scale

### Rationale
Monospace throughout creates a grid-like structure. Hierarchy through weight and size, not typeface changes. Scale is tighter for information density.

```css
/* Base: 14px - slightly smaller for density */
--term-font-base: 0.875rem;       /* 14px - body text */
--term-font-sm: 0.8125rem;        /* 13px - secondary */
--term-font-xs: 0.75rem;          /* 12px - badges, line numbers */
--term-font-xxs: 0.6875rem;       /* 11px - micro labels */

/* Headings: Modest scale (1.2) */
--term-font-h6: 0.875rem;         /* 14px */
--term-font-h5: 0.9375rem;        /* 15px */
--term-font-h4: 1rem;             /* 16px */
--term-font-h3: 1.125rem;         /* 18px */
--term-font-h2: 1.25rem;          /* 20px */
--term-font-h1: 1.5rem;           /* 24px */

/* Line heights - tighter for density */
--term-leading-tight: 1.25;       /* Headings */
--term-leading-normal: 1.5;       /* Body text */
--term-leading-code: 1.45;        /* Code blocks */

/* Font stacks */
--term-font-mono: "JetBrains Mono", "Fira Code", "SF Mono", "Cascadia Code", "Consolas", monospace;
--term-font-ui: -apple-system, BlinkMacSystemFont, "Segoe UI", Helvetica, Arial, sans-serif;
```

### Heading Styles
```css
h1 {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-h1);
  font-weight: 600;
  color: var(--term-text-primary);
  margin: 2em 0 0.5em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid var(--term-border-default);
}

h2 {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-h2);
  font-weight: 600;
  color: var(--term-text-primary);
  margin: 1.5em 0 0.5em;
  padding-bottom: 0.25em;
  border-bottom: 1px solid var(--term-border-muted);
}

h3 {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-h3);
  font-weight: 600;
  color: var(--term-text-primary);
  margin: 1.25em 0 0.4em;
}

h4, h5, h6 {
  font-family: var(--term-font-mono);
  font-weight: 600;
  color: var(--term-text-secondary);
  margin: 1em 0 0.4em;
}

/* Body text - monospace! */
p {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-base);
  line-height: var(--term-leading-normal);
  color: var(--term-text-primary);
  margin: 0 0 1em;
}
```

---

## Component Specifications

### Wiki-Links

#### Design Philosophy
Wiki-links are file references. They should look like paths or symbols in code - bracket syntax visible, styled distinctly but not decoratively. Like clicking through to a definition in an IDE.

#### Visual Treatment
```
Default:     [[welcome]] with brackets visible, string-colored
Hover:       Background highlight, cursor pointer
```

#### States

| State | Visual Treatment |
|-------|------------------|
| **Resolved** | String color (#a5d6ff), brackets visible |
| **Hover** | Background highlight, color brightens |
| **Loading** | Tertiary color, brackets dashed |
| **Broken** | Error color, strikethrough, [!] indicator |
| **Error** | Error badge style |

#### CSS Specification
```css
.wikiLink {
  font-family: var(--term-font-mono);
  font-size: inherit;
  color: var(--term-accent-string);
  background: transparent;
  padding: 0;
  border-radius: 3px;
  cursor: pointer;
  text-decoration: none;
  transition: background-color 100ms ease, color 100ms ease;
}

/* Show brackets as part of the link */
.wikiLink::before {
  content: "[[";
  color: var(--term-text-tertiary);
}

.wikiLink::after {
  content: "]]";
  color: var(--term-text-tertiary);
}

.wikiLink:hover {
  background: var(--term-bg-highlight);
  color: #c4e3ff;
}

.wikiLink:hover::before,
.wikiLink:hover::after {
  color: var(--term-text-secondary);
}

.wikiLink.loading {
  color: var(--term-state-loading);
}

.wikiLink.loading::before {
  content: "[[";
}

.wikiLink.loading::after {
  content: "...]]";
  animation: term-blink 1s step-start infinite;
}

@keyframes term-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}

.wikiLink.broken {
  color: var(--term-state-error);
  text-decoration: line-through;
}

.wikiLink.broken::after {
  content: "]] !";
  text-decoration: none;
}

.wikiLink.error {
  color: var(--term-badge-red-text);
  background: var(--term-badge-red);
  padding: 1px 4px;
}
```

#### Keyboard Shortcut Hint (Optional)
Show jump-to shortcut on hover:
```css
.wikiLink:hover::after {
  content: "]] [Ctrl+Click: open]";
  font-size: var(--term-font-xxs);
  color: var(--term-text-tertiary);
  margin-left: 4px;
}
```

---

### Transclusions

#### Design Philosophy
Transclusions are embedded code blocks or imported modules. They should feel like viewing referenced content inline - with clear attribution and visual boundary. Line-number-style gutter indicates depth.

#### Visual Concept
```
  1 | # Main Document
  2 |
  3 | Some introductory text...
  4 |
  - | +-- embed: parent-note.md --------------------------+
    | |                                                    |
    | |   Transcluded content appears inside a bordered   |
    | |   container with clear file-path header.          |
    | |                                                    |
    | |   - | +-- embed: child-note.md ----------------+  |
    | |     | |                                        |  |
    | |     | |   Nested transclusion with deeper     |  |
    | |     | |   gutter indicator.                    |  |
    | |     | |                                        |  |
    | |     | +----------------------------------------+  |
    | |                                                    |
    | +----------------------------------------------------+
  5 |
  6 | Continuation of main document...
```

#### Structure
1. **Container**: Bordered box with subtle background
2. **Header bar**: File-path style with "embed:" prefix
3. **Gutter**: Left column with depth indicator (-, --, ---)
4. **Content**: Standard content rendering

#### CSS Specification
```css
.standardTransclusion {
  --gutter-width: 24px;
  --depth-color: var(--term-accent-function);

  display: block;
  position: relative;
  background: var(--term-bg-surface);
  border: 1px solid var(--term-border-default);
  border-radius: 6px;
  margin: 1em 0;
  overflow: hidden;
}

.standardTransclusion.level-2 {
  --depth-color: #b48eda;
  margin-left: 8px;
}

.standardTransclusion.level-3 {
  --depth-color: #9674c2;
  margin-left: 8px;
}

/* Header bar - file path style */
.standardTransclusionHeader {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: var(--term-bg-gutter);
  border-bottom: 1px solid var(--term-border-muted);
  font-family: var(--term-font-mono);
  font-size: var(--term-font-sm);
}

/* Embed indicator */
.standardTransclusionHeader::before {
  content: "embed:";
  color: var(--term-accent-comment);
}

/* Source name - looks like file path */
.standardTransclusionSourcePill {
  color: var(--term-accent-function);
  background: transparent;
  border: none;
  padding: 0;
  font-family: var(--term-font-mono);
  font-size: var(--term-font-sm);
  cursor: pointer;
  transition: color 100ms ease;
}

.standardTransclusionSourcePill:hover {
  color: #e0c4ff;
  text-decoration: underline;
}

/* File extension */
.standardTransclusionSourcePill::after {
  content: ".md";
  color: var(--term-text-tertiary);
}

/* Content area with gutter */
.standardTransclusionContent {
  display: flex;
}

/* Gutter (left side) */
.standardTransclusionGutter {
  width: var(--gutter-width);
  min-width: var(--gutter-width);
  background: var(--term-bg-gutter);
  border-right: 1px solid var(--term-border-muted);
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding-top: 12px;
  color: var(--depth-color);
  font-family: var(--term-font-mono);
  font-size: var(--term-font-xs);
}

.standardTransclusion.level-1 .standardTransclusionGutter::before {
  content: "-";
}

.standardTransclusion.level-2 .standardTransclusionGutter::before {
  content: "--";
}

.standardTransclusion.level-3 .standardTransclusionGutter::before {
  content: "---";
}

/* Content body */
.standardTransclusionBody {
  flex: 1;
  padding: 12px 16px;
  font-family: var(--term-font-mono);
  font-size: var(--term-font-base);
  line-height: var(--term-leading-normal);
  color: var(--term-text-primary);
}

/* Nested transclusions */
.standardTransclusionBody .standardTransclusion {
  margin: 0.75em 0;
}
```

#### Status Badges in Header
Add status badge for special states:
```css
.standardTransclusionStatusBadge {
  font-size: var(--term-font-xxs);
  padding: 2px 6px;
  border-radius: 10px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-left: auto;
}

.standardTransclusionStatusBadge.loading {
  background: var(--term-badge-neutral);
  color: var(--term-badge-neutral-text);
}

.standardTransclusionStatusBadge.error {
  background: var(--term-badge-red);
  color: var(--term-badge-red-text);
}

.standardTransclusionStatusBadge.loop {
  background: var(--term-badge-orange);
  color: var(--term-badge-orange-text);
}
```

#### State Variations

**Loading State**
```css
.standardTransclusion.loading {
  border-style: dashed;
}

.standardTransclusionBody.loading {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--term-state-loading);
  min-height: 48px;
}

.standardTransclusionBody.loading::before {
  content: "";
  width: 14px;
  height: 14px;
  border: 2px solid var(--term-border-default);
  border-top-color: var(--term-accent-function);
  border-radius: 50%;
  animation: term-spin 0.6s linear infinite;
}

@keyframes term-spin {
  to { transform: rotate(360deg); }
}
```

**Error/Not Found States**
```css
.standardTransclusion.error,
.standardTransclusion.notFound {
  border-color: var(--term-state-error);
}

.standardTransclusion.error .standardTransclusionHeader,
.standardTransclusion.notFound .standardTransclusionHeader {
  background: var(--term-state-error-bg);
}

.standardTransclusionNotFound,
.standardTransclusionError {
  color: var(--term-state-error);
  font-family: var(--term-font-mono);
  padding: 12px;
}

.standardTransclusionNotFound::before {
  content: "error: ";
  color: var(--term-state-error);
  font-weight: 600;
}
```

**Loop Detected**
```css
.standardTransclusionLoopMessage {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--term-state-warning);
  background: var(--term-state-warning-bg);
  padding: 8px 12px;
  border-radius: 4px;
  font-family: var(--term-font-mono);
  font-size: var(--term-font-sm);
}

.standardTransclusionLoopMessage::before {
  content: "warn:";
  font-weight: 600;
}
```

---

### Tables

#### Design Philosophy
Tables are data displays, like output from a CLI tool. Clean monospace grid, clear headers, optional row numbers.

#### Visual Treatment
```css
table {
  border-collapse: collapse;
  width: 100%;
  margin: 1.5em 0;
  font-family: var(--term-font-mono);
  font-size: var(--term-font-sm);
  border: 1px solid var(--term-border-default);
  border-radius: 6px;
  overflow: hidden;
}

thead {
  background: var(--term-bg-gutter);
}

th {
  font-weight: 600;
  color: var(--term-text-primary);
  text-align: left;
  padding: 8px 16px;
  border-bottom: 1px solid var(--term-border-emphasis);
}

td {
  color: var(--term-text-secondary);
  padding: 8px 16px;
  border-bottom: 1px solid var(--term-border-muted);
  vertical-align: top;
}

tbody tr:last-child td {
  border-bottom: none;
}

/* Row hover */
tbody tr:hover td {
  background: var(--term-bg-highlight);
}

/* Row numbers (optional) */
tbody tr {
  counter-increment: row;
}

td:first-child::before {
  content: counter(row);
  display: inline-block;
  width: 2em;
  color: var(--term-text-tertiary);
  text-align: right;
  margin-right: 1em;
  font-size: var(--term-font-xs);
}

/* Wiki-links in tables */
td .wikiLink {
  font-size: inherit;
}
```

#### CLI-Output Style Variant
For data-heavy tables:
```css
table.cli-output {
  font-variant-numeric: tabular-nums;
}

table.cli-output th {
  text-transform: uppercase;
  font-size: var(--term-font-xs);
  letter-spacing: 0.05em;
  color: var(--term-accent-comment);
}
```

---

### Blockquotes

#### Design Philosophy
Blockquotes are like commented-out sections or terminal output. Use comment-style prefix.

```css
blockquote {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-base);
  line-height: var(--term-leading-normal);
  color: var(--term-accent-comment);
  margin: 1em 0;
  padding: 0.75em 1em;
  background: var(--term-bg-surface);
  border-left: 3px solid var(--term-border-emphasis);
  border-radius: 0 4px 4px 0;
}

/* Optional: Add # prefix to each line */
blockquote p::before {
  content: "# ";
  color: var(--term-text-tertiary);
}
```

---

### Code Blocks

#### Inline Code
```css
code:not(pre code) {
  font-family: var(--term-font-mono);
  font-size: 0.95em;
  background: var(--term-bg-surface);
  padding: 2px 6px;
  border-radius: 3px;
  color: var(--term-accent-string);
  border: 1px solid var(--term-border-muted);
}
```

#### Fenced Code Blocks
```css
pre {
  position: relative;
  font-family: var(--term-font-mono);
  font-size: var(--term-font-sm);
  line-height: var(--term-leading-code);
  background: var(--term-bg-surface);
  border: 1px solid var(--term-border-default);
  border-radius: 6px;
  overflow-x: auto;
  margin: 1.5em 0;
}

/* Language badge */
pre[data-language]::before {
  content: attr(data-language);
  position: absolute;
  top: 0;
  right: 0;
  padding: 4px 12px;
  font-size: var(--term-font-xxs);
  color: var(--term-text-tertiary);
  background: var(--term-bg-gutter);
  border-bottom-left-radius: 4px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

/* Line numbers container */
pre .line-numbers {
  display: flex;
}

pre .line-numbers-gutter {
  width: 48px;
  text-align: right;
  padding: 16px 12px 16px 0;
  color: var(--term-text-tertiary);
  background: var(--term-bg-gutter);
  border-right: 1px solid var(--term-border-muted);
  user-select: none;
}

pre .line-numbers-content {
  flex: 1;
  padding: 16px;
}

pre code {
  background: none;
  border: none;
  padding: 0;
  color: var(--term-text-primary);
}
```

---

### Lists

```css
ul, ol {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-base);
  line-height: var(--term-leading-normal);
  padding-left: 2em;
  margin: 1em 0;
}

li {
  margin: 0.25em 0;
  color: var(--term-text-primary);
}

/* Dash bullets for unordered */
ul {
  list-style-type: none;
}

ul > li::before {
  content: "-";
  color: var(--term-text-tertiary);
  display: inline-block;
  width: 2em;
  margin-left: -2em;
}

/* Numeric for ordered */
ol li::marker {
  color: var(--term-text-tertiary);
  font-variant-numeric: tabular-nums;
}

/* Task list items */
li.task-item {
  list-style: none;
}

li.task-item::before {
  content: "[ ] ";
  color: var(--term-text-tertiary);
}

li.task-item.checked::before {
  content: "[x] ";
  color: var(--term-accent-class);
}
```

---

## Interaction Design

### Microinteractions

| Element | Trigger | Animation | Duration |
|---------|---------|-----------|----------|
| Wiki-link | Hover | Background highlight | 100ms ease |
| Source pill | Hover | Underline, color brighten | 100ms ease |
| Table row | Hover | Background highlight | 100ms ease |
| Loading spinner | Continuous | Rotation | 0.6s linear |
| Blink animation | Continuous | Opacity pulse | 1s step-start |
| Status badge | Appear | Fade in | 150ms ease |

### Focus States
Terminal-style visible focus:
```css
:focus-visible {
  outline: 2px solid var(--term-accent-variable);
  outline-offset: 2px;
  border-radius: 3px;
}
```

### Keyboard Shortcuts
Display discoverable shortcuts:
```css
kbd {
  font-family: var(--term-font-mono);
  font-size: var(--term-font-xs);
  background: var(--term-bg-gutter);
  border: 1px solid var(--term-border-default);
  border-radius: 3px;
  padding: 2px 6px;
  color: var(--term-text-secondary);
}
```

---

## Edge Cases

| Scenario | Design Response |
|----------|-----------------|
| **Empty transclusion** | Loading spinner with "loading..." text in gutter area |
| **Very long note name** | Truncate with ellipsis; show full path on hover tooltip |
| **3+ nesting levels** | Gutter shows "---+" for 4+; color continues darkening |
| **Transclusion in table cell** | Compact: no gutter, reduced header, inline layout |
| **Many wiki-links in paragraph** | Brackets provide rhythm; background hover aids selection |
| **Broken link in transclusion** | Red border, error badge in header, stderr-style message |

### Transclusion in Table Cell
```css
td .standardTransclusion {
  background: transparent;
  border: none;
  margin: 0;
  padding: 0;
}

td .standardTransclusionHeader {
  padding: 2px 0;
  background: transparent;
  border: none;
  font-size: var(--term-font-xs);
}

td .standardTransclusionHeader::before {
  content: "@";  /* Simplified indicator */
}

td .standardTransclusionGutter {
  display: none;
}

td .standardTransclusionBody {
  padding: 4px 0;
}
```

---

## Accessibility Specification

### Color Contrast
| Element | Foreground | Background | Ratio |
|---------|------------|------------|-------|
| Body text | #e6edf3 | #0d1117 | 13.8:1 |
| Wiki-link | #a5d6ff | #0d1117 | 9.8:1 |
| Secondary text | #8b949e | #0d1117 | 5.6:1 |
| Error | #f85149 | #0d1117 | 5.4:1 |
| Function/embed | #d2a8ff | #0d1117 | 8.2:1 |

All ratios exceed WCAG AA (4.5:1 for normal text).

### Keyboard Navigation
- Tab through interactive elements in document order
- Enter activates links
- Visible focus indicators match terminal cursor style
- Shortcuts displayed as kbd elements

### Screen Reader Considerations
- Wiki-links: `role="link"`, announce "wiki link to [name]"
- Transclusions: `role="region"`, `aria-label="Embedded content from [name].md"`
- Loading states: `aria-busy="true"`
- Status badges: `role="status"` with appropriate aria-live

---

## Trade-off Analysis

| Strength | Weakness |
|----------|----------|
| Familiar to developers who live in terminals/IDEs | Monospace body text harder to read for long prose |
| High information density | May feel "cold" or technical |
| Brackets/syntax visible aids understanding | More visual noise than minimal designs |
| Gutter indicators clearly show nesting | Requires more horizontal space |
| Status badges provide clear feedback | Can look "busy" with many elements |
| Seamless code/prose integration | Less suitable for non-technical users |

**Best suited for**: Software engineers and developers. Technical documentation writers. Users who prefer VSCode-like interfaces. Those who write code-heavy notes.

**Not ideal for**: Users who prefer prose-focused writing. Those sensitive to monospace readability. Creative writing or journaling use cases.

---

## Implementation Handoff Notes

### CSS Variable Migration
Replace current variables with `--term-*` namespace.

### Key Dependencies
- JetBrains Mono font (or Fira Code, SF Mono fallback)
- No icons required - use text/unicode indicators
- CSS counters for line numbers

### Font Loading Strategy
```css
/* JetBrains Mono from Google Fonts or self-hosted */
@import url('https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@400;600&display=swap');

/* Or use system monospace fallback */
--term-font-mono: ui-monospace, "JetBrains Mono", "Fira Code", "SF Mono", Menlo, Consolas, monospace;
```

### Animation Performance
- Spinner uses transform (GPU accelerated)
- Blink uses opacity (efficient)
- Hover states use background-color only

### Testing Priorities
1. Monospace readability for long-form content
2. Wiki-link bracket visibility and recognition
3. Nesting depth clarity via gutter indicators
4. Information density tolerance
5. Code block line number alignment

### Open Questions for Development
1. Should line numbers in code blocks be selectable or not?
2. How to handle wiki-link target paths that include `/`?
3. Should gutter depth indicator be customizable (-, *, >)?
4. Consider optional line numbers for main document content?
