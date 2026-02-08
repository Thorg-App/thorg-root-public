# Move src/dev/ to src/internal/dev/ - Summary

## What was done
Moved the `src/dev/` directory into `src/internal/dev/` to align with the external/internal directory boundary. Updated all code imports and documentation references.

## Files modified

### Code changes
- `src/internal/dev/` - 8 files moved from `src/dev/` via `git mv`
- `src/App.tsx` - Import updated from `'./dev'` to `'./internal/dev'`
- `src/internal/dev/DevBootstrapApp.tsx` - Two imports updated (`../external/` -> `../../external/`)
- `src/internal/dev/DevWikiResolver.ts` - Import updated (`../external/` -> `../../external/`)
- `src/internal/dev/DevWikiResolver.test.ts` - Import updated (`../external/` -> `../../external/`)

### Documentation changes
- `ai_input/memory/auto_load/0_dev_workflow.md` - `src/dev/` -> `src/internal/dev/`
- `ai_input/memory/auto_load/0_component_interface.md` - `src/dev/` -> `src/internal/dev/`
- `ai_input/memory/auto_load/0_project_overview.md` - `src/dev/` -> `src/internal/dev/`
- `plan/wiki-link/supporting/dev-wiki-resolver.md` - `src/dev/` -> `src/internal/dev/`
- `plan/wiki-link/tasks/done/0_dev-bootstrap-setup.md` - `src/dev/` -> `src/internal/dev/`
- `plan/wiki-link/wiki-link-high-level-plan.md` - `src/dev/` -> `src/internal/dev/`
- `CLAUDE.md` - Regenerated from updated auto_load files

## Verification
- Build: PASS (`tsc -b && vite build`)
- Tests: 39 test files, 642 tests - ALL PASS
