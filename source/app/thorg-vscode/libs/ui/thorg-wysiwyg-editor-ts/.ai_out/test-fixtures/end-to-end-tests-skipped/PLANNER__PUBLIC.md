# Test Fixtures System - Implementation Plan

## Problem Understanding

### Goal
Enable E2E tests to bootstrap with **focused, minimal content** instead of the complex `DEFAULT_MARKDOWN` which contains wiki-links, transclusions, and mermaid diagrams that cause flaky tests.

### Current Pain Points
1. **Table navigation tests (T-N1, T-N2, T-N3)** - Skipped because the table in `DEFAULT_MARKDOWN` contains wiki-links (`[[welcome]]`) and transclusions (`![[welcome]]`) which have their own click handlers, causing unreliable focus behavior when clicking table cells.

2. **Mermaid entry tests (M-E3, M-E4)** - Skipped because they require precise cursor positioning relative to a mermaid block. The complex `DEFAULT_MARKDOWN` makes it difficult to position the cursor reliably.

### Key Constraints
- DevBootstrapApp is a pure UI component - fixture loading must be simple and not introduce server dependencies
- E2E tests use Playwright with `page.goto()` to navigate
- Vite dev server serves the app on port 5174
- The system should follow DRY and KISS principles

---

## High-Level Architecture

```
                    URL Query Param
                           |
                           v
     /?fixture=simple-table
                           |
                           v
    +----------------------+------------------------+
    |                 App.tsx                       |
    |  - Reads ?fixture param from URL             |
    |  - Looks up fixture in TEST_FIXTURES         |
    |  - Passes to DevBootstrapApp                 |
    +----------------------+------------------------+
                           |
                           v
    +----------------------+------------------------+
    |           DevBootstrapApp.tsx                 |
    |  Props: { initialMarkdown?: string }          |
    |  Falls back to DEFAULT_MARKDOWN if undefined  |
    +----------------------+------------------------+
                           |
                           v
    +----------------------+------------------------+
    |           test-fixtures.ts                    |
    |  Single source of truth for fixture content   |
    |  Typed, validated, documented                 |
    +----------------------+------------------------+
```

**Data Flow:**
1. E2E test navigates to `/?fixture=simple-table`
2. `App.tsx` reads the `fixture` query parameter
3. `App.tsx` looks up the fixture in `TEST_FIXTURES` map
4. If found, passes `initialMarkdown` prop to `DevBootstrapApp`
5. `DevBootstrapApp` uses provided markdown or falls back to `DEFAULT_MARKDOWN`

---

## Implementation Phases

### Phase 1: Create Test Fixtures Module

**Goal:** Define the fixture data structure and create focused content for the skipped tests.

**Files Affected:**
- `src/internal/dev/test-fixtures.ts` (new file)

**Key Steps:**
1. Create `src/internal/dev/test-fixtures.ts` with:
   ```typescript
   /**
    * Test fixtures for E2E tests.
    * Each fixture provides focused content for specific test scenarios.
    */

   export interface TestFixture {
     /** Unique fixture identifier used in URL query param */
     readonly id: string;
     /** Human-readable description of what this fixture tests */
     readonly description: string;
     /** The markdown content to load */
     readonly markdown: string;
   }

   /**
    * Registry of all test fixtures.
    * Key is the fixture ID used in URL: /?fixture=<key>
    */
   export const TEST_FIXTURES: ReadonlyMap<string, TestFixture>;
   ```

2. Define the following fixtures:

   **`simple-table`** - For table navigation tests (T-N1, T-N2, T-N3):
   ```markdown
   # Simple Table Test

   | Col A | Col B |
   | ----- | ----- |
   | A1    | B1    |
   | A2    | B2    |
   ```

   **`mermaid-paragraph-above`** - For M-E3 (ArrowDown into mermaid):
   ```markdown
   Paragraph above the mermaid block.

   ```mermaid
   graph TD
       A --> B
   ```

   Paragraph below the mermaid block.
   ```

   **`mermaid-paragraph-below`** - For M-E4 (ArrowUp into mermaid):
   (Same content as above - cursor position differs in test)

**Dependencies:** None

**Verification:**
- TypeScript compilation succeeds
- Each fixture ID is unique
- Fixture content is minimal and focused

---

### Phase 2: Modify DevBootstrapApp to Accept Initial Markdown

**Goal:** Make `DevBootstrapApp` configurable via props.

**Files Affected:**
- `src/internal/dev/DevBootstrapApp.tsx`

**Key Steps:**
1. Add optional `initialMarkdown` prop:
   ```typescript
   export interface DevBootstrapAppProps {
     /** Initial markdown content. Defaults to DEFAULT_MARKDOWN if not provided. */
     initialMarkdown?: string;
   }

   export function DevBootstrapApp({ initialMarkdown }: DevBootstrapAppProps) {
     const [markdown, setMarkdown] = useState(initialMarkdown ?? DEFAULT_MARKDOWN);
     // ... rest unchanged
   }
   ```

