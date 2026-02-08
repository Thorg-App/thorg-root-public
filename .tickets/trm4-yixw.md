---
id: trm4-yixw
status: open
deps: []
links: []
created: 2026-02-07T20:45:21Z
type: task
priority: 2
assignee: Opus_4_6__NickolaysClaude
tags: [theme, css, headings]
---
# Theme-control heading border customization (h1/h2 border-bottom)

## What
h1/h2 have hardcoded border-bottom in editorContent.css.

## Why
Inconsistent with the new theme-controlled approach for all other borders. Future themes may want different heading underline styles (color, thickness, style, or none). This is a gap in the theme flexibility migration — headings were not migrated to theme-controlled borders.

## Approach
Add heading border properties to the theme type and expose them as CSS variables, following the same pattern used for transclusion and table borders.

## Ref
Plan Section 9 from theme flexibility migration.

## Origin
FOLLOW_UP_WORK_TODO.md item #3 (MEDIUM priority) from Phase 02 theme flexibility migration.

