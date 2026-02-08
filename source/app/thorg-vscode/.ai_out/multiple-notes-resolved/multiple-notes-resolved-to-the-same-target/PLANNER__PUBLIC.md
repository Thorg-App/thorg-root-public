# Implementation Plan: Multiple Notes Resolved to the Same Wiki Link Target

## Revision History

| Round | Status | Summary |
|-------|--------|---------|
| 0 | Reviewed | Initial plan. Reviewer found 2 blockers, 4 should-fix, 4 nice-to-have. |
| 1 | **Current** | Incorporated all MUST_FIX and SHOULD_FIX items. See "Review Disposition" section. |

---

## Review Disposition (Round 1)

### MUST_FIX 1: Fragile Parallel Arrays in StandardTransclusionView
**Verdict: INCORPORATED.**

The reviewer is correct. Four parallel arrays are fragile and violate the "create descriptive data class" principle. Replaced with a `TabNote` discriminated union. This also eliminates the "all notes loop" special case (NICE_TO_HAVE 4) as a natural consequence.

### MUST_FIX 2: Metadata/Content Index Alignment
**Verdict: INCORPORATED (Option A variant -- single resolver method for transclusion).**

The reviewer correctly identified that two separate resolver calls have no structural guarantee of matching order. However, rather than adding a new method to `WikiLinkResolver`, I will take a slightly different approach:

**Change `getContent` to return content keyed by note ID** -- i.e., the resolver returns `readonly NoteContent[]` where each `NoteContent` gains a `readonly noteId: string` field. The transclusion component then matches metadata and content by ID. This approach:
- Keeps two methods (metadata is still useful standalone for wiki-links that never need content).
- Structurally enforces the pairing via `noteId` matching.
- Avoids adding a third resolver method.

**Wait -- on reflection, Option A (single method) is actually simpler.** The transclusion view currently makes two calls: `getMetadataForWikiLink` then `getContent`. If we merge these into a single `getTransclusionContent` method that returns metadata + content together, the alignment problem is eliminated, and the transclusion view makes ONE async call instead of TWO. This is both simpler and more performant.

**Final decision: Add `getTransclusionContent` to `WikiLinkResolver`.**
- `getMetadataForWikiLink` stays (used by `WikiLinkView` which only needs metadata).
- `getContent` is removed -- it was ONLY used by `StandardTransclusionView`, and the new method replaces it.
- `getTransclusionContent` returns `readonly TransclusionNote[]` where each `TransclusionNote` bundles metadata + content.

This is KISS: one method, one call, no alignment issues. The `getContent` method has no other consumers, so removing it is clean.

### SHOULD_FIX 1: Simplify DEV_NOTES to single Record
**Verdict: INCORPORATED.**

`DEV_NOTES: Record<string, readonly DevNote[]>` with single-vault notes as length-1 arrays. No two separate maps. Simple, DRY, one code path.

### SHOULD_FIX 2: Test plan for StandardTransclusionView
**Verdict: INCORPORATED.**

Added explicit testing strategy: extract resolution/state logic into a pure function `resolveTransclusionNotes(...)` and unit test that. The React rendering is tested via Playwright.

### SHOULD_FIX 3: handleHeaderClick for multi-note transclusion
**Verdict: INCORPORATED.**

Header click passes `selectedNoteId: metadata[activeTabIndex].id` for multi-note transclusions.

### SHOULD_FIX 4: Playwright vs Vitest scope
**Verdict: INCORPORATED.**

Clarified: Playwright screenshots for manual visual validation during development. Unit tests (Vitest) for state logic. No formal Playwright test files required as part of this task (follow-up).

### NICE_TO_HAVE 1: `selectedNoteId` vs `resolvedNoteId`
**Verdict: REJECTED.** `selectedNoteId` accurately reflects the user action (they selected from a dropdown). For single-note links, the field is simply not present (optional). No ambiguity.

