# Fix NoteUtil.test.ts Compilation Error

## Completed: Fix Note Interface Usage in Test

**What was done:**
- Fixed TypeScript compilation error in `getFilePathFromNote` test
- Changed test object from using `NotePreview` properties to correct `Note` properties:
  - Removed `parentIds: []` (not a property of `Note`)
  - Changed `truncatedMarkdown: 'content'` to `md: 'content'`
  - Added missing `anchorPoint: null` property

**Files modified:**
- `thorg-core-ts/src/core/thorgClient/util/NoteUtil.test.ts` (lines 105-113)

**Before:**
```typescript
const note: Note = {
  id: 'test-id',
  vault: vaultPath,
  name: 'my-note',
  parentIds: [],           // Wrong: NotePreview property
  truncatedMarkdown: 'content',  // Wrong: NotePreview property
  description: null,
  title: 'My Note',
};
```

**After:**
```typescript
const note: Note = {
  id: 'test-id',
  vault: vaultPath,
  name: 'my-note',
  md: 'content',           // Correct: Note property
  description: null,
  title: 'My Note',
  anchorPoint: null,       // Added: required Note property
};
```

**Tests:**
- `./compile.sh` - Passed (no TypeScript errors)
- `./single_vitest.sh NoteUtil.test.ts` - All 6 tests passed

**Notes:**
- The test was incorrectly using `NotePreview` interface properties when it should have been using `Note` interface properties
- Both interfaces share `id`, `vault`, `name`, `description`, `title` but differ in:
  - `Note` has: `md`, `anchorPoint`
  - `NotePreview` has: `parentIds`, `truncatedMarkdown`
