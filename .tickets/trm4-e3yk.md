---
id: trm4-e3yk
status: open
deps: []
links: []
created: 2026-02-07T20:45:23Z
type: task
priority: 2
assignee: Opus_4_6__NickolaysClaude
tags: [theme, css, code]
---
# Theme-control inline code padding & border-radius

## What
Inline code elements have hardcoded border-radius: 4px and padding: 0.15em 0.4em.

## Why
EditorCodeTheme already has borderColor, so padding and border-radius are natural extensions. Without theming these, future designs cannot fully customize inline code appearance despite the theme system being in place for other code properties.

## Approach
Add borderRadius and padding to EditorCodeTheme (which already has borderColor), and expose as CSS variables.

## Ref
Plan Section 9 from theme flexibility migration.

## Origin
FOLLOW_UP_WORK_TODO.md item #4 (MEDIUM priority) from Phase 02 theme flexibility migration.

