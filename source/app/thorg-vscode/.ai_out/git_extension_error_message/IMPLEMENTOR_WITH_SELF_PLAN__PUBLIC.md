# Git Extension Error Message - Implementation Summary

## What Was Done

1. **Improved the error message** in `ExtensionMissingError.createForGitExtension()` to include actionable instructions on how to enable the Git extension.

2. **Fixed the DRY violation** by removing dead code that duplicated the same message.

## Files Modified

### Modified
- **`src/vscode/util/git/exception/ExtensionMissingError.ts`** (lines 30-48)
  - Updated `createForGitExtension()` with improved user message containing:
    - Clear explanation of the problem
    - Step-by-step instructions to enable the Git extension
    - Alternative method using Command Palette

### Removed Dead Code
- **`thorg-core-ts/src/core/userIO/UserMessageFactory.ts`**
  - Removed unused `cannotDetermineGitModifiedFilesGitExtensionNoAvailable()` method

- **`thorg-core-ts/src/core/userIO/UserNotifierL1.ts`**
  - Removed unused `cannotDetermineGitModifiedFilesGitExtensionNoAvailable()` method

## Decisions and Trade-offs

### Why Remove the Factory Methods Instead of Using Them?

Investigation revealed that:
1. The `ExtensionMissingError.createForGitExtension()` is the **only** path that actually gets called
2. The factory methods in `UserMessageFactory` and `UserNotifierL1` were **never called** from anywhere in the codebase
3. The error flow goes: `VSCodeGitUtilImpl` throws -> `ErrorProcessor` catches -> shows `e.userMessage`

Since the factory methods were dead code, removing them was the cleaner solution rather than wiring them up.

### Message Format

The improved message is structured as:
```
Cannot determine which files are modified because the Git extension is not available.

To enable the Git extension:
1. Open View -> Extensions (or press Ctrl+Shift+X / Cmd+Shift+X)
2. Search for "@builtin git"
3. Find "Git" and click "Enable"

Alternatively, use Command Palette (Ctrl+Shift+P / Cmd+Shift+P) and run "Extensions: Enable Extension", then search for "Git".
```

This provides:
- The original problem statement for context
- Two methods to fix the issue (GUI and Command Palette)
- Cross-platform keyboard shortcuts (both Windows/Linux and Mac)

## Verification

- `./compile.sh` ran successfully with no errors