### NICE_TO_HAVE 2: Active tab resets to 0 on re-resolution
**Verdict: NOTED.** This is natural behavior with `useState(0)` and the effect dependency array. Will add a comment in the plan.

### NICE_TO_HAVE 3: aria-label on multi-count badge
**Verdict: INCORPORATED.** Trivial addition, good practice.

### NICE_TO_HAVE 4: TabNote union eliminates "all notes loop" case
**Verdict: INCORPORATED** (as part of MUST_FIX 1). The discriminated union makes this special case unnecessary.

### Simplification: WikiLinkNoteSelector inline vs separate component
**Verdict: ACCEPTED.** Start inline. Extract only if it exceeds ~30 lines of JSX.

### Simplification: Reuse existing CSS variables
**Verdict: ACCEPTED.** Phase 6 (CSS Variables) is removed. Reuse existing variables. New variables only if absolutely necessary during implementation.

---

## 1. Problem Understanding

### Goal
Modify the wiki-link system so that a `WikiLinkTarget` can resolve to **multiple notes** from different vaults. Currently, the resolver returns a single result (or null). We need to support lists of results, update the UI for both inline wiki-links and transclusions, and ensure loop detection works independently per resolved note.

### Key Constraints
- Single-note case must retain identical UX to today (no regression).
- This is a UI library -- it must remain VSCode-agnostic and presentation-layer focused.
- Loop detection is per-note (each resolved note has its own ID, independent loop chains).
- Nested transclusions within multi-note tabs must work correctly.
- All changes stay within `thorg-wysiwyg-editor-ts`.

### Assumptions
- `vaultName` is a human-readable string provided by the resolver (not an ID, not a path).
- `vaultName` is always required (`readonly vaultName: string`).
- The resolver returns results in a stable, deterministic order (first item = primary note, first tab, active by default).
- For wiki-links (non-transclusion), multi-note navigation is a **selection step** -- user picks which note to navigate to.
- For transclusions, all resolved notes are shown simultaneously via tabs.
- The `onWikiLinkClick` callback signature gains an optional `selectedNoteId` field on `WikiLinkTarget`.

### Resolved Questions
1. **onWikiLinkClick**: Use Option A -- add `selectedNoteId?: string` to `WikiLinkTarget`.
2. **Tab Order**: Resolver return order. First = first tab = active by default.
3. **vaultName**: Always required -- `readonly vaultName: string`.

---

## 2. High-Level Architecture

### Data Flow Change

```
BEFORE:
  WikiLinkView:  WikiLinkTarget --> getMetadataForWikiLink --> WikiLinkMetadata | null
  Transclusion:  WikiLinkTarget --> getMetadataForWikiLink --> WikiLinkMetadata | null
                                --> getContent              --> NoteContent | null

AFTER:
  WikiLinkView:  WikiLinkTarget --> getMetadataForWikiLink   --> readonly WikiLinkMetadata[]
  Transclusion:  WikiLinkTarget --> getTransclusionContent   --> readonly TransclusionNote[]
```

### New/Modified Types

```typescript
// Modified: WikiLinkTarget -- adds optional selectedNoteId
interface WikiLinkTarget {
  readonly target: string;
  readonly alias?: string;
  readonly selectedNoteId?: string;  // NEW: present when user selected from multi-note dropdown
}

// Modified: WikiLinkMetadata -- adds required vaultName
interface WikiLinkMetadata {
  readonly title: string;
  readonly id: string;
  readonly vaultName: string;  // NEW: was commented out
}

// Modified: NoteContent -- adds required vaultName
interface NoteContent {
  readonly rawMarkdownWithoutFrontmatter: string;
  readonly vaultName: string;  // NEW: was commented out
}

// NEW: Bundles metadata + content for transclusion
interface TransclusionNote {
  readonly metadata: WikiLinkMetadata;
  readonly content: NoteContent;
}

// NEW: Discriminated union for per-tab state in transclusion
interface ResolvedTabNote {
  readonly kind: 'resolved';
  readonly metadata: WikiLinkMetadata;
  readonly content: NoteContent;
}

interface LoopDetectedTabNote {
  readonly kind: 'loopDetected';
  readonly metadata: WikiLinkMetadata;
  readonly loopPath: string;
}

type TabNote = ResolvedTabNote | LoopDetectedTabNote;

// Modified: WikiLinkResolver
interface WikiLinkResolver {
  // Returns empty array when not found, array of 1+ when found
  getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<readonly WikiLinkMetadata[]>;

  // NEW: Replaces getContent. Returns metadata + content together for transclusion.
  // Returns empty array when not found.
  getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]>;

  // REMOVED: getContent -- only used by StandardTransclusionView, replaced by getTransclusionContent
}
```

