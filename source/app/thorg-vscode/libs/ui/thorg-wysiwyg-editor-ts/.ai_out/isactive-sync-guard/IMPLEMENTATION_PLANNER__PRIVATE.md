# Implementation Notes: isActive Sync Guard (Private)

## Analysis Notes

### Current State Analysis

The current DevBootstrapApp has **no sync guards** - both directions sync unconditionally:

```typescript
// Current: No guards
const handleVSCChange = useCallback((newMarkdown: string) => {
  setMarkdown(newMarkdown); // Always syncs
}, []);

const handleWysiwygEdit = useCallback((edit: UserEdit) => {
  setMarkdown(edit.outMarkdown); // Always syncs
}, []);
```

This currently "works" because ThorgMarkdownEditor has its own `isProgrammaticUpdate` ref that prevents `onUserEdit` from firing when `inMarkdown` prop changes. However, this doesn't demonstrate the production pattern.

### Why Focus-Based Over Timestamp-Based

The reference VSCode extension uses `_panel.active` (focus state) rather than timestamps. Reasons:
1. Simpler mental model
2. No need for clock synchronization
3. Deterministic behavior based on user intent
4. Direct mapping to "who is currently editing"

Timestamp-based deduplication would be an additional layer on top, not a replacement.

### Edge Cases to Consider

1. **Tab key navigation**: Focus can rapidly switch between elements. The onFocus handler should be on the container, not individual elements, using event bubbling.

2. **Click outside both editors**: Focus goes to body/document. `activePanel` becomes `null`. Decided: allow syncs in both directions when null (matches VSCode behavior).

3. **Focus on Milkdown contenteditable**: Milkdown uses ProseMirror which creates a contenteditable div. Focus events bubble up, so container `onFocus` should work.

4. **React 19 considerations**: No known issues with focus event handling.

### Testing Considerations

For unit tests, need to simulate focus events. React Testing Library's `fireEvent.focus()` should work. May need to use `focusIn` for bubbling.

The `useCallback` dependencies will include `activePanel`, meaning callbacks are recreated when focus changes. This is intentional and correct.

### Document Structure Decision

For external documentation, decided on single comprehensive document rather than multiple small files:
- `doc/external/synchronization-guide.md`

Rationale: The library has one main component with one integration pattern. No need to fragment documentation.

## Implementation Sequence Preference

Recommended order:
1. Part 1 (Sync Guard) first - core feature
2. Part 2 (External Doc) - can reference implemented behavior
3. Part 3 (CLAUDE.md) - final updates after everything is in place

## Files to Modify

| File | Type | Changes |
|------|------|---------|
| `src/components/dev/DevBootstrapApp.tsx` | Modify | Add state, guards, focus handlers |
| `src/components/dev/DevVSCEditorEmulator.tsx` | Minor modify | Add optional onFocus prop (or handle at container level) |
| `src/components/dev/DevBootstrapApp.css` | Modify | Add active panel visual indicator |
| `src/components/dev/DevBootstrapApp.test.tsx` | Create | New test file |
| `doc/external/synchronization-guide.md` | Create | New consumer documentation |
| `CLAUDE.md` | Modify | Add sections |

## Alternative Approaches Rejected

1. **useRef instead of useState for activePanel**: Considered for avoiding re-renders, but useState is cleaner and re-renders are minimal.

2. **Global document focus listener**: More complex, would need to track if focus is within app at all.

3. **Two-way binding library**: Over-engineering for this use case.

## Commit Strategy

Suggest multiple commits:
1. "Add focus-based sync guard to DevBootstrapApp"
2. "Add external synchronization documentation"
3. "Update CLAUDE.md with dev bootstrap and doc hierarchy sections"
