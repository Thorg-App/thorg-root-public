# Plan Review: Test Fixtures System

## Executive Summary

The plan is well-structured and technically sound. It correctly identifies the root cause (complex DEFAULT_MARKDOWN with wiki-links/transclusions interfering with test reliability) and proposes an appropriate solution (URL-based fixture loading). The approach is KISS-compliant, uses existing patterns, and delivers clear value with minimal complexity.

## Critical Issues (BLOCKERS)

None identified.

## Major Concerns

### 1. Duplicate Fixture Definition

- **Concern:** Phase 1 defines `mermaid-paragraph-above` and `mermaid-paragraph-below` as separate fixtures, but the plan notes "Same content as above - cursor position differs in test"
- **Why:** This violates DRY. If the content is identical, there should be ONE fixture.
- **Suggestion:** Use a single `mermaid-with-paragraphs` fixture for both M-E3 and M-E4. The cursor positioning is a test concern, not a fixture concern.

### 2. M-E3/M-E4 Test Implementation Complexity

- **Concern:** Phase 6 implementation details show complex keyboard navigation (`Control+Home`, `End`, `ArrowDown`) to position cursor. This approach may still be flaky because:
  - ProseMirror cursor positioning after keyboard commands depends on content structure
  - The tests are testing "cursor at END of paragraph above mermaid" but the navigation assumes content structure
- **Why:** The plan acknowledges "medium risk due to potential ProseMirror cursor positioning nuances" but doesn't address mitigation.
- **Suggestion:** Consider whether these specific E2E tests add value beyond the existing unit tests (`mermaidNavigationPlugin.test.ts`). The skip comment in the current code says "The behavior IS tested by mermaidNavigationPlugin.test.ts at the unit level." If unit coverage is sufficient, consider keeping M-E3/M-E4 skipped or simplifying them to smoke-test level.

## Simplification Opportunities (PARETO)

### 1. Skip M-E3/M-E4 for Now

- **Current approach:** Full implementation of M-E3/M-E4 E2E tests (estimated 30 min, medium risk)
- **Simpler alternative:** Focus on table navigation tests only; keep M-E3/M-E4 skipped since they have unit test coverage
- **Value:** Reduces scope by ~33% effort, avoids the riskiest part of the plan. Table navigation tests have no unit test equivalent mentioned, making them higher priority.

### 2. Inline Fixture Helper

- **Current approach:** New `gotoWithFixture` helper function in `editor-helpers.ts`
- **Simpler alternative:** Direct URL construction in tests: `await page.goto('/?fixture=simple-table'); await waitForEditorReady(page);`
- **Value:** One fewer abstraction. The helper is 2 lines - not worth abstracting. If fixture loading becomes more complex later, then abstract.

**Recommendation:** Keep the helper but make it a 2-liner without the wrapper:
```typescript
export const gotoWithFixture = (page: Page, fixtureId: string) =>
  page.goto(`/?fixture=${fixtureId}`).then(() => waitForEditorReady(page));
```

## Minor Suggestions

1. **Fixture ID validation:** The plan mentions logging unknown fixture IDs in dev mode. Consider using TypeScript literal types for fixture IDs to catch typos at compile time:
   ```typescript
   export type FixtureId = 'simple-table' | 'mermaid-with-paragraphs';
   export const TEST_FIXTURES: ReadonlyMap<FixtureId, TestFixture>;
   ```

2. **Unit test for fixtures:** The plan mentions `test-fixtures.test.ts` to verify fixture IDs are unique. This is defensive but likely overkill - TypeScript Map already prevents duplicate keys. Consider if this test adds value.

3. **Phase 5 cell index comments:** The plan calculates cell indices (0-5) for the simple table. These magic numbers should be named constants or comments in the actual test code to explain the mapping.

## Strengths

1. **Clear problem statement:** The plan correctly identifies why tests are flaky (wiki-link click handlers in table cells).

2. **Minimal changes to existing code:** DevBootstrapApp gets one optional prop, App.tsx gets 3 lines. The solution doesn't over-engineer.

3. **Runtime-only approach:** No build config changes, no new dependencies. Just URL parsing and conditional props.

4. **Graceful degradation:** Unknown fixture IDs fall back to DEFAULT_MARKDOWN, maintaining backward compatibility.

5. **Phased approach with verification:** Each phase has clear deliverables and verification criteria.

6. **Immutability:** Fixtures are `readonly` - good defensive design.

7. **Follows existing patterns:** Uses the same E2E helper structure already established in `editor-helpers.ts`.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**

1. Merge `mermaid-paragraph-above` and `mermaid-paragraph-below` into a single `mermaid-with-paragraphs` fixture.

**Recommended (but not blocking):**

2. Consider implementing only Phase 1-5 (table tests) initially. Phase 6 (mermaid entry tests M-E3/M-E4) can be a follow-up if table tests pass reliably and there's appetite for the additional complexity.

---

**PLAN APPROVED WITH MINOR REVISIONS**
