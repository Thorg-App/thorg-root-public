# Git Extension Error Message - Implementation Plan

## Task Understanding
Improve the error message when the Git extension is not available in VSCode to include actionable instructions on how to fix it.

## Codebase Recon

### Key Findings
1. **DRY Violation Identified**: The message exists in TWO places:
   - `UserMessageFactory.cannotDetermineGitModifiedFilesGitExtensionNoAvailable()` - **DEAD CODE**
   - `UserNotifierL1.cannotDetermineGitModifiedFilesGitExtensionNoAvailable()` - **DEAD CODE** (calls the above)
   - `ExtensionMissingError.createForGitExtension()` - **ACTUALLY USED**

2. **Actual Code Flow**:
   - `VSCodeGitUtilImpl.getModifiedFiles()` throws `ExtensionMissingError.createForGitExtension()`
   - `ErrorProcessor.processError()` catches `ExtensionMissingError` and shows `e.userMessage`
   - The factory methods in `UserMessageFactory` and `UserNotifierL1` are **never called**

3. **Extension ID**: `vscode.git` (built-in extension)

## Plan

**Goal**: Improve the Git extension missing error message and remove dead code.

**Steps**:
1. [x] Create private context file
2. [ ] Update `ExtensionMissingError.createForGitExtension()` with improved message including:
   - Clear explanation of the problem
   - Step-by-step instructions to enable the Git extension
3. [ ] Remove dead code:
   - `UserMessageFactory.cannotDetermineGitModifiedFilesGitExtensionNoAvailable()`
   - `UserNotifierL1.cannotDetermineGitModifiedFilesGitExtensionNoAvailable()`
4. [ ] Run `./compile.sh` to verify
5. [ ] Write public context file

**Files to modify**:
- `src/vscode/util/git/exception/ExtensionMissingError.ts` - Update message
- `thorg-core-ts/src/core/userIO/UserMessageFactory.ts` - Remove dead method
- `thorg-core-ts/src/core/userIO/UserNotifierL1.ts` - Remove dead method

## Improved Message Draft

```
Cannot determine which files are modified because the Git extension is not available.

To enable the Git extension:
1. Open View -> Extensions (or press Ctrl+Shift+X / Cmd+Shift+X)
2. Search for "@builtin git"
3. Find "Git" and click "Enable"

Alternatively, use Command Palette (Ctrl+Shift+P / Cmd+Shift+P) and run "Extensions: Enable Extension", then search for "Git".
```