### Component Impact Summary

| Component | Change |
|-----------|--------|
| `wiki-link.ts` (types) | Uncomment `vaultName`, change return types, add `TransclusionNote`, add `TabNote` types, add `selectedNoteId`, replace `getContent` with `getTransclusionContent` |
| `WikiLinkView.tsx` | Handle array: single = same UX, multi = indicator + inline dropdown |
| `StandardTransclusionView.tsx` | Handle array of `TransclusionNote`, build `TabNote[]`, tabbed view, per-note loop detection |
| `NestedMilkdownEditor.tsx` | No changes (receives single note content per tab) |
| `WikiLinkContext.tsx` | No changes (resolver type flows through) |
| `DevWikiResolver.ts` | Add `vaultName`, restructure to `Record<string, readonly DevNote[]>`, implement new resolver methods |
| `DevBootstrapApp.tsx` | Add multi-note examples, update click handler for `selectedNoteId` |
| `loopDetection.ts` | No changes (already works per note ID) |
| CSS files | New styles for multi-note indicator and tabs, reusing existing CSS variables |

---

## 3. Implementation Phases

### Phase 1: Type Changes (`wiki-link.ts`)

**Goal**: Update the type contracts to support multiple notes, vault names, and the new transclusion resolver method.

**Files**: `src/types/wiki-link.ts`, `src/types/index.ts`

**Steps**:

1. Uncomment `readonly vaultName: string` on `WikiLinkMetadata`.
2. Uncomment `readonly vaultName: string` on `NoteContent`.
3. Add `readonly selectedNoteId?: string` to `WikiLinkTarget`.
4. Add `TransclusionNote` interface: `{ readonly metadata: WikiLinkMetadata; readonly content: NoteContent }`.
5. Add `ResolvedTabNote`, `LoopDetectedTabNote`, and `TabNote` type (discriminated union). These are used internally by `StandardTransclusionView` but defined in types for testability.
6. Change `WikiLinkResolver.getMetadataForWikiLink` return type from `Promise<WikiLinkMetadata | null>` to `Promise<readonly WikiLinkMetadata[]>`.
7. Remove `getContent` from `WikiLinkResolver`.
8. Add `getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]>` to `WikiLinkResolver`.
9. Update JSDoc: empty array = not found, single item = single note, multiple items = multi-vault resolution.
10. Export new types from `src/types/index.ts`.

**Acceptance Criteria**:
- TypeScript compilation fails for all consumers of the old signatures (expected -- forces updates).
- `vaultName` is required on both `WikiLinkMetadata` and `NoteContent`.
- `getContent` no longer exists on `WikiLinkResolver`.

---

### Phase 2: DevWikiResolver Update

**Goal**: Update the mock data layer to comply with the new types and add multi-vault test data.

**Files**: `src/dev/DevWikiResolver.ts`, `src/dev/DevWikiResolver.test.ts`

**Steps**:

1. Add `vaultName: string` to the `DevNote` interface.
2. **Restructure `DEV_NOTES`** from `Record<string, DevNote>` to `Record<string, readonly DevNote[]>`. Every entry becomes an array:
   - All existing notes get `vaultName: 'default-vault'` and become single-element arrays.
   - Example: `'welcome': [{ id: 'note-001', title: 'Welcome Note', vaultName: 'default-vault', content: '...' }]`
