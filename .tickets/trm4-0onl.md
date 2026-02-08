---
id: trm4-0onl
status: open
deps: []
links: []
created: 2026-02-07T20:45:18Z
type: task
priority: 0
assignee: Opus_4_6__NickolaysClaude
tags: [theme, css, tech-debt]
---
# Migrate wikiLink.css & mermaidDiagram.css off legacy transclusion variables

## What
wikiLink.css (2 usages) and mermaidDiagram.css (8 usages) still consume legacy transclusion CSS variables that are semantically wrong:
- --thorg-editor-transclusion-border
- --thorg-editor-transclusion-background
- --thorg-editor-transclusion-header-background

## Why
These are NOT transclusion-specific; they describe general element borders/backgrounds. This coupling prevents clean removal of legacy fields from EditorTransclusionTheme, blocking full completion of the theme flexibility migration.

## Approach
Create dedicated per-component variables (e.g., --thorg-wiki-link-*, --thorg-mermaid-*) or shared --thorg-editor-element-* variables. After migration, remove legacy fields:
- EditorTransclusionTheme: borderColor, backgroundColor, headerBackground, cardBackground
- useApplyThemeVariables: lines 108-114 (legacy variable setters)
- editor-variables.css: legacy fallback defaults

## Files
- source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wikiLink/wikiLink.css
- source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/mermaidDiagram.css

## Origin
FOLLOW_UP_WORK_TODO.md item #1 (HIGH priority) from Phase 02 theme flexibility migration.

