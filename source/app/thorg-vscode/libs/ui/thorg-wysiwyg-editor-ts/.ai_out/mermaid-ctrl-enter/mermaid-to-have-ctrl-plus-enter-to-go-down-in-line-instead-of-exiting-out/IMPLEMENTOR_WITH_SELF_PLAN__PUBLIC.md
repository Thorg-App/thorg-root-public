# Completed: CTRL+Enter Newline in Mermaid Editor

## What was done

- Fixed the mermaid diagram code editor keyboard handling so that CTRL+ENTER (and CMD+ENTER on Mac) inserts a newline instead of exiting edit mode
- Previously, only SHIFT+ENTER would insert a newline; now both SHIFT+ENTER and CTRL+ENTER insert newlines
- Plain ENTER continues to save and exit edit mode as before

## Files modified

1. **`/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/plugins/mermaid/MermaidDiagramView.tsx`**
   - Updated `handleKeyDown` function to check for `!e.ctrlKey && !e.metaKey` in addition to `!e.shiftKey`
   - Updated JSDoc comment to reflect new behavior

2. **`/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/plugins/mermaid/MermaidDiagramView.test.tsx`**
   - Refactored keyboard handler tests to use a `KeyModifiers` interface
   - Added tests for CTRL+ENTER and META+ENTER behavior

3. **`/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/plugins/mermaid/CLAUDE.md`**
   - Updated User Interaction table to document the new CTRL+ENTER behavior

## Code change

```typescript
// Before:
if (e.key === 'Enter' && !e.shiftKey) {
  e.preventDefault();
  saveCode();
}

// After:
if (e.key === 'Enter' && !e.shiftKey && !e.ctrlKey && !e.metaKey) {
  e.preventDefault();
  saveCode();
}
```

## Tests

- All 378 tests pass
- New tests added:
  - `WHEN Enter is pressed with ctrl THEN should not save (allows newline)`
  - `WHEN Enter is pressed with meta THEN should not save (allows newline)`

## Visual verification

Verified using Playwright:
1. CTRL+ENTER - stays in edit mode (inserts newline)
2. ENTER - exits edit mode (saves)
3. SHIFT+ENTER - stays in edit mode (inserts newline)

## Notes

- The fix also handles CMD+ENTER on Mac via `e.metaKey` check
- This is a simple, focused fix with minimal code change
