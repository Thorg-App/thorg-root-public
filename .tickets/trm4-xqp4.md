---
id: trm4-xqp4
status: open
deps: [trm4-0onl]
links: []
created: 2026-02-07T20:45:46Z
type: task
priority: 3
assignee: Opus_4_6__NickolaysClaude
tags: [tech-debt, css, naming, cleanup]
---
# Align CSS variable naming: remove legacy --thorg-editor-* namespace

## What
Two CSS variable namespaces coexist:
- New: --thorg-transclusion-*, --thorg-table-*
- Legacy: --thorg-editor-transclusion-*, --thorg-editor-table-*

## Why
Inconsistent naming creates confusion about which is canonical. After the legacy variable migration (item #1) completes, the legacy namespace can be fully removed, unifying the naming convention.

## Dependency
Blocked by: legacy variable migration ticket (wikiLink.css & mermaidDiagram.css migration).

## Origin
FOLLOW_UP_WORK_TODO.md item #9 (LOW priority) from Phase 02 theme flexibility migration.

