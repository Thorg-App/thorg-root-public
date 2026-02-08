## Completed: Windows Path Separator Bug Fix in NoteUtil.ts

**What was done:**
- Fixed Windows path separator bug where hardcoded forward slashes created mixed paths (e.g., `C:\Users\vault/note.md`)
- Updated `getFilePath()` to use `path.join()` for platform-appropriate path construction
- Updated `getFilePathFromNote()` to use `path.join()` for platform-appropriate path construction
- Added test coverage for `getFilePathFromNote()` method (previously untested)

**Files modified:**
- `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/util/NoteUtil.ts` - Added path import and fixed both methods
- `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/util/NoteUtil.test.ts` - Added test for `getFilePathFromNote()`

**Tests:**
- All 6 tests pass
- Existing test for `getFilePath` validates the fix
- New test for `getFilePathFromNote` ensures both methods are covered
- Tests use `TestPaths.join()` which wraps `path.join()`, ensuring platform-appropriate assertions

**Notes:**
- Using Node.js `path` module is appropriate since `thorg-core-ts` is a NodeJS-dependent library
- The existing `TestPaths` utility already uses `path.join()` internally, so test assertions work correctly on both Unix and Windows
