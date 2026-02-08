---
id: trm4-u1i2
status: open
deps: []
links: []
created: 2026-02-07T20:45:38Z
type: task
priority: 3
assignee: Opus_4_6__NickolaysClaude
tags: [theme, css, transclusion, table]
---
# Theme-control table-cell transclusion padding

## What
Transclusions inside table cells use hardcoded padding: 8px 10px.

## Why
Could be theme-controlled if future designs need different nested padding. Currently not a problem, but noted for completeness of the theme flexibility migration.

## Approach
PARETO: Use same variable with CSS override (Plan Section 7.3).

## Origin
FOLLOW_UP_WORK_TODO.md item #7 (LOW priority) from Phase 02 theme flexibility migration. YAGNI until a design actually needs this.

