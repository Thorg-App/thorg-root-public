# Implementation Plan: Add Frontmatter Support to ThorgMarkdownEditor

## Revision History

| Version | Date | Changes |
|---------|------|---------|
| 1.0 | Initial | Original plan |
| 1.1 | Iteration 1 | Merged Phases 2+3; Removed Phase 5 (barrel re-export); Added Phase 4.6 for additional test files; Renumbered phases |

---

## Problem Understanding

### Goal
Extend `ThorgMarkdownEditor` to support frontmatter as a first-class concept, enabling the editor to:
1. Receive note frontmatter via props (`inFrontmatter: NoteFrontmatter`)
2. Emit frontmatter alongside markdown content in user edits (`outFrontmatter: NoteFrontmatter`)
3. Use frontmatter's `id` field for loop detection (replacing standalone `currentNoteId` prop)
4. Require `WikiLinkResolver` (removing optionality) since it is always needed for proper wiki-link functionality

### Key Constraints
- `NoteFrontmatter` is defined in `@thorg/core-data-only` (located at `../../core-shared/thorg-core-data-only-ts`)
- The change must be backward-compatible at the test level (tests must be updated)
- The editor remains a **pure UI component** - frontmatter parsing/serialization is caller's responsibility
- Loop detection relies on the note's ID; replacing `currentNoteId` with `inFrontmatter.id` is a semantic improvement

