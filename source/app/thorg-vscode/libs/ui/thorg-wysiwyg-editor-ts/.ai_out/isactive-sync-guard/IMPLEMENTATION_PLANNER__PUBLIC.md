# Implementation Plan: isActive Sync Guard

## Summary

Implement a focus-based sync guard in DevBootstrapApp to prevent feedback loops during bidirectional editing. This mirrors the `_panel.active` pattern used in the reference VSCode extension. Additionally, create external documentation for library consumers and update CLAUDE.md with dev bootstrap usage and documentation hierarchy.

## Approach

The chosen approach uses **focus state tracking** as the sole mechanism for loop prevention, matching the proven pattern from the VSCode extension:

- Track which editor panel has focus (`'vscode' | 'wysiwyg' | null`)
- When VSCode emulator is focused: allow VSCode->WYSIWYG sync, block WYSIWYG->VSCode sync
- When WYSIWYG is focused: allow WYSIWYG->VSCode sync, block VSCode->WYSIWYG sync

**Alternatives considered:**
1. **Timestamp-based deduplication**: More complex, requires tracking last edit times on both sides
2. **Flag-based locking**: Error-prone, requires careful state management
3. **No guard (current state)**: Works due to ThorgMarkdownEditor's `isProgrammaticUpdate` ref, but doesn't demonstrate production pattern

**Rationale**: Focus-based approach is simple, proven, and directly maps to how the actual VSCode integration will work.

---

## Implementation Steps

### Part 1: isActive Sync Guard (DevBootstrapApp)

#### Step 1.1: Add focus state tracking to DevBootstrapApp
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx`

- Add state: `const [activePanel, setActivePanel] = useState<'vscode' | 'wysiwyg' | null>(null)`
- This tracks which panel currently has user focus

#### Step 1.2: Add focus tracking props to DevVSCEditorEmulator
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevVSCEditorEmulator.tsx`

- Add prop: `onFocus?: () => void`
- Attach `onFocus` handler to textarea

#### Step 1.3: Add focus wrapper for ThorgMarkdownEditor
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx`

- Wrap WYSIWYG container with a div that has `onFocus` handler (using event bubbling)
- This captures focus when any element inside ThorgMarkdownEditor receives focus

#### Step 1.4: Implement sync guards in DevBootstrapApp
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx`

Modify handlers to apply guards:

```typescript
// VSCode -> WYSIWYG: only sync when VSCode is focused
const handleVSCChange = useCallback((newMarkdown: string) => {
  if (activePanel !== 'vscode') return; // Guard: block if WYSIWYG is focused
  setMarkdown(newMarkdown);
}, [activePanel]);

// WYSIWYG -> VSCode: only sync when WYSIWYG is focused
const handleWysiwygEdit = useCallback((edit: UserEdit) => {
  if (activePanel !== 'wysiwyg') return; // Guard: block if VSCode is focused
  setMarkdown(edit.outMarkdown);
}, [activePanel]);
```

#### Step 1.5: Add visual focus indicator (optional but recommended)
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.css`

- Add visual indicator showing which panel is "active" (e.g., border highlight)
- Helps developers understand sync behavior during testing

#### Step 1.6: Add status indicator to header
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.tsx`

- Display current active panel in header for debugging clarity

---

### Part 2: External Documentation

#### Step 2.1: Create synchronization expectations document
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/doc/external/synchronization-guide.md`

Document structure:
```markdown
# ThorgMarkdownEditor Synchronization Guide

## Overview
- Editor is a controlled component
- Bidirectional sync pattern

## Interface Contract
- `inMarkdown` prop behavior
- `onUserEdit` callback behavior
- `timestampMillis` usage

## Integration Patterns
- VSCode webview integration
- Focus-based sync guard pattern
- Preventing feedback loops

## Best Practices
- Source of truth management
- Handling concurrent edits
- Error handling recommendations
```

---

### Part 3: CLAUDE.md Updates

#### Step 3.1: Add Dev Bootstrap section
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/CLAUDE.md`

Add section documenting:
- How to run dev bootstrap (`npm run dev`)
- What DevBootstrapApp demonstrates
- How to use it for testing sync behavior

#### Step 3.2: Add Documentation Hierarchy section
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/CLAUDE.md`

Add section explaining:
- `doc/external/` - Consumer-facing documentation
- `doc/internal/` - Implementation details, design decisions

---

## Dependencies & Sequencing

```
Part 1 (Steps 1.1-1.6): Can be done as one unit
    ├── Step 1.1 (state) -> Step 1.4 (guards) [sequential]
    ├── Step 1.2 (VSC focus) -> Step 1.4 [sequential]
    ├── Step 1.3 (WYSIWYG focus) -> Step 1.4 [sequential]
    └── Step 1.5-1.6 (visual) [after 1.4]

