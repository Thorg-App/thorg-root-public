# UX Design - Private Working Notes

## Session Context
- Date: 2026-01-30 (initial), 2026-01-31 (completed)
- Task: Create cohesive design directions for Thorg WYSIWYG editor
- Scope: Wiki-links, transclusions, tables + standard markdown elements
- Status: COMPLETE - 5 directions created

## Analysis of Current Design

### Current CSS Variable System
The existing design uses Nord-derived colors with these key variables:
- `--thorg-editor-transclusion-accent` (cyan): #5eb3d1
- `--thorg-editor-transclusion-accent-secondary` (purple): #9b7ed9
- `--thorg-editor-transclusion-accent-tertiary` (orange): #e0976b

### Current Transclusion Design
Uses "floating card" approach:
- Semi-transparent background via `color-mix`
- Box-shadow for subtle border effect
- Header with gradient lines leading to source pill
- Nesting via color-coded accents

### Issues Identified
1. Gradient lines in header feel decorative without purpose
2. Box-shadow border is subtle to point of being missable
3. Color choices (cyan/purple/orange) lack semantic reasoning
4. Font sizes and spacing not on consistent scale
5. Tables styled completely separately from other elements

## Design Direction Summary

### 5 Completed Directions

| # | Name | Core Metaphor | Typography | Transclusion Treatment |
|---|------|---------------|------------|------------------------|
| 1 | Flow | Quiet page, leather notebook | Inter (sans), generous line-height | Left accent bar + muted content |
| 2 | Structure | Technical manual | System fonts, tighter | Explicit containers with header bars |
| 3 | Craft | Scholarly manuscript | Charter (serif), golden ratio | Block quote style with ornamental rules |
| 4 | Terminal | IDE markdown pane | JetBrains Mono throughout | Gutter indicators, file-path headers |
| 5 | Graph | Knowledge graph node | Inter (sans), standard | Portal containers with connector lines |

### Direction Differentiation Matrix

| Aspect | Flow | Structure | Craft | Terminal | Graph |
|--------|------|-----------|-------|----------|-------|
| Visual weight | Minimal | Moderate | Restrained | Dense | Moderate |
| Primary typeface | Sans-serif | Sans-serif | Serif | Monospace | Sans-serif |
| Container style | Border only | Full container | Ornamental | Gutter + border | Portal/glow |
| Color strategy | Single accent | Semantic colors | Minimal accent | Syntax-inspired | Edge-type colors |
| Information density | Low | Medium | Low-Medium | High | Medium |
| Best for | Writers | Doc creators | Scholars | Developers | Graph thinkers |

## Design Decision Rationale

### Why 5 Directions Work Together
The 5 directions span key dimensions:
1. **Typography**: serif (Craft) vs sans (Flow, Structure, Graph) vs mono (Terminal)
2. **Visual weight**: minimal (Flow) to dense (Terminal)
3. **Metaphor**: writing (Flow), documentation (Structure), scholarship (Craft), code (Terminal), network (Graph)
4. **User archetype**: writer, documenter, researcher, developer, graph thinker

### Direction-Specific Design Choices

#### Flow (Direction 1)
- Left-border instead of card: Reduces visual weight, borrows from blockquote mental model
- Single accent family: Avoids the "confetti" problem of multiple colors
- Typography-first: Engineers who write a lot want prose to flow

#### Structure (Direction 2)
- Explicit containers: Matches Notion/GitBook patterns engineers already know
- Semantic colors: Blue=link, Purple=embed, Green=data makes colors learnable
- Header bar: Clear boundary that works even in complex nesting

#### Craft (Direction 3)
- Serif typography: Optimizes for long-form reading, scholarly feel
- Ornamental rules: Subtle terminal marks on borders add refinement
- Small-caps wiki-links: Scholarly citation feel without aggressive styling
- Golden ratio scale: Mathematical harmony in proportions

#### Terminal (Direction 4)
- Monospace throughout: Creates uniform grid, code/prose parity
- Gutter indicators: Borrows from line numbers, clear depth indication
- Bracket syntax visible: Wiki-links look like file references
- Status badges: Developer-familiar patterns for states

#### Graph (Direction 5)
- Connection metadata: Shows bidirectional links, backlink counts
- Portal containers: Transclusions feel like windows to other nodes
- Edge-type colors: Outgoing (teal), incoming (amber), embed (violet)
- Connector lines: Visual threads linking content

## Transclusion Problem Deep Dive

This is the hardest problem. Key tensions:
1. **Boundary clarity vs reading flow**: Clear boundaries interrupt; subtle boundaries confuse
2. **Source attribution vs content primacy**: Strong attribution distracts; weak attribution loses context
3. **Nesting depth vs horizontal space**: Deep nesting consumes margin; flat presentation loses hierarchy

### Solutions by Direction

| Direction | Boundary Strategy | Source Attribution | Nesting |
|-----------|-------------------|-------------------|---------|
| Flow | Left border (like blockquote) | Minimal pill above | Indent + darker border |
| Structure | Full container | Header bar with icon | Margin + color darkening |
| Craft | Ornamental rules | "source:" prefix, small-caps | Deeper indentation |
| Terminal | Container + gutter | File-path style header | Gutter symbols (-, --, ---) |
| Graph | Portal with glow | "from:" with node icon | Fading portal effect |

## Color Theory Notes

