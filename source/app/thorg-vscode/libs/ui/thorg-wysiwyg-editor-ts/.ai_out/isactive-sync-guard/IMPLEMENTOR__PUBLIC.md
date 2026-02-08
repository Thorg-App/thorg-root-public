# IMPLEMENTOR Public Notes: isActive Sync Guard

## Summary

Successfully implemented focus-based sync guards in DevBootstrapApp to demonstrate the production VSCode integration pattern (based on `_panel.active` reference pattern).

## Changes Made

### 1. DevBootstrapApp.tsx

- Added `ActivePanel` type (`'vscode' | 'wysiwyg' | null`) - exported for testing
- Added `activePanel` state to track which panel has user focus
- Added `onFocus` handlers to section wrappers (event bubbling captures all child focus)
- Implemented sync guards:
  - **VSCode handler**: `if (activePanel === 'wysiwyg') return;` - blocks when WYSIWYG focused, allows when vscode or null
  - **WYSIWYG handler**: `if (activePanel !== 'wysiwyg') return;` - only syncs when WYSIWYG explicitly focused
- Added dynamic `--active` class to focused panel sections

### 2. DevBootstrapApp.css

- Added `border-radius` and `transition` to `.dev-bootstrap-app__panel`
- Added `.dev-bootstrap-app__panel--active` class with cyan `box-shadow` indicator (#88c0d0)

### 3. DevBootstrapApp.test.tsx

New test suite "Sync Guard Behavior" with 6 tests:
1. VSCode focused + VSCode changes = markdown updates
2. VSCode focused = active class applied
3. WYSIWYG focused = active class applied
4. WYSIWYG focused + VSCode changes = blocked (no update)
5. No focus (null) + VSCode changes = allowed (syncs)
6. Focus switching = active class moves correctly

## Guard Logic Summary

| Active Panel | VSCode Change | WYSIWYG Edit |
|--------------|---------------|--------------|
| `'vscode'`   | SYNC          | BLOCK        |
| `'wysiwyg'`  | BLOCK         | SYNC         |
| `null`       | SYNC          | BLOCK        |

## Key Decisions

1. **Used section wrappers for focus tracking** - Per reviewer feedback, skipped adding `onFocus` prop to DevVSCEditorEmulator. Event bubbling on sections captures all focus events.

2. **CSS indicator only** - Per reviewer feedback, skipped header text indicator (Step 1.6). Visual box-shadow is sufficient.

3. **Asymmetric null behavior** - When no panel is focused:
   - VSCode changes ARE synced (document source can always push)
   - WYSIWYG edits ARE blocked (user must explicitly focus)

   This matches the reference VSCode pattern where external document changes always propagate.

## Files Modified

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.css`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.test.tsx`

## Test Results

All 19 tests pass:
- 5 existing tests continue to pass
- 6 new sync guard tests pass
- Build and lint pass without issues
