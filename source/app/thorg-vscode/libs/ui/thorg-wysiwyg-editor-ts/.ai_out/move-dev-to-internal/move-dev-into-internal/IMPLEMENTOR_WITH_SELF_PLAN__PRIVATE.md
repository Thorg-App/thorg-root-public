# Move src/dev/ to src/internal/dev/ - Private Notes

## Task
Move `src/dev/` directory into `src/internal/dev/` and update all references.

## Plan
**Goal**: Move dev directory inside internal/ to align with external/internal directory boundary.

**Steps**:
1. [x] `git mv src/dev src/internal/dev`
2. [x] Update `src/App.tsx` import from `'./dev'` to `'./internal/dev'`
3. [x] Update relative imports in 3 moved files (`../external/` -> `../../external/`)
4. [x] Update 3 auto_load doc files referencing `src/dev/`
5. [x] Update 3 plan doc files referencing `src/dev/`
6. [x] Regenerate CLAUDE.md
7. [x] Verify build passes
8. [x] Verify all 642 tests pass

## State: COMPLETE
All steps done. Build and tests pass.