3. Add multi-vault test entries (arrays of length 2+):
   - `'shared-concept'`: 2 notes from `'work-vault'` and `'personal-vault'`.
   - `'multi-with-loop'`: 2 notes -- one with self-referencing transclusion (vault-a), one clean (vault-b).
4. Update `findNoteById` to search across all arrays.
5. Implement `getMetadataForWikiLink` returning `readonly WikiLinkMetadata[]`:
   - Lookup `DEV_NOTES[target]`, return mapped array of `{ title, id, vaultName }`.
   - Not found: return `[]`.
6. Implement `getTransclusionContent` returning `readonly TransclusionNote[]`:
   - Lookup `DEV_NOTES[target]`, return mapped array of `{ metadata: { title, id, vaultName }, content: { rawMarkdownWithoutFrontmatter, vaultName } }`.
   - Not found: return `[]`.
7. Remove `getContent` method from `DevWikiResolver`.
8. Update `DevWikiResolver.test.ts`:
   - Existing "returns metadata" tests: assert arrays (e.g., `toEqual([{ title, id, vaultName }])`).
   - Existing "returns null" tests: assert empty arrays.
   - Add tests for multi-vault targets: array length, vault names, content presence.
   - Update `DEV_NOTES` count/structure assertions.

**Acceptance Criteria**:
- All tests pass with updated assertions.
- Single-vault and multi-vault paths both work correctly.
- `DevWikiResolver` compiles cleanly against updated `WikiLinkResolver` interface.

---

### Phase 3: WikiLinkView -- Multi-Note Support

**Goal**: Update the inline wiki-link component to handle arrays and show a multi-note indicator with selection dropdown.

**Files**: `src/plugins/wiki-link/WikiLinkView.tsx`, `src/plugins/wiki-link/wikiLink.css`, `src/plugins/wiki-link/WikiLinkView.test.ts`

**Steps**:

