# UX Design Directions - Public Summary

## Overview

Five distinct design directions have been created for the Thorg WYSIWYG markdown editor. All directions address the core PKM elements: wiki-links, transclusions, tables, and standard markdown typography.

## Deliverables

| File | Description |
|------|-------------|
| `0_problem-definition.md` | Analysis of design challenges, user profiles, and success criteria |
| `1_direction-flow.md` | "Flow" - Writing-first, minimal design (Bear/iA Writer inspired) |
| `2_direction-structure.md` | "Structure" - Documentation-first design (Notion/GitBook inspired) |
| `3_direction-craft.md` | "Craft" - Artisanal typography design (Typora/LaTeX inspired) |
| `4_direction-terminal.md` | "Terminal" - Developer-first design (VSCode/GitHub inspired) |
| `5_direction-graph.md` | "Graph" - Connection-first design (Obsidian graph-view inspired) |

---

## Direction Comparison Matrix

| Aspect | Flow | Structure | Craft | Terminal | Graph |
|--------|------|-----------|-------|----------|-------|
| **Visual weight** | Minimal | Moderate | Restrained | Dense | Moderate |
| **Typography** | Sans-serif (Inter) | System sans | Serif (Charter) | Monospace | Sans-serif (Inter) |
| **Container style** | Left border only | Full containers | Ornamental rules | Gutter + border | Portal with glow |
| **Color strategy** | Single accent | Semantic | Minimal | Syntax-inspired | Edge-type colors |
| **Best for** | Writers | Doc creators | Scholars | Developers | Graph thinkers |

---

## Direction 1: "Flow"

**Philosophy**: The interface disappears, leaving only words.

| Component | Treatment |
|-----------|-----------|
| **Transclusions** | Left accent bar + source pill; no container background |
| **Wiki-links** | Accent-colored text, underline on hover |
| **Nesting** | Indentation + darker left border |
| **Visual weight** | Minimal; typography-driven hierarchy |

**Color**: Single warm teal accent family (#5fb3b3)

**Best suited for**: Writers who want distraction-free experience.

---

## Direction 2: "Structure"

**Philosophy**: Information has structure, and that structure should be visible.

| Component | Treatment |
|-----------|-----------|
| **Transclusions** | Explicit containers with header bar and background |
| **Wiki-links** | Chip-style with visible background |
| **Nesting** | Container margin + purple accent darkening |
| **Visual weight** | Moderate; container-driven hierarchy |

**Color**: Semantic colors (blue=links, purple=embeds, green=data)

**Best suited for**: Users who create structured documentation and frequently navigate.

---

## Direction 3: "Craft"

**Philosophy**: Typography elevated to art form; every character honors typographic tradition.

| Component | Treatment |
|-----------|-----------|
| **Transclusions** | Block quote style with ornamental terminal marks |
| **Wiki-links** | Small-caps treatment, scholarly feel |
| **Nesting** | Deeper indentation with fainter borders |
| **Visual weight** | Restrained; classical proportions |

**Color**: Near-monochrome with scholarly blue (#6b8cce) and warm gold (#b8a07a) accents

**Best suited for**: Users who value beautiful typography and extended reading comfort.

---

## Direction 4: "Terminal"

**Philosophy**: The editor is a developer's workspace; code and prose coexist.

| Component | Treatment |
|-----------|-----------|
| **Transclusions** | Container with gutter depth indicators (-, --, ---) |
| **Wiki-links** | Bracket syntax visible [[note]], string-colored |
| **Nesting** | Gutter symbols + margin indentation |
| **Visual weight** | High density; monospace grid |

**Color**: Syntax highlighting palette (strings, functions, comments)

**Best suited for**: Software engineers and technical documentation writers.

---

## Direction 5: "Graph"

**Philosophy**: Every wiki-link is a visible thread in a larger knowledge web.

| Component | Treatment |
|-----------|-----------|
| **Transclusions** | Portal containers with connector lines and glow |
| **Wiki-links** | Connection indicators (->, <->), backlink counts |
| **Nesting** | Fading portal effect with diminishing glow |
| **Visual weight** | Moderate; connection-driven hierarchy |

**Color**: Edge-type colors (teal=outgoing, amber=incoming, violet=embed)

**Best suited for**: Users who think in terms of knowledge graphs.

---

## Key Design Decisions

### Transclusion Boundary Problem

This was identified as the hardest design challenge. Each direction takes a different approach:

| Direction | Boundary Strategy |
|-----------|-------------------|
| Flow | Subtle left border (like blockquotes) with muted content |
| Structure | Explicit containers with colored header bars |
| Craft | Ornamental rules with terminal marks |
| Terminal | Bordered container with line-number-style gutter |
| Graph | Portal effect with glow and connector lines |

### Wiki-Link States

All directions support: **resolved**, **loading**, **broken**, **error**. Visual treatments differ but semantic meanings are consistent.

### Nesting Depth

All directions handle nesting via visual variation:

| Direction | Nesting Indicator |
|-----------|-------------------|
| Flow | Border color: teal -> darker teal |
| Structure | Purple family: bright -> medium -> dark |
| Craft | Border opacity + indentation |
| Terminal | Gutter symbol: - -> -- -> --- |
| Graph | Portal glow diminishes at each level |

---

## Implementation Notes

### CSS Variables

Each direction uses its own namespace for variables:
- `--flow-*` for Flow
- `--struct-*` for Structure
- `--craft-*` for Craft
- `--term-*` for Terminal
- `--graph-*` for Graph

### Font Requirements

| Direction | Fonts Required | System Fallback OK? |
|-----------|---------------|-------------------|
| Flow | Inter, JetBrains Mono | Yes |
| Structure | None (system fonts) | N/A |
| Craft | Charter, Inter, JetBrains Mono | Georgia, system work |
| Terminal | JetBrains Mono | Any monospace |
| Graph | Inter, JetBrains Mono | Yes |

### Server Requirements

| Direction | Additional Data Needed |
|-----------|----------------------|
| Flow, Structure, Craft, Terminal | Basic note resolution |
| Graph | Bidirectional detection, backlink counts (degrades gracefully) |

### Accessibility

All directions meet WCAG AA contrast requirements (4.5:1 minimum for normal text). Lowest contrast ratios range from 5.2:1 to 6.4:1 across all directions.

---

## Recommendation for Selection

| If the user prioritizes... | Choose |
|---------------------------|--------|
| Distraction-free writing | Flow |
| Structured documentation | Structure |
| Beautiful typography | Craft |
| Developer familiarity | Terminal |
| Knowledge connections | Graph |

---

## Next Steps

1. **Stakeholder review**: Present all 5 directions for feedback
2. **User preference testing** (optional): Which direction matches user mental models?
3. **Direction selection**: Choose one direction or request hybrid
4. **Implementation handoff**: Each direction document contains detailed CSS specifications

---

## File Locations

All design documents are located at:
```
.ai_out/ux-design-cohesive-themes/design-approaches/
```

Files:
- `0_problem-definition.md` - Problem context and constraints
- `1_direction-flow.md` - Flow direction full specification
- `2_direction-structure.md` - Structure direction full specification
- `3_direction-craft.md` - Craft direction full specification
- `4_direction-terminal.md` - Terminal direction full specification
- `5_direction-graph.md` - Graph direction full specification
- `PRINCIPAL_UX_DESIGNER__PRIVATE.md` - Working notes and rationale
- `PRINCIPAL_UX_DESIGNER__PUBLIC.md` - This summary document
