# Phase 4 Review: StandardTransclusionView + buildTabNotes

## Summary

Phase 4 implements multi-note tabbed transclusion. The old three-state approach (`metadata`, `content`, `loopPath` as separate state variables + `loopDetected` as a top-level TransclusionState) is replaced by a single `tabNotes: readonly TabNote[]` state variable with per-note loop detection via the `TabNote` discriminated union. A new pure function `buildTabNotes` encapsulates the mapping from `TransclusionNote[]` to `TabNote[]`. A `TabContent` component is extracted for rendering individual tabs. CSS tab bar styles are added using existing editor variables.

**Tests**: 12/12 pass (buildTabNotes), 14/14 pass (loopDetection, no regression), 43/43 pass (DevWikiResolver, no regression), 41/41 pass (WikiLinkView, no regression).

**Overall Assessment: APPROVED** -- Implementation follows the Phase 4 plan precisely. Clean separation of concerns, correct React patterns, thorough test coverage.

---

## Checklist Verification

| Criteria | Status | Notes |
|----------|--------|-------|
| Plan adherence | PASS | All 7 plan steps implemented exactly |
| buildTabNotes is pure | PASS | No side effects, returns new array, delegates to `detectLoop` |
| TabNote discriminated union used in rendering | PASS | `TabContent` switches on `tabNote.kind` |
| `loopDetected` removed from TransclusionState | PASS | State is now `loading \| resolved \| notFound \| error` |
| Per-tab loop detection via TabNote.kind | PASS | Each note independently checked in `buildTabNotes` |
| Single-note: no tab bar | PASS | `isMultiNote` guard (`tabNotes.length > 1`) on tab bar rendering |
| Multi-note: tab bar shown | PASS | Tab bar between header and content, labeled with `vaultName` |
| Tab switching via activeTabIndex | PASS | Button onClick calls `setActiveTabIndex(index)` |
| `key` prop for forced remount | PASS | `key={tabNote.metadata.id}` on `NestedMilkdownEditor` |
| handleHeaderClick passes selectedNoteId | PASS | `selectedNoteId: activeTab.metadata.id` always |
| CSS uses existing variables | PASS | All variables verified against `editor-variables.css` |
| useEffect cleanup/cancellation | PASS | `cancelled` flag pattern, cleanup returns `() => { cancelled = true }` |
| activeTabIndex resets to 0 | PASS | Set inside useEffect on every re-resolution, with comment |
| Test coverage: 6 planned test cases | PASS | Actually 7 describe blocks, 12 tests total (exceeds plan) |
| BDD test style | PASS | GIVEN/WHEN/THEN pattern throughout |
| One assert per test | PASS | Each `it` block has a single logical assertion |

---

## CRITICAL Issues

None.

---

## SHOULD_FIX Issues

### SF-1: `key` prop on NestedMilkdownEditor is inside TabContent but not on TabContent itself

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/StandardTransclusionView.tsx`

**Lines 158-160 (caller) and 191-195 (TabContent):**

```tsx
// Caller (line 158-159):
{state === 'resolved' && activeTab && (
  <TabContent tabNote={activeTab} />
)}

// Inside TabContent (line 191-195):
<NestedMilkdownEditor
  key={tabNote.metadata.id}
  content={tabNote.content.rawMarkdownWithoutFrontmatter}
  noteId={tabNote.metadata.id}
/>
```

The `key` prop is on `NestedMilkdownEditor` inside `TabContent`, but `TabContent` itself has no `key`. When switching tabs, React reuses the same `TabContent` instance at the same position. The `key` on `NestedMilkdownEditor` correctly forces a remount of the editor, so the happy path works.

**However**, the `TransclusionErrorBoundary` wrapping the editor does NOT get remounted. If one tab triggers the error boundary (`hasError: true`), switching to another tab will **keep the error boundary in its errored state** because the boundary instance is reused. The user would see "Error rendering content" on all tabs after one tab errors.

**Fix:** Move the `key` prop up to `TabContent` at the call site:

```tsx
{state === 'resolved' && activeTab && (
  <TabContent key={activeTab.metadata.id} tabNote={activeTab} />
)}
```

This ensures both the error boundary and the nested editor are fully remounted on tab switch.

**Severity:** SHOULD_FIX -- edge case but causes a real bug when one tab errors and user switches to another.

### SF-2: `gap: 0` in `.standardTransclusionTabBar` is a no-op

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusion.css`

**Line 148:**

```css
gap: 0;
```

The default `gap` for flex containers is `normal` which resolves to 0 for flex. This declaration has no effect and should be removed (dead CSS).

**Severity:** SHOULD_FIX (trivial) -- dead code.

### SF-3: `border-bottom: 2px solid transparent` uses hardcoded `2px`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusion.css`

**Line 155:**

```css
border-bottom: 2px solid transparent;
```

This is a magic number. The header border on line 33 uses `var(--thorg-editor-border-width)` (which is `1px`). The tab underline is intentionally thicker as an active indicator, which is a reasonable design choice, but the `2px` should not be a magic number.

**Severity:** SHOULD_FIX (minor) -- per CLAUDE.md "No magic numbers. Use named constants." Either extract a CSS variable or add a comment explaining the intentional deviation from `--thorg-editor-border-width`.

---

## NICE_TO_HAVE Issues

### NTH-1: Test describe text slightly misleading for "deeper ancestor path"

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/buildTabNotes.test.ts`

**Lines 149-161:**

```typescript
describe('GIVEN a deeper ancestor path', () => {
  const ancestorPath = ['note-root', 'note-a', 'note-b'];

  it('WHEN note ID appears deeper in ancestor path THEN loopPath reflects full chain', () => {
    expect(result[0].loopPath).toBe('note-b -> note-b');
  });
});
```

The test name says "loopPath reflects full chain" but the assertion is `'note-b -> note-b'` (only the loop segment, not the full ancestor chain `note-root -> note-a -> note-b -> note-b`). This is correct behavior per `detectLoop` (it slices from the loop index), but the test name could be more precise: "loopPath reflects loop segment" or similar.

Not a bug -- just a naming clarity suggestion.

### NTH-2: Consider exhaustive switch in TabContent

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/StandardTransclusionView.tsx`

**Lines 174-198:**

`TabContent` uses an `if` check for the two-variant `TabNote` union:

```tsx
if (tabNote.kind === 'loopDetected') { ... }
return (...); // implicitly 'resolved'
```

An explicit `switch` with a `satisfies never` exhaustive check would be more defensive if future variants are added to `TabNote`. For a two-variant union this is acceptable as-is.

---

## Verdict

**APPROVED** with 3 SHOULD_FIX items.

| # | Severity | Issue | Blocking? |
|---|----------|-------|-----------|
| SF-1 | SHOULD_FIX | `key` should be on `TabContent` call site to reset error boundary on tab switch | No, but real edge-case bug |
| SF-2 | SHOULD_FIX | `gap: 0` is a no-op, remove dead CSS | No, trivial |
| SF-3 | SHOULD_FIX | `2px` magic number in tab underline | No, minor |

**SF-1 is the most important** -- it is a correctness issue that manifests when one tab triggers the error boundary and the user switches to another tab. The fix is a one-line change (add `key` to the `TabContent` call site).

SF-2 and SF-3 are cleanup items. All can be addressed before final merge.