### Assumptions
1. The caller is responsible for parsing frontmatter from markdown and providing it separately
2. The caller handles merging `outMarkdown` and `outFrontmatter` back into a complete markdown file
3. For Phase 1, frontmatter is passed through unchanged (user edits don't modify frontmatter in the editor itself)

---

## High-Level Architecture

### Data Flow
```
Caller                           ThorgMarkdownEditor
  |                                     |
  |-- inMarkdown (body only) ---------->|
  |-- inFrontmatter (NoteFrontmatter) ->|
  |                                     |
  |<-- onUserEdit(UserEdit) ------------|
       {                                |
         outMarkdown: string            |
         outFrontmatter: NoteFrontmatter|
         timestampMillis: number        |
       }                                |
```

### Key Interface Changes

**Before:**
```typescript
interface ThorgEditorProps {
  inMarkdown: string;
  onUserEdit: (edit: UserEdit) => void;
  wikiLinkResolver?: WikiLinkResolver;  // optional
  currentNoteId?: string;               // standalone
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
  wikiLinkConfig?: WikiLinkConfig;
  outFactory?: OutFactory;
}

interface UserEdit {
  outMarkdown: string;
  timestampMillis: number;
}
```

**After:**
```typescript
interface ThorgEditorProps {
  inMarkdown: string;
  /**
   * Frontmatter data for the current note.
   * Used for loop detection via the `id` field.
   * Import type from: `import type { NoteFrontmatter } from '@thorg/core-data-only';`
   */
  inFrontmatter: NoteFrontmatter;       // NEW: required
  onUserEdit: (edit: UserEdit) => void;
  wikiLinkResolver: WikiLinkResolver;   // CHANGED: now required
  // currentNoteId REMOVED - use inFrontmatter.id
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
  wikiLinkConfig?: WikiLinkConfig;
  outFactory?: OutFactory;
}

interface UserEdit {
  outMarkdown: string;
  outFrontmatter: NoteFrontmatter;      // NEW
  timestampMillis: number;
}
```

---

## Implementation Phases

### Phase 1: Add Dependency on thorg-core-data-only-ts

**Goal:** Enable importing `NoteFrontmatter` type from the shared data package.

**Components Affected:**
- `package.json`

**Key Steps:**
1. Add dependency to `package.json`:
   ```json
   "dependencies": {
     "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
     ...
   }
   ```
2. Run `npm install` to verify the dependency resolves correctly

**Dependencies:** None

**Verification:**
- [ ] `npm install` succeeds
- [ ] `import { NoteFrontmatter } from '@thorg/core-data-only'` compiles

---

### Phase 2: Update Editor Interfaces

**Goal:** Add `inFrontmatter` prop, make `wikiLinkResolver` required, add `outFrontmatter` to `UserEdit`, and wire up the listener.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx`

**Key Steps:**
1. Import `NoteFrontmatter` from `@thorg/core-data-only`
2. Update `ThorgEditorProps`:
   - Add `inFrontmatter: NoteFrontmatter` with JSDoc pointing to import source
   - Remove `?` from `wikiLinkResolver` (make required)
   - Remove `currentNoteId` prop entirely
3. Update `UserEdit` interface:
   - Add `outFrontmatter: NoteFrontmatter`
4. Create ref to capture `inFrontmatter` for stable access in listener:
   ```typescript
   const inFrontmatterRef = useRef(inFrontmatter);
   useEffect(() => {
     inFrontmatterRef.current = inFrontmatter;
   }, [inFrontmatter]);
   ```
5. Update the listener callback to include `outFrontmatter` in the emitted `UserEdit`:
   ```typescript
   onUserEditRef.current({
     outMarkdown: markdown,
     outFrontmatter: inFrontmatterRef.current,  // Pass through unchanged
     timestampMillis: Date.now(),
   });
   ```

**Dependencies:** Phase 1

**Verification:**
- [ ] `ThorgEditorProps` includes `inFrontmatter: NoteFrontmatter`
- [ ] `wikiLinkResolver` is required (no `?`)
- [ ] `currentNoteId` prop removed from interface
- [ ] `UserEdit` interface includes `outFrontmatter`
- [ ] Listener emits complete `UserEdit` with frontmatter

---

### Phase 3: Replace currentNoteId with inFrontmatter.id

**Goal:** Use frontmatter's ID for loop detection instead of standalone prop.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/context/WikiLinkContext.tsx` (documentation only, no code changes)

**Key Steps:**
1. In `ThorgMarkdownEditor` component body:
   - Remove the dev warning check for `currentNoteId` (lines 220-234)
   - Pass `inFrontmatter.id` to `WikiLinkContextProvider` where `currentNoteId` was passed:
     ```typescript
     <WikiLinkContextProvider
       resolver={wikiLinkResolver}  // Now required, no need for undefined check
       currentNoteId={inFrontmatter.id}
       onWikiLinkClick={onWikiLinkClick}
       config={effectiveConfig}
     >
     ```

2. Note: `WikiLinkContext.tsx` and `WikiLinkContextProviderProps` keep their internal `currentNoteId` prop name. This is intentional:
   - The context is an internal API
   - It receives `currentNoteId` from the parent's `inFrontmatter.id`
   - No need to propagate the `NoteFrontmatter` type into internal components

**Dependencies:** Phase 2

**Verification:**
- [ ] Loop detection still works (transclusion tests)
- [ ] No reference to `currentNoteId` in `ThorgEditorProps`
- [ ] Dev warning removed

---

### Phase 4: Update Test Files

**Goal:** Fix all tests to provide required props.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/context/WikiLinkContext.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/usecase/bracket-escaping.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/usecase/mermaid-integration.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/usecase/mermaid-navigation.test.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/html-elements/htmlElements.integration.test.tsx`

**Key Steps:**

#### 4.1 Create Test Utilities

Create a test fixture file for shared test data:

File: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/fixtures/testFrontmatter.ts`
```typescript
import type { NoteFrontmatter } from '@thorg/core-data-only';

export const TEST_FRONTMATTER: NoteFrontmatter = {
  id: 'test-note-001',
  title: 'Test Note',
};

export function createTestFrontmatter(id: string, title?: string): NoteFrontmatter {
  return { id, title };
}
```

Create a mock resolver for tests:

File: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/fixtures/mockWikiLinkResolver.ts`
```typescript
import type { WikiLinkResolver } from '../../external/wiki-link-types';

/** No-op WikiLinkResolver for tests that don't need wiki-link functionality */
export const NO_OP_WIKI_LINK_RESOLVER: WikiLinkResolver = {
  getMetadataForWikiLink: async () => [],
  getTransclusionContent: async () => [],
};
```

#### 4.2 Update ThorgMarkdownEditor.test.tsx

Update the test helper:
```typescript
import { TEST_FRONTMATTER } from '../../test/fixtures/testFrontmatter';
import { NO_OP_WIKI_LINK_RESOLVER } from '../../test/fixtures/mockWikiLinkResolver';

type OptionalProps = Omit<Partial<ThorgEditorProps>, 'inMarkdown' | 'inFrontmatter' | 'wikiLinkResolver'>;

async function renderEditorAndWaitForReady(
  inMarkdown: string,
  optionalProps: OptionalProps = {},
): Promise<ReadyEditorResult> {
  const onUserEdit = (optionalProps.onUserEdit ?? vi.fn()) as Mock<(edit: UserEdit) => void>;

  const renderResult = render(
    <ThorgMarkdownEditor
      inMarkdown={inMarkdown}
      inFrontmatter={TEST_FRONTMATTER}
      wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
      onUserEdit={onUserEdit}
      {...optionalProps}
    />
  );
  // ... rest unchanged
}
```

Update tests that use `rerender`:
```typescript
rerender(
  <ThorgMarkdownEditor
    inMarkdown={equivalentContent}
    inFrontmatter={TEST_FRONTMATTER}
    wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
    onUserEdit={onUserEdit}
  />
);
```

#### 4.3 Update DevBootstrapApp.tsx

Replace `currentNoteId` state with frontmatter state:
```typescript
import type { NoteFrontmatter } from '@thorg/core-data-only';

// Change from:
const [currentNoteId, setCurrentNoteId] = useState<string>(DEV_CURRENT_NOTE_ID);

// To:
const [currentFrontmatter, setCurrentFrontmatter] = useState<NoteFrontmatter>({
  id: DEV_CURRENT_NOTE_ID,
  title: 'Dev Document',
});
```

Update the `handleWikiLinkClick` callback:
```typescript
const handleWikiLinkClick = useCallback((wikiLinkTarget: WikiLinkTarget) => {
  const { target, selectedNoteId } = wikiLinkTarget;

  const note = selectedNoteId
    ? findNoteById(selectedNoteId)
    : DEV_NOTES[target]?.[0];

  if (!note) {
    // ... unchanged error handling
    return;
  }

  setCurrentFrontmatter({ id: note.id, title: note.title });
  setMarkdown(note.content);
}, []);
```

Update the editor render:
```typescript
<ThorgMarkdownEditor
  inMarkdown={markdown}
  inFrontmatter={currentFrontmatter}
  onUserEdit={handleWysiwygEdit}
  wikiLinkResolver={devWikiResolver}
  onWikiLinkClick={handleWikiLinkClick}
  outFactory={devOutFactory}
/>
```

Update note indicator:
```typescript
<div className="dev-bootstrap-app__note-indicator">
  Current Note: {currentFrontmatter.title ?? 'Untitled'}
</div>
```

#### 4.4 Update DevBootstrapApp.test.tsx

No significant changes needed - tests focus on sync behavior and don't directly interact with frontmatter.

#### 4.5 Update WikiLinkContext.test.tsx

The test file tests internal logic using simulated functions. No changes needed since it tests `currentNoteId` as an internal prop of the context provider.

#### 4.6 Update Additional Test Files

The following test files render `ThorgMarkdownEditor` directly and need to be updated to provide the new required props:

**4.6.1 `src/test/usecase/bracket-escaping.test.tsx`**

Each `render(<ThorgMarkdownEditor ...>)` call needs:
```typescript
import { TEST_FRONTMATTER } from '../fixtures/testFrontmatter';
import { NO_OP_WIKI_LINK_RESOLVER } from '../fixtures/mockWikiLinkResolver';

render(
  <ThorgMarkdownEditor
    inMarkdown={...}
    inFrontmatter={TEST_FRONTMATTER}
    wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
    onUserEdit={handleUserEdit}
  />
);
```

**4.6.2 `src/test/usecase/mermaid-integration.test.tsx`**

Same pattern - add `inFrontmatter` and `wikiLinkResolver` to all render calls.

**4.6.3 `src/test/usecase/mermaid-navigation.test.tsx`**

Same pattern - add `inFrontmatter` and `wikiLinkResolver` to all render calls (including the `beforeEach` block).

**4.6.4 `src/internal/plugins/html-elements/htmlElements.integration.test.tsx`**

Same pattern - add `inFrontmatter` and `wikiLinkResolver` to all render calls (many tests in this file).

**Dependencies:** Phase 1-3

**Verification:**
- [ ] `npm run test:unit:run` passes all tests
- [ ] `npm run test:e2e` passes (if applicable)
- [ ] `npm run build` succeeds

---

## Technical Considerations

### Thread Safety / Race Conditions
The frontmatter is passed through unchanged. No concurrent modification concerns.

### Error Handling
- If `inFrontmatter.id` is empty string, loop detection treats it as "no ID" (existing behavior with empty `currentNoteId`)
- The type system ensures `id` is always present (`NoteFrontmatter.id: string` is required)

### Performance
No performance impact - frontmatter is a simple object passed through props.

### Breaking Changes
This is a **breaking change** for consumers:
1. `wikiLinkResolver` is now required (was optional)
2. `inFrontmatter` is now required (new prop)
3. `currentNoteId` is removed (use `inFrontmatter.id`)
4. `UserEdit` now includes `outFrontmatter`

Consumers must update their code to provide the new required props.

### Import Pattern for Consumers

Consumers should import `NoteFrontmatter` from the source package:
```typescript
import type { NoteFrontmatter } from '@thorg/core-data-only';
import { ThorgMarkdownEditor } from 'thorg-wysiwyg-editor-ts';
```

This keeps the editor library focused (UI only) and avoids re-export coupling.

---

## Testing Strategy

### Unit Tests to Update
1. `ThorgMarkdownEditor.test.tsx` - Update to provide `inFrontmatter` and `wikiLinkResolver`
2. `WikiLinkContext.test.tsx` - No changes (tests internal logic)
3. `WikiLinkView.test.tsx` - No changes (doesn't test props interface)

### Use Case Tests to Update
4. `bracket-escaping.test.tsx` - Add required props
5. `mermaid-integration.test.tsx` - Add required props
6. `mermaid-navigation.test.tsx` - Add required props

### Integration Tests to Update
7. `htmlElements.integration.test.tsx` - Add required props

### Dev Tests
8. `DevBootstrapApp.test.tsx` - Should pass after `DevBootstrapApp.tsx` is updated

### E2E Tests
Playwright tests should not need changes unless they explicitly check prop values.

### Edge Cases to Test
1. Empty `inFrontmatter.id` - should not cause errors
2. Frontmatter with extra fields - should be preserved in `outFrontmatter`

---

## Open Questions / Decisions Needed

### Q1: Should `outFrontmatter` be editable in the editor?
**Current Decision:** No. For Phase 1, frontmatter is passed through unchanged. The editor is a markdown body editor, not a frontmatter editor.

**Future Consideration:** A separate frontmatter editor component could be created if needed.

### Q2: Should we validate `inFrontmatter.id` is non-empty?
**Current Decision:** No. The TypeScript type ensures `id` is a string. Runtime validation is caller's responsibility.

---

## Summary Checklist

- [ ] Phase 1: Add `@thorg/core-data-only` dependency
- [ ] Phase 2: Update editor interfaces (`ThorgEditorProps` + `UserEdit`)
- [ ] Phase 3: Replace `currentNoteId` with `inFrontmatter.id`
- [ ] Phase 4: Update all test files (8 files total)
- [ ] Final: Run full test suite and build