Part 2 (Step 2.1): Independent of Part 1

Part 3 (Steps 3.1-3.2): Should be done after Parts 1 & 2 are complete
```

**Parallelization opportunity:** Parts 1 and 2 can be done in parallel.

---

## Testing Strategy

### Unit Tests
**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/dev/DevBootstrapApp.test.tsx`

Test cases:
1. `GIVEN VSCode panel focused WHEN VSCode changes THEN markdown updates`
2. `GIVEN VSCode panel focused WHEN WYSIWYG emits edit THEN markdown does NOT update`
3. `GIVEN WYSIWYG panel focused WHEN WYSIWYG emits edit THEN markdown updates`
4. `GIVEN WYSIWYG panel focused WHEN VSCode changes THEN markdown does NOT update`
5. `GIVEN no panel focused WHEN either side changes THEN behavior is defined (decide: block both or allow both)`

### Visual Testing (Playwright)
Manual verification recommended:
1. Focus VSCode textarea, type - verify WYSIWYG updates
2. Focus WYSIWYG editor, type - verify VSCode updates
3. Rapid switching focus - verify no feedback loops

---

## Documentation Updates

| File | Change |
|------|--------|
| `CLAUDE.md` | Add Dev Bootstrap section, Documentation Hierarchy section |
| `doc/external/synchronization-guide.md` | New file - consumer documentation |

---

## Open Questions

1. **Behavior when no panel is focused:** Should we block all syncs or allow all?
   - **Recommendation:** Allow syncs when unfocused (matches VSCode behavior where document changes always sync to webview when webview inactive)

2. **Should focus tracking be debounced?** Focus can change rapidly during tab navigation.
   - **Recommendation:** No debounce needed - focus state is checked at sync time, not tracked continuously

3. **Should the sync guard be optional via prop?** For testing without guards.
   - **Recommendation:** Not for initial implementation (KISS). Can add later if needed.

---

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Focus events not firing for contenteditable | Medium | Medium | Test thoroughly with Milkdown; use `focusin` event bubbling if needed |
| Test flakiness due to focus timing | Medium | Low | Use proper async utilities (`waitFor`), avoid arbitrary delays |
| Over-engineering: making guards configurable | Low | Medium | Stick to simple implementation; resist premature abstraction |

---

## Implementation Checklist

- [ ] Step 1.1: Add activePanel state
- [ ] Step 1.2: Add onFocus to DevVSCEditorEmulator
- [ ] Step 1.3: Add focus wrapper for WYSIWYG
- [ ] Step 1.4: Implement sync guards
- [ ] Step 1.5: Add visual focus indicator (CSS)
- [ ] Step 1.6: Add status indicator to header
- [ ] Step 2.1: Create synchronization-guide.md
- [ ] Step 3.1: Update CLAUDE.md with Dev Bootstrap section
- [ ] Step 3.2: Update CLAUDE.md with Documentation Hierarchy section
- [ ] Write unit tests for sync guards
- [ ] Manual visual testing with Playwright

---

## Code Snippets

### DevBootstrapApp.tsx - Final Shape (Conceptual)

```typescript
export function DevBootstrapApp() {
  const [markdown, setMarkdown] = useState(DEFAULT_MARKDOWN);
  const [activePanel, setActivePanel] = useState<'vscode' | 'wysiwyg' | null>(null);

  const handleVSCChange = useCallback((newMarkdown: string) => {
    // Guard: only sync when VSCode is focused (or no focus)
    if (activePanel === 'wysiwyg') return;
    setMarkdown(newMarkdown);
  }, [activePanel]);

  const handleWysiwygEdit = useCallback((edit: UserEdit) => {
    // Guard: only sync when WYSIWYG is focused
    if (activePanel !== 'wysiwyg') return;
    setMarkdown(edit.outMarkdown);
  }, [activePanel]);

  return (
    <div className="dev-bootstrap-app">
      <header>
        <h1>Dev Bootstrap App</h1>
        <span>Active: {activePanel ?? 'none'}</span>
      </header>

      <main>
        <section onFocus={() => setActivePanel('vscode')}>
          <DevVSCEditorEmulator
            markdown={markdown}
            onMarkdownChange={handleVSCChange}
          />
        </section>

        <section onFocus={() => setActivePanel('wysiwyg')}>
          <ThorgMarkdownEditor
            inMarkdown={markdown}
            onUserEdit={handleWysiwygEdit}
          />
        </section>
      </main>
    </div>
  );
}
```

### Guard Pattern Summary

| Active Panel | VSCode Change | WYSIWYG Edit |
|--------------|---------------|--------------|
| `'vscode'`   | SYNC          | BLOCK        |
| `'wysiwyg'`  | BLOCK         | SYNC         |
| `null`       | SYNC          | SYNC         |
