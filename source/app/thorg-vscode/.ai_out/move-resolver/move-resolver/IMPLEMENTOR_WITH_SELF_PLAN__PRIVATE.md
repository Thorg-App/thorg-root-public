# Implementation Plan: Move wiki-link-types.ts to thorg-core-data-only-ts

## Status: COMPLETED

## Goal
Move pure data types from `thorg-wysiwyg-editor-ts/src/external/wiki-link-types.ts` to `thorg-core-data-only-ts` for better layering.

## Steps

- [x] 1. Create directory: `libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/`
- [x] 2. Create `wiki-link-types.ts` with the types
- [x] 3. Create `index.ts` barrel file
- [x] 4. Update `src/data/index.ts` to export from `./wiki-link`
- [x] 5. Verify thorg-wysiwyg-editor-ts already depends on @thorg/core-data-only (confirmed line 24)
- [x] 6. Update external/index.ts to re-export from thorg-core-data-only-ts
- [x] 7. Update all internal imports in thorg-wysiwyg-editor-ts
- [x] 8. Delete the original file
- [x] 9. Run compile.sh - PASSED
- [x] 10. Run thorg-wysiwyg-editor-ts tests - PASSED (641 tests)

## Notes
- thorg-wysiwyg-editor-ts already had `@thorg/core-data-only` in dependencies (line 24 of package.json)
- Followed existing pattern in thorg-core-data-only-ts (see note/ directory structure)
- The overall npm test had pre-existing failures in thorg-presentation unrelated to this change (missing thorg_thorg-ui-test-tools import)
