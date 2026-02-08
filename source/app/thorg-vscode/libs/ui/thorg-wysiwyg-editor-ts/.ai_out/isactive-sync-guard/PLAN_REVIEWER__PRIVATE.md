# Plan Review - Internal Notes

## Files Reviewed

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/.ai_out/isactive-sync-guard/IMPLEMENTATION_PLANNER__PUBLIC.md` - The plan
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/doc/internal/fork-editor/bi-directional-sync-vscode-markdown-editor.md` - Reference pattern
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx` - Current implementation
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevVSCEditorEmulator.tsx` - VSC emulator
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx` - Main editor component
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.test.tsx` - Existing tests

## Key Observations

### ThorgMarkdownEditor Already Has Loop Prevention

The most important finding is that `ThorgMarkdownEditor.tsx` already implements its own loop prevention:

```typescript
// Line 31
const isProgrammaticUpdate = useRef(false);

// Lines 42-44 - Guards against emitting during programmatic updates
if (isProgrammaticUpdate.current) {
  return;
}

// Lines 68-70 - Marks updates as programmatic
isProgrammaticUpdate.current = true;
editor.action(replaceAll(inMarkdown));
isProgrammaticUpdate.current = false;
```

This means `DevBootstrapApp` currently works without explicit focus guards because:
1. When VSCode emulator changes -> `setMarkdown` updates state -> `inMarkdown` prop changes -> ThorgMarkdownEditor updates internally with `isProgrammaticUpdate=true` -> `onUserEdit` is NOT called -> no loop
2. When WYSIWYG changes -> `onUserEdit` fires -> `setMarkdown` updates state -> VSCode textarea re-renders with new value -> no callback triggers

So the sync guards in the plan are for **demonstration purposes**, not fixing a real bug.

### Guard Logic Discrepancy

Step 1.4:
```typescript
const handleVSCChange = useCallback((newMarkdown: string) => {
  if (activePanel !== 'vscode') return; // Guard: block if WYSIWYG is focused
  setMarkdown(newMarkdown);
}, [activePanel]);
```

Final Shape:
```typescript
const handleVSCChange = useCallback((newMarkdown: string) => {
  // Guard: only sync when VSCode is focused (or no focus)
  if (activePanel === 'wysiwyg') return;
  setMarkdown(newMarkdown);
}, [activePanel]);
```

These are different!
- First version: blocks when `activePanel !== 'vscode'` (blocks `null` and `'wysiwyg'`)
- Second version: blocks only when `activePanel === 'wysiwyg'` (allows `null` and `'vscode'`)

The second version is correct per the reference pattern and the Guard Pattern Summary table.

### Directory Structure

- `doc/external/` exists but is empty
- `doc/internal/fork-editor/` contains reference docs
- Existing tests use basic render + waitFor patterns

### CSS Files

Need to verify where `.dev-vsc-editor*` classes are defined. The emulator component imports no CSS directly - likely in `DevBootstrapApp.css` or a parent CSS file.

## Risk Assessment

| Risk | My Assessment |
|------|---------------|
| Focus events not firing | Medium - Milkdown uses contenteditable, focus bubbling should work but needs testing |
| Over-engineering | Low - plan is fairly minimal |
| Scope creep | Low - plan stays focused |
| Test brittleness | Medium - tests currently rely on text content |

## Questions for Planner

1. Why add onFocus prop to DevVSCEditorEmulator when section wrapper achieves the same?
2. Is Step 1.6 (header status) really needed if we have CSS indicator?
3. Should we add automated Playwright test or is manual sufficient?

## Verdict Rationale

Approved with minor revisions because:
- Core approach is sound and matches reference pattern
- Implementation steps are clear and achievable
- Issues identified are minor and easily fixable
- No fundamental design problems

Not a full approval because:
- Guard logic inconsistency could cause bugs if implemented as-is
- Motivation needs clarification to avoid confusion
- Some simplifications would improve the plan