2. Export the props interface from `index.ts`

**Dependencies:** Phase 1 (conceptually, but technically independent)

**Verification:**
- Existing behavior unchanged when `initialMarkdown` is undefined
- When `initialMarkdown` is provided, it's used as initial state

---

### Phase 3: Wire Up URL Query Parameter in App.tsx

**Goal:** Parse `?fixture=<id>` from URL and load corresponding fixture.

**Files Affected:**
- `src/App.tsx`

**Key Steps:**
1. Import `TEST_FIXTURES` from test-fixtures module
2. Read query parameter on mount:
   ```typescript
   import { DevBootstrapApp } from './internal/dev';
   import { TEST_FIXTURES } from './internal/dev/test-fixtures';

   function App() {
     const fixtureId = new URLSearchParams(window.location.search).get('fixture');
     const fixture = fixtureId ? TEST_FIXTURES.get(fixtureId) : undefined;

     return <DevBootstrapApp initialMarkdown={fixture?.markdown} />;
   }
   ```

**Dependencies:** Phase 1, Phase 2

**Verification:**
- `http://localhost:5174/` shows DEFAULT_MARKDOWN (unchanged)
- `http://localhost:5174/?fixture=simple-table` shows the simple table
- `http://localhost:5174/?fixture=unknown` shows DEFAULT_MARKDOWN (graceful fallback)

---

### Phase 4: Add Test Helper for Fixture Loading

**Goal:** Provide a clean helper for E2E tests to load fixtures.

**Files Affected:**
- `e2e/helpers/editor-helpers.ts`

**Key Steps:**
1. Add a helper function:
   ```typescript
   /**
    * Navigates to the editor with a specific test fixture loaded.
    *
    * @param page - Playwright page object
    * @param fixtureId - The fixture ID to load (e.g., 'simple-table')
    */
   export async function gotoWithFixture(page: Page, fixtureId: string): Promise<void> {
     await page.goto(`/?fixture=${fixtureId}`);
     await waitForEditorReady(page);
   }
   ```

**Dependencies:** Phase 3

**Verification:**
- Helper compiles without errors
- Used in test files successfully

---

### Phase 5: Unskip and Update Table Navigation Tests

**Goal:** Enable the table navigation tests using the `simple-table` fixture.

**Files Affected:**
- `e2e/table-navigation.spec.ts`

**Key Steps:**
1. Remove `.skip` from the test describe block
2. Update `beforeEach` to use the fixture:
   ```typescript
   test.beforeEach(async ({ page }) => {
     await gotoWithFixture(page, 'simple-table');
   });
   ```
3. Update cell indices in tests since the simple table has different structure:
   - Row 0: Header (th) - Col A, Col B
   - Row 1: Data (td) - A1, B1
   - Row 2: Data (td) - A2, B2

   Cell indices (0-based across all cells):
   - 0: "Col A", 1: "Col B"
   - 2: "A1", 3: "B1"
   - 4: "A2", 5: "B2"

4. Update test expectations:
   - T-N1: Click cell 2 (A1), Tab -> cell 3 (B1). Expect row:1, col:0 -> row:1, col:1
   - T-N2: Click cell 3 (B1), Tab -> cell 4 (A2). Expect row:1, col:1 -> row:2, col:0
   - T-N3: Click cell 3 (B1), Shift+Tab -> cell 2 (A1). Expect row:1, col:1 -> row:1, col:0

**Dependencies:** Phase 4

**Verification:**
- All three table navigation tests pass consistently
- No flakiness due to wiki-link/transclusion interference

---

### Phase 6: Unskip and Update Mermaid Entry Tests

**Goal:** Enable the mermaid entry tests (M-E3, M-E4) using focused fixtures.

**Files Affected:**
- `e2e/mermaid-interactions.spec.ts`

**Key Steps:**
1. Remove `.skip` from M-E3 and M-E4
2. Update M-E3 (ArrowDown into mermaid):
   ```typescript
   test('M-E3: GIVEN cursor at END of paragraph above mermaid WHEN ArrowDown pressed THEN enters code mode with cursor at END', async ({ page }) => {
     // Use focused fixture
     await gotoWithFixture(page, 'mermaid-paragraph-above');

     // Click at end of first paragraph
     const mainEditor = getMainEditorTextbox(page);
     await mainEditor.click();

     // Navigate to end of first paragraph (Ctrl+Home, then End)
     await page.keyboard.press('Control+Home');
     await page.keyboard.press('End');

     // Press ArrowDown to enter mermaid
     await page.keyboard.press('ArrowDown');

     // Assert: Should be in code mode
     const mermaidDiagram = await waitForMermaidDiagram(page);
     await waitForMermaidInCodeMode(mermaidDiagram);

     // Cursor should be at end of mermaid code
     const textarea = getMermaidTextarea(mermaidDiagram);
     const isAtEnd = await isCursorAtEnd(textarea);
     expect(isAtEnd).toBe(true);
   });
   ```

