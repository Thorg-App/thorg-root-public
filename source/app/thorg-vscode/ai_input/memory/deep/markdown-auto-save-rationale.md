---
desc: "Why auto-save for markdown files: Kotlin server modifies files during refactoring"
---

## Markdown Auto-Save Rationale

### Problem
Thorg's Kotlin server performs multi-file refactoring operations (e.g., renaming notes, updating links) that modify `.md` files on disk. When VSCode has these files open, there's potential for conflict between:
- VSCode's in-memory buffer (unsaved changes)
- Server's file modifications on disk

### Current Solution
Extension contributes `configurationDefaults` setting auto-save for markdown files:
- `files.autoSave`: `"onFocusChange"`

This saves when the editor loses focus or when the user stops typing (debounced), reducing conflicts.

**Why `onFocusChange` vs `afterDelay`**: Using `afterDelay` with short delays caused flickering - thorg-server updates the `updated` field when it sees a change, which triggers re-rendering. See [Updated and Flickering](thorg://notes/vant4lpp0gpk1yob8yblaz2).

### Potential Future Issue
If auto-save proves insufficient (e.g., timing conflicts, user disables auto-save), VSCode's buffer may become stale after server modifications.

### Potential Future Fix
Implement a notification mechanism from Kotlin server to VSCode extension:
1. Server notifies extension which files were modified
2. Extension triggers VSCode to reload those files from disk
3. Uses VSCode's `workspace.fs` or `commands.executeCommand('workbench.action.files.revert')` APIs

**Do NOT implement this notification mechanism preemptively** - only if auto-save causes actual sync issues.
