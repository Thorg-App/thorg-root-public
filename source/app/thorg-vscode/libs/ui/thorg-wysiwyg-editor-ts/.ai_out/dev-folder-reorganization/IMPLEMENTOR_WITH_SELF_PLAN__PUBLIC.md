# Completed: dev-folder-reorganization

## Summary
Moved development testing components from `src/components/dev/` to `src/dev/` to keep the `src/components/` directory focused on production-facing components only.

## What was done

- Moved all 6 files from `src/components/dev/` to `src/dev/`:
  - DevBootstrapApp.tsx
  - DevBootstrapApp.test.tsx
  - DevBootstrapApp.css
  - DevVSCEditorEmulator.tsx
  - DevVSCEditorEmulator.test.tsx
  - index.ts
- Updated import paths in affected files
- Updated documentation to reflect new location
- Regenerated CLAUDE.md

## Files modified

| File | Change |
|------|--------|
| `src/dev/*` | 6 files moved from `src/components/dev/` |
| `src/App.tsx` | Import path updated: `'./components/dev'` -> `'./dev'` |
| `src/dev/DevBootstrapApp.tsx` | Import path updated: `'../ThorgMarkdownEditor'` -> `'../components/ThorgMarkdownEditor'` |
| `ai_input/memory/auto_load/0_dev_workflow.md` | Documentation updated |
| `ai_input/memory/auto_load/0_project_overview.md` | Documentation updated |
| `ai_input/memory/auto_load/0_component_interface.md` | Documentation updated |
| `CLAUDE.md` | Regenerated |

## Tests

- All 23 tests pass
- Dev component tests (`DevBootstrapApp.test.tsx`, `DevVSCEditorEmulator.test.tsx`) work correctly in new location

## Notes

- Pre-existing TypeScript build error in `src/test/usecase/bracket-escaping.test.tsx` (unrelated to this change) - the file uses `import { UserEdit }` instead of `import type { UserEdit }` with `verbatimModuleSyntax` enabled
- Lint passes clean
- The `src/components/` directory now contains only production components (ThorgMarkdownEditor)
