# Completed: Move ui-libs/thorg-wysiwyg-editor-ts to libs/ui/

## Phase 1: What was done
- Moved `ui-libs/thorg-wysiwyg-editor-ts` to `libs/ui/thorg-wysiwyg-editor-ts` using `git mv`
- Updated all config file references from `ui-libs/` to `libs/ui/`
- Removed the now-empty `ui-libs/` directory
- Verified compilation passes

### Phase 1 Files modified
- **package.json**: Updated lint script prefix path
- **.eslintrc.js**: Updated ignore pattern and TODO comment from `ui-libs` to `libs/ui`
- **build.gradle.kts**: Updated all 7 file path references (6 in outputDirs, 1 in sourceDirs)

## Phase 2: Fix broken relative paths (deeper nesting)

Moving from `ui-libs/` (2 levels deep) to `libs/ui/` (3 levels deep) broke `../../` references to sibling packages.

### Phase 2 Changes
- **libs/ui/thorg-wysiwyg-editor-ts/tsconfig.app.json**: `../../asgard-core-shared-ts` -> `../../../asgard-core-shared-ts`
- **libs/ui/thorg-wysiwyg-editor-ts/package.json**: `file:../../asgard-core-shared-ts` -> `file:../../../asgard-core-shared-ts`
- **libs/ui/thorg-wysiwyg-editor-ts/package-lock.json**: Regenerated via `npm install`, removed stale extraneous entry
- **dendron_notes/thorg-vault/t.m.repos.thorg-wysiwyg-editor-ts.md**: Updated 2 path references from `ui-libs/` to `libs/ui/`

### What did NOT need changing
Source code `../../` imports (e.g., `../../components/ThorgMarkdownEditor`, `../../types`) are internal to the editor project and remain correct.

## Verification
- `npm run test:run` from editor directory: 39 test files, 642 tests, all passed
- `./compile.sh` from thorg-vscode root: passed successfully
