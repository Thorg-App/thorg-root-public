# Test Fixtures System - Private Analysis Notes

## Code Analysis Summary

### Current Structure
- `DevBootstrapApp` is the main development component used by E2E tests
- It hardcodes `DEFAULT_MARKDOWN` which is 165 lines of complex content
- The complex content includes:
  - Wiki-links (`[[welcome]]`, `[[getting-started]]`)
  - Transclusions (`![[tips-and-tricks]]`, `![[welcome]]`)
  - Tables with wiki-links and transclusions inside cells
  - Multiple mermaid diagrams (7 total, including invalid syntax and empty blocks)
  - Multi-vault test cases

### Why Tests Are Flaky

**Table Navigation Tests (T-N1, T-N2, T-N3):**
- The table in DEFAULT_MARKDOWN (lines 109-115) contains:
  ```markdown
  | line-1 | wiki-link: [[welcome]] and another link: [[getting-started]].  |
  | ![[welcome]]  | and something else with `code here` |
  ```
- Wiki-links have `onClick` handlers (see `DevBootstrapApp.tsx:204-220`)
- Transclusions create nested content with their own event handling
- When clicking a cell to position cursor, these handlers interfere

**Mermaid Entry Tests (M-E3, M-E4):**
- The comment in the code says "requires precise ProseMirror cursor positioning"
- With 165 lines of content and multiple block elements, it's hard to:
  1. Find the paragraph immediately above a mermaid block
  2. Position cursor at END of that paragraph
  3. Press ArrowDown and reliably enter the mermaid
- The multiple mermaid blocks make it ambiguous which one should receive focus

### Design Decisions Made

1. **URL Query Parameter Approach**
   - Simpler than environment variables or special endpoints
   - Works with Playwright's `page.goto()` naturally
   - No changes to Vite or build config needed

2. **Fixture Location: `src/internal/dev/`**
   - Keeps fixtures co-located with DevBootstrapApp
   - Clearly marks them as internal/dev-only
   - Not exported from main library entry point

3. **Props Over Global State**
   - DevBootstrapApp accepts `initialMarkdown` prop
   - No global state or context needed
   - Simple, testable, explicit

4. **Graceful Fallback**
   - Unknown fixture IDs fall back to DEFAULT_MARKDOWN
   - Prevents cryptic failures from typos
   - Maintains backward compatibility

### Implementation Risks

1. **ProseMirror Cursor Positioning for M-E3/M-E4**
   - Even with focused content, ArrowDown/ArrowUp behavior may be inconsistent
   - ProseMirror may not always position cursor exactly at paragraph end/start
   - May need to use `await page.keyboard.press('End')` after clicking to ensure position

2. **Cell Index Calculation**
   - The simple table fixture has different indices than the complex table
   - Tests must be updated with correct indices
   - Off-by-one errors are likely during implementation

3. **Focus Capture by Wiki-Link Components**
   - Need to verify simple-table fixture truly has no wiki-links
   - Even code blocks or emphasis could potentially interfere

### Alternative Approaches Considered

**Option A: Environment Variables**
- `FIXTURE=simple-table npm run test:e2e`
- Pro: No URL parsing needed
- Con: Requires passing env to Vite, less flexible per-test

**Option B: Separate HTML Entry Points**
- `public/fixtures/simple-table.html`
- Pro: Very explicit
- Con: Duplicates HTML setup, maintenance burden

**Option C: Test-Specific Server Routes**
- Express middleware to serve different content
- Pro: Full control
- Con: Way overengineered for this use case

**Chosen: URL Query Parameter (Option current)**
- Best balance of simplicity and flexibility
- Standard web pattern
- No build changes needed

### Post-Implementation Verification Checklist

- [ ] `npm run dev` shows DEFAULT_MARKDOWN (no regression)
- [ ] `/?fixture=simple-table` shows only the simple table
- [ ] `/?fixture=unknown` shows DEFAULT_MARKDOWN (graceful fallback)
- [ ] `npm run test:e2e` runs table navigation tests (no skip)
- [ ] All 3 table navigation tests pass 5 times in a row
- [ ] M-E3 and M-E4 tests pass 5 times in a row
- [ ] No new lint errors
- [ ] TypeScript compilation passes
- [ ] Existing E2E tests still pass

### Notes for M-E3/M-E4 Implementation

The current skipped tests have this comment:
```typescript
// This test requires precise ProseMirror cursor positioning
// which is complex in Playwright. Covered by unit tests.
```

The unit tests mentioned are in `mermaidNavigationPlugin.test.ts`. The E2E tests should:
1. Verify the behavior works end-to-end in real browser
2. Not duplicate the detailed logic testing done in unit tests
3. Focus on user-visible behavior (edit mode entered, cursor position reasonable)

If M-E3/M-E4 prove too flaky even with fixtures, consider:
- Adding a small delay after cursor positioning
- Using `page.keyboard.type()` to type a character, then backspace (forces cursor position)
- Accepting that these tests remain skipped if unit test coverage is sufficient

### Fixture Content Design Principles

1. **Minimal but complete** - Just enough to test the scenario
2. **Self-documenting** - Fixture ID describes what it tests
3. **Isolated** - No shared state between fixtures
4. **Deterministic** - Same content every time, no randomness

### Future Enhancement Ideas (Not for This PR)

1. **Frontmatter support** - Some tests may need specific frontmatter
2. **Fixture factory** - Generate variations programmatically
3. **Fixture validation** - CI check that fixture markdown is valid
4. **Visual regression** - Screenshot tests with specific fixtures