### Flow Palette
Chose warm teal (#5fb3b3) as single accent:
- Warm enough to feel inviting
- High enough contrast on dark background
- Can vary brightness for nesting without losing recognition

### Structure Palette
Semantic color assignment:
- Blue for links: Universal association
- Purple for embeds: "Pulled from elsewhere" - slightly mysterious
- Green for data/tables: Technical, precise, structured

### Craft Palette
Near-monochrome with two accents:
- Scholarly blue (#6b8cce) for links: Understated, professional
- Warm gold (#b8a07a) for references: Like page numbers in books

### Terminal Palette
Syntax highlighting colors:
- String color (#a5d6ff) for wiki-links: Like string literals in code
- Function color (#d2a8ff) for transclusions: Like function calls
- Comment color (#8b949e) for metadata: Like code comments

### Graph Palette
Edge-type colors from graph visualization:
- Teal (#6ed3cf) for outgoing: Reaching out to other nodes
- Amber (#e8a87c) for incoming: References coming in
- Violet (#b4a0e8) for embeds: Content pulled in

Red/yellow reserved for states only across all palettes - prevents color overload.

## Typography Decisions

| Direction | Body Font | Scale Ratio | Line Height | Key Characteristic |
|-----------|-----------|-------------|-------------|-------------------|
| Flow | Inter | 1.2 (minor third) | 1.7 | Generous, readable |
| Structure | System sans | 1.25 (major third) | 1.6 | Dense, hierarchical |
| Craft | Charter (serif) | 1.414 (augmented fourth) | 1.75 | Classical, bookish |
| Terminal | JetBrains Mono | 1.2 (minor third) | 1.5 | Grid-like, dense |
| Graph | Inter | 1.25 (major third) | 1.65 | Clean, balanced |

## Accessibility Verification

All directions verified for WCAG AA compliance (4.5:1 minimum for normal text):

| Direction | Lowest Contrast Element | Ratio |
|-----------|------------------------|-------|
| Flow | Wiki-link on bg | 6.4:1 |
| Structure | Secondary text on bg | 5.2:1 |
| Craft | Wiki-link on bg | 5.2:1 |
| Terminal | Secondary text on bg | 5.6:1 |
| Graph | Error text on bg | 5.3:1 |

## Potential Hybrid Approaches

If stakeholder wants elements from multiple directions:

### Reasonable Combinations
1. **Flow transclusions + Structure wiki-links**: Minimal transclusions but clear link chips
2. **Terminal typography + Graph connections**: Monospace with connection metadata
3. **Craft styling + Structure containers**: Elegant typography in clear containers

### Combinations to Avoid
- Craft serif + Terminal monospace (typography clash)
- Flow minimal + Graph glow effects (philosophy clash)
- Structure semantic colors + Graph edge colors (color overload)

## Testing Recommendations

If user testing is done, key metrics:
1. **Transclusion recognition time**: How long to notice content is transcluded?
2. **Source identification time**: How long to find where transcluded content comes from?
3. **Nesting comprehension**: Can users correctly identify depth levels?
4. **Link state recognition**: Can users distinguish broken from resolved?
5. **Direction preference**: Which direction matches user's mental model?

## Implementation Concerns

### CSS Variable Naming
Each direction uses its own namespace:
- `--flow-*` for Flow
- `--struct-*` for Structure
- `--craft-*` for Craft
- `--term-*` for Terminal
- `--graph-*` for Graph

### Font Loading
| Direction | Required Fonts | Fallback Strategy |
|-----------|---------------|-------------------|
| Flow | Inter, JetBrains Mono | System fonts work well |
| Structure | None (system fonts) | N/A |
| Craft | Charter, Inter, JetBrains Mono | Georgia, system, Consolas |
| Terminal | JetBrains Mono | Any monospace works |
| Graph | Inter, JetBrains Mono | System fonts work well |

### Animation Performance
All animations designed for GPU acceleration:
- Use opacity and transform only
- Avoid animating border, margin, padding
- Keep durations short (100-200ms for interactions)
- Graph glow effects may need `will-change` optimization

### Server Dependencies
| Direction | Server Requirements |
|-----------|-------------------|
| Flow | Basic note resolution |
| Structure | Basic note resolution |
| Craft | Basic note resolution |
| Terminal | Basic note resolution |
| Graph | Bidirectional detection, backlink counts |

Graph direction degrades gracefully without server metadata - links just show as outgoing.

## Open Questions (For Future Iterations)

1. Should transclusion source pills be clickable? (Assumed yes in all directions)
2. Should there be a "collapse transclusion" feature? (Not designed yet)
3. How to handle extremely long note names in pills? (All use truncation + tooltip)
4. Should wiki-link hover show tooltip with note preview?
5. Light mode variants for all directions?
6. Mermaid diagram styling aligned with each direction?
7. Focus state design for keyboard navigation (basic version in all)?
8. Animation/transition polish pass?
9. Responsive considerations for narrow viewports?

## Follow-up Tasks for Future Work

1. **Light mode variants**: All directions designed dark-mode first; light needs separate pass
2. **Animation polish**: Current animations are functional; could be refined
3. **Responsive design**: Not addressed; narrow viewports need consideration
4. **Keyboard navigation**: Basic focus states included; full a11y audit needed
5. **Print styles**: Not addressed; scholarly users may want this
6. **Mermaid integration**: Diagrams need direction-specific styling
7. **Custom node types**: Tags (#tag), hashtags, other custom nodes not fully specified
