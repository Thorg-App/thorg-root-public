# Move ui-libs/thorg-wysiwyg-editor-ts to libs/ui/thorg-wysiwyg-editor-ts

## Phase 1 Plan - COMPLETED

**Goal**: Move the directory preserving git history and update all references.

**Steps**:
- [x] 1. `git mv ui-libs/thorg-wysiwyg-editor-ts libs/ui/thorg-wysiwyg-editor-ts`
- [x] 2. Update `package.json` lint command (line 567)
- [x] 3. Update `.eslintrc.js` ignore pattern + comment (lines 113-114)
- [x] 4. Update `build.gradle.kts` file references (lines 34-39, 51)
- [x] 5. Remove empty `ui-libs/` directory
- [x] 6. Run `./compile.sh` to verify - PASSED

**Files modified**: package.json, .eslintrc.js, build.gradle.kts
**Not modified**: .dnc.md files (transient agent output), .ai_out files inside the editor

## Phase 2 Plan - COMPLETED

**Goal**: Fix broken relative paths inside the moved editor directory (now one level deeper).

**Steps**:
- [x] 1. Fix `tsconfig.app.json` reference: `../../asgard-core-shared-ts` -> `../../../asgard-core-shared-ts`
- [x] 2. Fix `package.json` dependency: `file:../../asgard-core-shared-ts` -> `file:../../../asgard-core-shared-ts`
- [x] 3. Regenerate `package-lock.json` via `npm install` + remove stale extraneous entry
- [x] 4. Search all files for other broken `../../` paths (only config files needed fixing; source `../../` are internal imports)
- [x] 5. Update dendron note `t.m.repos.thorg-wysiwyg-editor-ts.md` (2 references updated)
- [x] 6. Run `npm run test:run` from editor dir - PASSED (39 files, 642 tests)
- [x] 7. Run `./compile.sh` from thorg-vscode root - PASSED

**Files modified**:
- `libs/ui/thorg-wysiwyg-editor-ts/tsconfig.app.json`
- `libs/ui/thorg-wysiwyg-editor-ts/package.json`
- `libs/ui/thorg-wysiwyg-editor-ts/package-lock.json`
- `dendron_notes/thorg-vault/t.m.repos.thorg-wysiwyg-editor-ts.md`