1. **State changes in `WikiLinkView.tsx`**:
   - Change `metadata` state from `WikiLinkMetadata | null` to `readonly WikiLinkMetadata[]`.
   - Add `showSelector: boolean` state (controls dropdown visibility).
   - Update the `useEffect` resolution logic:
     - `result.length === 0` --> `setState('broken')`
     - `result.length >= 1` --> `setMetadata(result); setState('resolved')`
   - `displayText`: use `alias || metadata[0]?.title || target` (first note's title).

2. **Multi-note indicator**:
   - When `metadata.length > 1` and state is `'resolved'`: render a superscript badge after the display text.
   - Rendering: `<sup className="wikiLinkMultiCount" aria-label={`Resolves to ${metadata.length} notes`}>{metadata.length}</sup>`

3. **Click handling for multi-note**:
   - Single note (`metadata.length === 1`): call `onWikiLinkClick({ target, alias, selectedNoteId: metadata[0].id })`.
   - Multiple notes (`metadata.length > 1`): toggle `showSelector` state.

4. **Inline dropdown** (start inline, extract only if >30 lines JSX):
   - Rendered when `showSelector === true`.
   - Absolutely-positioned dropdown below the wiki-link span.
   - Each item shows: `title (vaultName)`.
   - On item click: call `onWikiLinkClick({ target, alias, selectedNoteId: item.id })` and hide selector.
   - On click-outside or Escape: hide selector.
   - Keyboard navigation (ArrowDown/Up/Enter): defer to follow-up (80/20).

5. **CSS additions** (`wikiLink.css`) -- reuse existing CSS variables:
   - `.wikiLinkMultiCount`: small superscript, use `--thorg-editor-text-secondary` for color.
   - `.wikiLinkSelector`: dropdown container, use existing border/background variables.
   - `.wikiLinkSelectorItem`: hover state using existing variables.

6. **Test updates** (`WikiLinkView.test.ts`):
   - Update `createMockResolver` to return arrays.
   - State machine tests: empty array = broken, single-element = resolved, multi-element = resolved.
   - Display text tests for multi-note (first note's title).
   - Click behavior: single = navigate with `selectedNoteId`, multi = show selector.
   - Multi-count badge CSS class and aria-label.

**Acceptance Criteria**:
- Single-note wiki-links behave identically to before.
- Multi-note wiki-links show a count badge with aria-label.
- Clicking multi-note wiki-link shows selection dropdown.
- Selecting from dropdown triggers navigation with `selectedNoteId`.
- Escape dismisses dropdown.
- All tests pass.

---

### Phase 4: StandardTransclusionView -- Multi-Note Tabbed View

**Goal**: Update transclusion to show tabs when multiple notes resolve, with per-note loop detection.

**Files**: `src/plugins/standard-transclusion/StandardTransclusionView.tsx`, `src/plugins/standard-transclusion/standardTransclusion.css`

This is the most complex phase. The key simplification from MUST_FIX 1 is using the `TabNote` discriminated union.

**Steps**:

1. **Extract resolution logic into a pure function** `buildTabNotes(...)`:
   - Signature: `buildTabNotes(transclusionNotes: readonly TransclusionNote[], ancestorPath: readonly string[]): readonly TabNote[]`
   - For each `TransclusionNote`, run `detectLoop(ancestorPath, note.metadata.id)`.
   - If loop detected: produce `{ kind: 'loopDetected', metadata, loopPath }`.
   - If no loop: produce `{ kind: 'resolved', metadata, content }`.
   - Returns `readonly TabNote[]`.
   - This function is pure and unit-testable.

2. **State changes in `StandardTransclusionView.tsx`**:
   - Replace `metadata: WikiLinkMetadata | null`, `content: NoteContent | null`, `loopPath: string | null` with:
     - `tabNotes: readonly TabNote[]` (empty until resolved).
     - `activeTabIndex: number` (default 0, resets on re-resolution).
   - State machine remains: `loading | resolved | notFound | error`.
   - `resolved` now means "at least one tab note exists" (even if all are loop-detected).

3. **Updated loading logic** (`useEffect`):
   - Single async call: `resolver.getTransclusionContent({ target, alias })`.
   - If result is empty: `setState('notFound')`.
   - Otherwise: call `buildTabNotes(result, ancestorPath)` to produce `TabNote[]`.
   - Set `tabNotes` and `activeTabIndex = 0`.
   - Set state to `'resolved'`.

4. **Single-note rendering** (`tabNotes.length === 1`):
   - Identical to current behavior. No tab bar. Header + content (or loop message).
   - If `tabNotes[0].kind === 'loopDetected'`: show loop message.
   - If `tabNotes[0].kind === 'resolved'`: show `NestedMilkdownEditor`.

5. **Multi-note rendering** (`tabNotes.length > 1`):
   - **Tab bar**: Between header and content area.
   - Each tab labeled with `vaultName` from `tabNote.metadata.vaultName`.
   - Active tab has distinct style (underline using `--thorg-editor-link-color`).
   - Tabs where `kind === 'loopDetected'`: show warning indicator (muted/different text color).
   - **Content area**: Determined by `tabNotes[activeTabIndex]`:
     - `kind === 'loopDetected'`: show loop message with `loopPath`.
     - `kind === 'resolved'`: render `NestedMilkdownEditor` with `content` and `noteId`.
   - **Header**: Shows `alias || tabNotes[activeTabIndex].metadata.title || target`.
   - Use `key={tabNotes[activeTabIndex].metadata.id}` on `NestedMilkdownEditor` for forced remount on tab switch.

6. **handleHeaderClick update**:
   - For multi-note: pass `selectedNoteId: tabNotes[activeTabIndex].metadata.id`.
   - For single-note: pass `selectedNoteId: tabNotes[0].metadata.id`.
   - Both cases: `onWikiLinkClick({ target, alias, selectedNoteId })`.

7. **CSS additions** (`standardTransclusion.css`) -- reuse existing CSS variables:
   - `.standardTransclusionTabBar`: flex container, use `--thorg-editor-transclusion-border` for border-bottom.
   - `.standardTransclusionTab`: padding, cursor pointer, use `--thorg-editor-transclusion-header-background`.
   - `.standardTransclusionTab.active`: underline with `--thorg-editor-link-color`.
   - `.standardTransclusionTab.loopDetected`: use `--thorg-editor-text-secondary` for muted text.

**Acceptance Criteria**:
- Single-note transclusion is identical to current behavior.
- Multi-note transclusion shows tab bar with vault names.
- Tab switching changes displayed content.
- Loop detection works independently per tab.
- `buildTabNotes` is a pure function with unit tests.
- Header click includes `selectedNoteId`.
- `activeTabIndex` resets to 0 on re-resolution.

---

### Phase 5: DevBootstrapApp Update

**Goal**: Update the development harness to demonstrate and test multi-note scenarios.

**Files**: `src/dev/DevBootstrapApp.tsx`

**Steps**:

1. Add multi-note examples to `DEFAULT_MARKDOWN`:
   ```markdown
   ## Multi-Vault Wiki Links

   This link resolves to notes in multiple vaults: [[shared-concept]]

   ## Multi-Vault Transclusion

   ![[shared-concept]]

   ## Multi-Vault with Loop (one tab loops, one doesn't)

   ![[multi-with-loop]]
   ```

2. Update `handleWikiLinkClick` to handle `selectedNoteId`:
   - If `selectedNoteId` is present: use it to find the note by ID.
   - If absent (legacy / single-note): fall back to looking up by target.

**Acceptance Criteria**:
- Dev app shows multi-note wiki-links with count badge.
- Dev app shows multi-note transclusions with tabs.
- The loop-vs-no-loop test case is visually verifiable.
- Header click navigates to the correct note.

---

## 4. Technical Considerations

### Resolver Return Type Contract

- **Empty array (`[]`)**: No notes found (equivalent to old `null`).
- **Single-element array**: One note found (equivalent to old non-null result).
- **Multi-element array**: Multiple notes from different vaults.

### `getTransclusionContent` vs former `getContent`

The old `getContent` method returned content only. The new `getTransclusionContent` returns `TransclusionNote[]` which bundles metadata + content. This eliminates:
- The need for two sequential async calls in the transclusion view.
- The alignment problem between metadata and content arrays.
- One less method on the resolver interface.

`getMetadataForWikiLink` remains because `WikiLinkView` only needs metadata (not content).

### Performance: Lazy Tab Rendering

For multi-note transclusion, only the active tab renders a `NestedMilkdownEditor`. This avoids creating multiple ProseMirror instances. When the user switches tabs, the previous editor is unmounted and a new one is created via React `key` prop. This is acceptable because:
- Tab switching is infrequent.
- Milkdown editor creation is fast enough for read-only nested editors.
- Memory is conserved.

### `activeTabIndex` Reset

`activeTabIndex` resets to 0 whenever the effect re-runs (due to `target`, `alias`, `resolver`, or `ancestorPath` changing). This is the natural behavior because the state is set inside the effect. Worth a code comment.

### Click-Outside Handling for Wiki-Link Dropdown

Standard React pattern: `mousedown` listener on `document` when dropdown opens, ref-check if click is inside. Remove listener on close/unmount.

### Keyboard Accessibility

- **Initial implementation (80/20)**: Mouse click + Escape to close dropdown.
- **Follow-up**: ArrowDown/ArrowUp/Enter for dropdown navigation.

---

## 5. Testing Strategy

### Unit Tests (Vitest)

| File | Test Focus |
|------|------------|
| `DevWikiResolver.test.ts` | Array returns, multi-vault data, vault names, `getTransclusionContent` |
| `WikiLinkView.test.ts` | Array handling, state machine, multi-count badge, selector toggle, `selectedNoteId` |
| `buildTabNotes.test.ts` (NEW) | Pure function: single note resolved, single note loop, multi-note mixed, all loop, all resolved |

The `buildTabNotes` function is the critical new testable unit. Test cases:
1. **Single resolved note**: Returns `[{ kind: 'resolved', ... }]`.
2. **Single loop-detected note**: Returns `[{ kind: 'loopDetected', ... }]`.
3. **Multi-note, all resolved**: Returns N `resolved` tab notes.
4. **Multi-note, all loop-detected**: Returns N `loopDetected` tab notes.
5. **Multi-note, mixed**: Some resolved, some loop-detected. Verify each independently.
6. **Empty input**: Returns `[]`.

### Visual Validation (Playwright -- during development)

Use Playwright to take screenshots and manually verify:
- Single wiki-link (no regression).
- Multi-note wiki-link with count badge.
- Multi-note wiki-link dropdown open.
- Single transclusion (no regression).
- Multi-note transclusion with tabs.
- Tab switching.
- Multi-note transclusion with loop on one tab.

Formal Playwright test files are a follow-up -- not required for this task. The focus is unit tests for logic + manual Playwright verification during development.

### Edge Cases

- Resolver returns empty array (broken/notFound state).
- Resolver returns single item (identical to current UX).
- Resolver returns 2+ items (multi-note UX).
- Multi-note transclusion where ALL notes have loops (all tabs show loop message -- no special case needed with TabNote union).
- Multi-note transclusion with nested transclusion inside a tab.
- Rapid tab switching (no stale state -- handled by effect cleanup).
- Wiki-link dropdown open, then clicking a different wiki-link (dismiss first dropdown via click-outside).

---

## 6. Open Questions / Decisions Needed

All questions from Round 0 have been resolved by the human:
1. `onWikiLinkClick` -- Option A (`selectedNoteId`) confirmed.
2. Tab order -- resolver order confirmed.
3. `vaultName` -- always required confirmed.

**No remaining open questions.**

---

## 7. Implementation Order Summary

```
Phase 1: Types       --> Phase 2: DevWikiResolver --> Phase 3: WikiLinkView
                                                  --> Phase 4: StandardTransclusionView
                                                  --> Phase 5: DevBootstrapApp
```

Phase 6 (CSS Variables) has been removed -- reuse existing variables.

Phases 3, 4, 5 can be worked on in parallel after Phase 2, but Phase 4 is the most complex. Recommend completing Phase 3 before Phase 4 to build familiarity with the array pattern.

**Estimated effort**: Medium-sized change touching ~8 files with ~300-500 lines of new/modified code.

---

## 8. Key Files Reference

| File | Absolute Path |
|------|---------------|
| wiki-link.ts (types) | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/types/wiki-link.ts` |
| types/index.ts | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/types/index.ts` |
| DevWikiResolver.ts | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/dev/DevWikiResolver.ts` |
| DevWikiResolver.test.ts | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/dev/DevWikiResolver.test.ts` |
| WikiLinkView.tsx | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/WikiLinkView.tsx` |
| WikiLinkView.test.ts | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/WikiLinkView.test.ts` |
| StandardTransclusionView.tsx | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/StandardTransclusionView.tsx` |
| standardTransclusion.css | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusion.css` |
| NestedMilkdownEditor.tsx | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` |
| WikiLinkContext.tsx | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/context/WikiLinkContext.tsx` |
| loopDetection.ts | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/loopDetection.ts` |
| DevBootstrapApp.tsx | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/dev/DevBootstrapApp.tsx` |
| wikiLink.css | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLink.css` |
| buildTabNotes.ts (NEW) | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/buildTabNotes.ts` |
| buildTabNotes.test.ts (NEW) | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/buildTabNotes.test.ts` |
