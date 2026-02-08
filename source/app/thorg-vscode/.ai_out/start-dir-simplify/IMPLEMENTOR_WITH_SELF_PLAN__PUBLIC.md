# Simplify Startup Workspace Gate Check

## Summary

Simplified the startup workspace gate check to only check the single directory where VSCode was opened (first workspace folder, index 0), rather than checking all workspace folders.

## Changes Made

### Phase 1: Gate Check Simplification

#### Code Changes (`workspaceGateCheck.ts`)

1. **Renamed `getStartDirectories()` to `getStartDirectory()`**
   - Changed return type from `string[]` to `string | undefined`
   - Now returns only the first workspace folder (index 0)
   - Returns `undefined` if no workspace folders exist

2. **Removed `getHighestWorkspacePath()` function**
   - No longer needed since we only check a single directory
   - Removed the "pick highest workspace" logic entirely

3. **Simplified `performWorkspaceGateCheck()`**
   - Now works with a single directory instead of iterating over multiple
   - Simplified control flow without the loop

4. **Updated type definitions**
   - `WorkspaceGateCheckPassed.startPaths` -> `startPath` (singular, `string`)
   - `WorkspaceGateCheckFailed.checkedDirectories` -> `checkedDirectory` (singular, `string | undefined`)

### Phase 2: POLS Fix (Types Alignment)

Fixed Principle of Least Surprise (POLS) violation where types used arrays (`startPaths: string[]`) but semantics were always single-path.

#### Changes in `thorg-core-ts/src/core/startup/FindWorkspaceResult.ts`
- `WorkspaceFoundResult.startPaths: string[]` -> `startPath: string`
- `WorkspaceNotFoundResult.startPaths: string[]` -> `startPath: string`
- Added documentation comments for the `startPath` field

#### Changes in `extension.ts`
- Removed array wrapping: `startPaths: [gateCheckResult.startPath]` -> `startPath: gateCheckResult.startPath`
- Types now consistently use singular naming

### User Messaging Review
The message in `showWorkspaceNotRecognizedMessage()` was reviewed:
- Current: "Starting directory is not recognized as a Thorg workspace. Thorg server will not start."
- **No change needed** - message already uses singular "directory" which correctly reflects single-path semantics

### Documentation Updates (`t.int.vsc.feature.startup.first-startup.md`)

- Updated description to clarify we check "the starting directory" not "starting files look upwards"
- Added note about multi-root workspace behavior (only first folder is checked)

## Files Modified

| File | Description |
|------|-------------|
| `src/vscode/startup/workspaceGateCheck.ts` | Simplified gate check to single directory |
| `src/extension.ts` | Updated to use new singular types/properties |
| `thorg-core-ts/src/core/startup/FindWorkspaceResult.ts` | Changed `startPaths: string[]` to `startPath: string` |
| `dendron_notes/thorg-vault/t.int.vsc.feature.startup.first-startup.md` | Updated documentation |

## Testing

- **Compilation**: `./compile.sh` passed successfully
- **Unit tests**: All vitest tests passed
- **Integration tests**: All vitest integ tests passed
- **VSCode tests**: Skipped (requires X display, environment limitation)

## Design Decisions

1. **POLS compliance**: Types now reflect actual semantics - single path uses singular `startPath: string`, not `startPaths: string[]`.

2. **Simple over complex**: Removed the `getHighestWorkspacePath()` function entirely rather than deprecating it, following KISS principle.

## Behavior Change

**Before**: Checked all workspace folders and picked the "highest" one (closest to filesystem root)

**After**: Checks only the first workspace folder (index 0)
- For single folder workspace: Same behavior
- For multi-root workspace: Only checks the first/top-level folder
