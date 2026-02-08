# Problem Definition

## Context

Thorg is a Personal Knowledge Management (PKM) tool similar to Dendron and Obsidian. The WYSIWYG editor component is built with Milkdown (ProseMirror-based) and currently uses a Nord-derived color scheme with styling created by engineers rather than designers.

The editor must support markdown with extended PKM-specific syntax:
- **Wiki-links**: `[[note-name]]` - internal links to other notes
- **Transclusions**: `![[note-name]]` - embedded note content inline
- **Tables**: GFM tables that can contain wiki-links and other rich content

The current implementation exists and functions, but lacks cohesive design thinking. Individual elements were styled in isolation without a unified design philosophy.

## User Profile

**Primary Users**: Software Engineers and technical knowledge workers

**Characteristics**:
- Highly keyboard-oriented; prefer keyboard shortcuts over mouse navigation
- Value efficiency and minimal friction in their workflow
- Spend extended periods reading and writing in the editor
- Comfortable with markdown syntax; use WYSIWYG as a rendering preview while maintaining markdown mental model
- Often work in dark environments (prefer dark themes)
- Appreciate information density but not visual clutter
- Accustomed to tools like VSCode, terminal emulators, and code documentation

**Expectations**:
- Immediate responsiveness; no perceived lag
- Consistent behavior with markdown conventions
- Clear visual hierarchy without excessive decoration
- Professional, subdued aesthetics (not playful or colorful)

## Problem Statement

The current design has three core issues:

### 1. Lack of Cohesive Design Philosophy
Elements were styled individually without a unifying visual language. Tables look like they came from one design system, transclusions from another, and wiki-links from a third. There is no consistent visual DNA connecting these elements.

### 2. Transclusion Boundary Clarity vs Integration
The hardest design challenge: transclusions embed another note's content inline. Users must clearly perceive:
- Where embedded content begins and ends
- That this content comes from elsewhere (not authored here)
- What note the content is from

Yet the transcluded content should feel integrated into the document flow, not like a foreign object.

Current approach uses:
- A "floating card" with rounded corners and shadow
- Header with source pill showing note name
- Color-coded accents for nesting levels (cyan -> purple -> orange)

This creates visual boundaries but may be too heavy-handed for writing flow.

### 3. Missing Design Rationale
The current styling has no documented reasoning. Future maintainers cannot understand why decisions were made, making evolution difficult.

## User Goals

### Primary Goals
1. **Find connections** - Quickly recognize and navigate wiki-links to explore related knowledge
2. **Understand content boundaries** - Know immediately when content is transcluded vs authored locally
3. **Edit efficiently** - Make changes without fighting the interface
4. **Read comfortably** - Consume long-form content during extended sessions

### Secondary Goals
1. **Grasp document structure** - Understand hierarchy through headings, lists, and visual organization
2. **Reference technical content** - Work with code blocks, tables, and structured data
3. **Maintain context** - Navigate deep transclusion nesting without losing orientation

## Business Goals

1. **Differentiation** - Establish a distinctive visual identity that positions Thorg as a professional PKM tool
2. **Adoption** - Reduce friction for new users through intuitive visual language
3. **Retention** - Create an aesthetically pleasing environment users want to spend time in
4. **Maintainability** - Establish a design system that can evolve consistently over time

## Constraints

### Technical
- **Platform**: Renders in VSCode webview (Chromium-based)
- **Framework**: Milkdown/ProseMirror; styling via CSS/CSS Variables
- **Theme base**: Nord color palette is current foundation (can evolve)
- **Performance**: Must not impact editor responsiveness
- **CSS architecture**: Uses CSS variables for theming; consumers can override

### Design
- **Dark mode priority**: Users primarily work in dark environments
- **Accessibility**: Must meet WCAG AA contrast requirements
- **Markdown compatibility**: Visual rendering should not obscure markdown structure
- **Nesting support**: Transclusions can nest arbitrarily deep (practical limit ~3 levels)

### Scope
- **In scope**: Wiki-links, transclusions, tables, typography, blockquotes, code blocks, lists
- **Out of scope**: Light theme (future work), mobile layouts, print styles
- **Timeline**: Design exploration phase; implementation separate

## Success Criteria

### Functional
- [ ] Users can identify wiki-link states (resolved, loading, broken, error) at a glance
- [ ] Users can clearly see transclusion boundaries without conscious effort
- [ ] Users can determine transclusion source note instantly
- [ ] Nested transclusions remain legible up to 3 levels deep
- [ ] Tables with wiki-links are readable and scannable

### Experiential
- [ ] The editor feels calming during extended writing sessions
- [ ] Visual hierarchy guides the eye without demanding attention
- [ ] Transitions between states feel smooth and deliberate
- [ ] The design feels cohesive: elements appear to belong together

### Measurable (future validation)
- Time to identify transclusion source: <500ms
- Time to distinguish broken from resolved wiki-link: <200ms
- Subjective rating of "visual coherence" in user testing: >4/5

## Key Questions to Answer

1. **Transclusion philosophy**: Should transclusions feel like "quotes from elsewhere" (distinct) or "integrated passages" (seamless)? The answer affects every visual choice.

2. **Color role**: Should color primarily indicate state (error, loading) or hierarchy (nesting depth)? Currently it does both; is that overloaded?

3. **Boundary strength**: How prominent should visual boundaries be? Subtle risks confusion; obvious risks distraction.

4. **Typography continuity**: Should transcluded content use identical typography to surrounding content, or have subtle differentiation?

5. **Hover/interaction design**: How much should elements change on hover? Engineers expect interactivity cues; writers may find them distracting.

6. **Table integration**: Should tables feel like structured data (distinct) or prose (integrated)?

## Current State Analysis

### What Works
- Nord color palette provides accessible contrast
- Wiki-link states are distinguishable
- Transclusion nesting colors prevent confusion about depth
- CSS variable architecture enables theming

### What Needs Improvement
- Transclusion card design is visually heavy
- Header decoration (gradient lines) feels arbitrary
- Inconsistent visual language between components
- No clear typography scale or spacing rhythm
- Table styling disconnected from rest of design
- States (loading, error) use inconsistent visual patterns across components

### Patterns to Preserve
- The principle of color-coded nesting levels for transclusions
- The concept of a clickable source indicator for transclusions
- Wiki-link state differentiation approach
- CSS variable-based theming architecture
