# Private Plan: dev-folder-reorganization

## Task Understanding
Move `/src/components/dev/` to `/src/dev/` to separate dev/test bootstrap code from production components.

## Codebase Recon
- Files to move: 6 files in `src/components/dev/`
  - DevBootstrapApp.tsx
  - DevBootstrapApp.test.tsx
  - DevBootstrapApp.css
  - DevVSCEditorEmulator.tsx
  - DevVSCEditorEmulator.test.tsx
  - index.ts

- Import updates needed:
  1. `src/App.tsx` - imports from `'./components/dev'`
  2. `src/components/dev/DevBootstrapApp.tsx` - imports `ThorgMarkdownEditor` from `'../ThorgMarkdownEditor'` (needs update to `'../components/ThorgMarkdownEditor'`)

- Documentation updates needed:
  1. `ai_input/memory/auto_load/0_dev_workflow.md` - mentions `src/components/dev/`
  2. `ai_input/memory/auto_load/0_project_overview.md` - mentions `src/components/dev/`
  3. `ai_input/memory/auto_load/0_component_interface.md` - mentions `src/components/dev/DevBootstrapApp.tsx`

## Plan

**Goal**: Move dev components from `src/components/dev/` to `src/dev/`

**Steps**:
1. [x] Create `src/dev/` directory
2. [x] Move all 6 files from `src/components/dev/` to `src/dev/`
3. [x] Update `src/dev/DevBootstrapApp.tsx` import path (ThorgMarkdownEditor)
4. [x] Update `src/App.tsx` import path
5. [x] Update documentation files
6. [x] Run `npm run build` and `npm run lint` to verify
7. [x] Run `npm run test:run` to verify tests pass
8. [x] Regenerate CLAUDE.md via `./regenerate_claude.sh`

**Files touched**:
- src/dev/* (6 files - moved)
- src/App.tsx (import path update)
- ai_input/memory/auto_load/0_dev_workflow.md
- ai_input/memory/auto_load/0_project_overview.md
- ai_input/memory/auto_load/0_component_interface.md
- CLAUDE.md (regenerated)

## Progress
- All steps completed successfully
