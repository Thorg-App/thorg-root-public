## Task: Create Simplified Craft Design Showcase HTML

### Status: COMPLETED

### Plan

**Goal**: Create a mini version of the craft design showcase focused on tables and multi-level transclusions.

**Steps**:
1. [x] Read the existing full showcase HTML to extract all CSS styles
2. [x] Create simplified HTML at `.ai_out/ux-design-cohesive-themes/design-approaches/1_craft-design-showcase_mini.html`
3. [x] Verify rendering with Playwright
4. [x] Write PRIVATE and PUBLIC context files

### Implementation Notes

- Kept ALL CSS from the original (design tokens, all component styles) verbatim
- Removed all showcase chrome: no showcase-header, no showcase-nav, no color-legend, no showcase-example-label, no border-color-progression, no HTML elements section, no typography section, no wiki-links section
- Body is just `.showcase-container` wrapping a single `.editor-preview` div
- Content is thematically coherent: about PKM/note-taking/knowledge architecture
- Table has 3 rows with wiki links (including one broken link for visual variety)
- 3-level transclusion nesting:
  - Level 1: "note-taking-principles" - heading, paragraph, wiki links
  - Level 2: "atomicity-pattern" - heading, paragraph, fenced code block (markdown)
  - Level 3: "luhmann-on-atomicity" - blockquote with citation, paragraph with wiki links

### Verification

- Playwright screenshot confirms all diamond terminal marks render on transclusion borders
- Progressive border color difference visible across levels
- Code block with language label renders correctly
- Blockquote with citation inside level-3 transclusion renders correctly
- Table with wiki links (resolved and broken states) renders correctly
- Page fits comfortably without excessive scrolling
