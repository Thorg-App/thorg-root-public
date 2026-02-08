## Plan

**Goal**: Fix Windows path separator bug in NoteUtil.ts by using path.join()

**Steps**:
1. [x] Read NoteUtil.ts and NoteUtil.test.ts
2. [x] Add `import * as path from 'path';` to NoteUtil.ts
3. [x] Fix `getFilePath` to use `path.join()`
4. [x] Fix `getFilePathFromNote` to use `path.join()`
5. [x] Add test for `getFilePathFromNote` following BDD style
6. [x] Run tests to confirm fix
7. [x] Write PUBLIC.md summary

**Files touched**:
- thorg-core-ts/src/core/thorgClient/util/NoteUtil.ts
- thorg-core-ts/src/core/thorgClient/util/NoteUtil.test.ts

**Current state**: COMPLETED - All tests pass (6/6)