3. Update M-E4 (ArrowUp into mermaid):
   ```typescript
   test('M-E4: GIVEN cursor at START of paragraph below mermaid WHEN ArrowUp pressed THEN enters code mode with cursor at START', async ({ page }) => {
     await gotoWithFixture(page, 'mermaid-paragraph-above');

     // Click to focus editor
     const mainEditor = getMainEditorTextbox(page);
     await mainEditor.click();

     // Navigate to start of last paragraph (Ctrl+End, then Home to line start)
     await page.keyboard.press('Control+End');
     await page.keyboard.press('Home');

     // Press ArrowUp to enter mermaid
     await page.keyboard.press('ArrowUp');

     // Assert: Should be in code mode
     const mermaidDiagram = await waitForMermaidDiagram(page);
     await waitForMermaidInCodeMode(mermaidDiagram);

     // Cursor should be at start of mermaid code
     const textarea = getMermaidTextarea(mermaidDiagram);
     const isAtStart = await isCursorAtStart(textarea);
     expect(isAtStart).toBe(true);
   });
   ```

**Dependencies:** Phase 4

**Verification:**
- M-E3 and M-E4 pass consistently
- Cursor positioning is reliable with focused content

---

## Technical Considerations

### Fixture ID Naming Convention
Use kebab-case identifiers that describe the test scenario:
- `simple-table` - A clean table without special content
- `mermaid-paragraph-above` - Mermaid with navigable content above/below
- `empty-document` - Completely empty (edge case testing)

### Graceful Degradation
If an unknown fixture ID is provided, fall back to `DEFAULT_MARKDOWN`. This ensures:
- Old tests continue to work
- Typos in fixture IDs don't cause cryptic failures

### No Build-Time Dependency
Fixtures are loaded at runtime via URL parsing. No changes to Vite config or build process needed.

### Immutability
All fixture definitions should be `readonly` to prevent accidental modification during tests.

---

## Testing Strategy

### Unit Tests
- `test-fixtures.test.ts` - Verify fixture IDs are unique, markdown is non-empty

### E2E Tests (the goal)
- Table navigation tests run with `simple-table` fixture
- Mermaid entry tests run with `mermaid-paragraph-above` fixture
- Manual verification: navigate to `/?fixture=<id>` in browser

### Regression
- Existing E2E tests that don't specify a fixture continue to use `DEFAULT_MARKDOWN`

---

## Documentation Updates

### Update `ai_input/memory/auto_load/` Files

Add a section about test fixtures to the relevant auto_load file (likely in the dev workflow section):

```markdown
### Test Fixtures for E2E Tests

E2E tests can load focused content via URL query parameter:
```
await page.goto('/?fixture=simple-table');
```

**Available fixtures:**
- `simple-table` - 2x2 table with plain text cells (for table navigation tests)
- `mermaid-paragraph-above` - Mermaid block with paragraphs above/below (for cursor entry tests)

**Adding new fixtures:**
1. Add fixture to `src/internal/dev/test-fixtures.ts`
2. Use `gotoWithFixture(page, 'fixture-id')` helper in tests
```

### JSDoc
All new functions and types should have clear TSDoc comments explaining their purpose.

---

## Open Questions / Decisions Needed

1. **Fixture organization**: Should fixtures be grouped by test file or by content type?
   - **Recommendation**: By content type (simpler, more reusable)

2. **Console logging for unknown fixtures**: Should we log a warning when an unknown fixture ID is provided?
   - **Recommendation**: Yes, during development only (`if (import.meta.env.DEV)`)

3. **Future extensibility**: Should fixtures support more than just markdown (e.g., initial frontmatter)?
   - **Recommendation**: Start simple (markdown only). Add frontmatter support if needed later.

---

## Summary of Files to Create/Modify

| File | Action | Purpose |
|------|--------|---------|
| `src/internal/dev/test-fixtures.ts` | Create | Define fixture types and content |
| `src/internal/dev/index.ts` | Modify | Export test fixtures |
| `src/internal/dev/DevBootstrapApp.tsx` | Modify | Accept `initialMarkdown` prop |
| `src/App.tsx` | Modify | Parse `?fixture=` and pass to DevBootstrapApp |
| `e2e/helpers/editor-helpers.ts` | Modify | Add `gotoWithFixture` helper |
| `e2e/table-navigation.spec.ts` | Modify | Unskip, use fixture |
| `e2e/mermaid-interactions.spec.ts` | Modify | Unskip M-E3/M-E4, use fixture |

---

## Estimated Effort

| Phase | Estimated Time | Risk Level |
|-------|---------------|------------|
| Phase 1: Fixtures module | 15 min | Low |
| Phase 2: DevBootstrapApp props | 10 min | Low |
| Phase 3: URL parsing in App | 10 min | Low |
| Phase 4: Test helper | 5 min | Low |
| Phase 5: Table tests | 20 min | Medium |
| Phase 6: Mermaid tests | 30 min | Medium |
| **Total** | ~90 min | - |

The medium risk for Phases 5-6 is due to potential ProseMirror cursor positioning nuances that may require iteration.
