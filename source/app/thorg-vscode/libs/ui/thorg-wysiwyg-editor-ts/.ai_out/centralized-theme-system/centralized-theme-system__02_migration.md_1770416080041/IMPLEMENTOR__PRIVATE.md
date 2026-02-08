# Implementor Private State -- Phase A+B+C

## Status
- Phase A: COMPLETE
- Phase B: COMPLETE
- Phase C: COMPLETE

## Files Modified

### Phase A+B (unchanged from prior iteration)

#### thorg-core-data-only-ts
- `src/theme/ThemeProperties.ts` -- Added `BorderEdge`, `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme`. Updated `EditorTableTheme`, `EditorTransclusionTheme`, `EditorBlockquoteTheme`.
- `src/theme/EditorThemeDefaults.ts` -- Added layout defaults for transclusion, source pill, terminal marks, blockquote border width.

#### thorg-react-primitives
- `src/theme/PreSetThemes.ts` -- Updated Craft theme with all new fields.
- `src/theme/useApplyThemeVariables.ts` -- Added ~35 new CSS variable mappings.
- `src/theme/useApplyThemeVariables.test.ts` -- Added 7 new test cases, updated table test.

#### thorg-wysiwyg-editor-ts
- `src/internal/styling/editor-variables.css` -- Added new variable fallbacks, removed old table border variables.
- `src/internal/styling/editorContent.css` -- Migrated table, blockquote, inline code.
- `src/internal/plugins/standard-transclusion/standardTransclusion.css` -- Full container/pill/terminal/header migration.
- `src/internal/plugins/table-controls/tableControls.css` -- Migrated surface-dark usage.

#### thorg-ui-test-tools
- `src/theme/mockThemes.ts` -- Updated both mock themes for new interface.

### Phase C (new in this iteration)

#### thorg-wysiwyg-editor-ts
- `src/internal/dev/test-fixtures.ts` -- Added 3 fixtures: `craft-table`, `craft-transclusion`, `craft-transclusion-nested`. Updated `FixtureId` type.
- `src/internal/styling/editorContent.css` -- Fixed CSS specificity: added `.milkdown` ancestor prefix on table container selectors to beat Tailwind prose `@media` rule.
- `e2e/craft-table-design.spec.ts` -- NEW: 6 E2E tests for Craft table scholarly design. Uses `beforeEach` with shared `table` locator at describe scope.
- `e2e/craft-table-design.spec.ts-snapshots/craft-table-scholarly-chromium-linux.png` -- Screenshot baseline.
- `e2e/craft-transclusion-design.spec.ts` -- NEW: 12 E2E tests for Craft transclusion scholarly design. Nested describes with `beforeEach` for container vs source pill groups. Removed unused `waitForEditorReady` import.
- `e2e/craft-transclusion-design.spec.ts-snapshots/craft-transclusion-scholarly-chromium-linux.png` -- Screenshot baseline.
- `e2e/table-styling.spec.ts` -- Updated header background assertion (accept transparent), hover variable regex (accept rgba).
- `e2e/transclusion-table-cell.spec.ts` -- Updated background assertion (accept transparent, Craft theme compatibility).

## Key Decisions

### CSS specificity fix for table border-radius
The Tailwind prose theme (milkdown-theme-nord) has a `@media (min-width: 40rem)` rule that sets `border-radius: var(--radius-lg)` on `.milkdown-theme-nord.prose table`. This was beating our `border-radius: var(--thorg-table-border-radius)` rule due to source order at same specificity level. Fixed by adding `.milkdown` ancestor to our selectors, giving them higher specificity (3 classes vs 2 classes).

### Existing test updates
The `table-styling.spec.ts` and `transclusion-table-cell.spec.ts` tests had assertions that assumed non-Craft (card-style) themes. These were written before the Craft scholarly design was applied. Updated to be theme-agnostic without losing meaningful test coverage.

## Legacy Variables Preserved (unchanged)
These CSS variable lines in useApplyThemeVariables.ts are KEPT:
- `--thorg-editor-transclusion-border` from `borderColor`
- `--thorg-editor-transclusion-background` from `backgroundColor`
- `--thorg-editor-transclusion-header-background` from `headerBackground`
- `--thorg-editor-transclusion-card-bg` from `cardBackground`

These are consumed by wikiLink.css and mermaidDiagram.css. Future migration task needed.
