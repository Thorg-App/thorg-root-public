---
id: trm4-isr0
status: open
deps: []
links: []
created: 2026-02-07T20:45:19Z
type: task
priority: 0
assignee: Opus_4_6__NickolaysClaude
tags: [theme, transclusion, css]
---
# Add error/notFound state styling for scholarly transclusion design

## What
.standardTransclusion.notFound / .error re-introduces card-style box-shadow, which looks out of place on the Craft scholarly design (which uses boxShadow: 'none').

## Why
The scholarly (Craft) transclusion design intentionally removes box-shadow in favor of border-left accent styling. Error/NotFound states bypass this by adding box-shadow back, breaking the visual consistency of the scholarly design language.

## Approach
Add border-left-color override to error color for scholarly mode. The implementor should decide whether to use a theme flag or CSS-only approach.

## Ref
Plan Section 7.2, IMPLEMENTATION_REVIEWER notes.

## Origin
FOLLOW_UP_WORK_TODO.md item #2 (HIGH priority) from Phase 02 theme flexibility migration.

