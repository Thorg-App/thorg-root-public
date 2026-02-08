# Plan Review

## Executive Summary

The plan correctly identifies a serious problem - tests that reimplement production logic locally and then test those reimplementations, providing false confidence. The solution is sound: delete the reimplementation tests, keep the pure function tests, and rely on comprehensive E2E coverage for component behavior. However, the plan needs minor clarification around verification steps and could benefit from explicit confirmation of what the production code actually exports.

## Critical Issues (BLOCKERS)

None. The plan is fundamentally sound.

## Major Concerns

- **Concern**: Plan assumes E2E coverage is comprehensive without explicit verification mapping
  - **Why**: The plan lists E2E tests (M-E1 through M-N3) but does not explicitly map deleted unit test behaviors to their E2E counterparts. If an E2E test is missing or flaky, we lose coverage silently.
  - **Suggestion**: Phase 1 should produce a verification matrix showing each deleted unit test behavior mapped to its E2E counterpart. This is documentation, not code, but ensures the deletion is informed.

- **Concern**: No verification that deleted local functions match production implementations
  - **Why**: The plan correctly identifies that local reimplementations are being tested instead of production code, but does not verify whether the reimplementations were even correct. If a local reimplementation differs from production, the tests were actually testing wrong behavior.
  - **Suggestion**: Before deletion, do a quick spot-check that the deleted local functions (e.g., `shouldSaveOnKeyDown`, `insertNewlineAtCursor`) match the production code. If they differ, document this as evidence the tests were providing false confidence.

## Simplification Opportunities (PARETO)

- **Phases 2-4 could be a single phase**: The plan breaks deletion into Phase 2 (delete tests), Phase 3 (delete utilities), Phase 4 (update header). This is overly granular for what is essentially "clean up the file." A single phase with a clear before/after would be simpler.
  - **Value**: Reduces plan overhead, same outcome.

- **Line number references will shift**: The plan references specific line numbers for deletion (e.g., "Delete lines 45-78"). As deletions occur, subsequent line numbers become invalid.
  - **Recommendation**: Delete in reverse order (highest line numbers first) OR delete by section name rather than line number.

## Minor Suggestions

1. **Phase 1 verification command**: The plan says "Run `npm run test:e2e` to confirm E2E tests pass" but should also include `npm run test` to ensure the existing unit tests (the ones we are keeping) pass before we start deleting.

2. **Mention `shouldExitOnArrowKey` is already covered by unit tests**: The plan correctly identifies `shouldExitOnArrowKey` as a kept test (lines 760-839), but should note this is the same function called from `handleKeyDown` in production, ensuring we are not losing coverage of arrow key exit logic.

3. **File line count estimate**: The plan estimates ~180 lines remaining. Based on the actual test file:
   - `isOnFirstLine`: lines 657-699 = 42 lines
   - `isOnLastLine`: lines 701-754 = 53 lines
   - `shouldExitOnArrowKey`: lines 760-839 = 79 lines
   - Plus imports and header: ~20 lines
   - **Total: ~194 lines** - close enough, but worth noting for verification.

## Strengths

1. **Correct diagnosis**: The plan accurately identifies the root cause - tests that define and test local functions instead of calling production exports. The example "A test called 'WHEN Enter is pressed without modifiers THEN should save' doesn't test the component - it tests a local function `shouldSaveOnKeyDown`" perfectly captures the problem.

2. **Clean table of deletions**: The "What Should Be Deleted" table clearly identifies each section, its line range, and why it should be deleted. This is actionable and easy to verify.

3. **E2E coverage is genuinely comprehensive**: The Playwright tests in `e2e/mermaid-interactions.spec.ts` cover:
   - Entry: toggle button (M-E1), double-click (M-E2), ArrowDown from above (M-E3), ArrowUp from below (M-E4)
   - Exit: toggle (M-X1), Escape (M-X2), Enter (M-X3), ArrowUp on first line (M-X4), ArrowDown on last line (M-X5), ArrowUp in middle (M-X6), blur (M-X7)
   - Newline: Ctrl+Enter (M-N1), Meta+Enter (M-N2), Shift+Enter (M-N3)
   - Auto-expand: multiple scenarios (M-AE1 through M-AE3)

4. **Testing strategy is sound**: Pure functions (`isOnFirstLine`, `isOnLastLine`, `shouldExitOnArrowKey`) are unit tested. Component behavior is E2E tested. This is the correct separation.

5. **Risk mitigation is addressed**: The plan acknowledges the risk of deleting tests that catch bugs and mitigates by relying on E2E coverage.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Recommended revisions before execution:**

1. Add a verification matrix in Phase 1 mapping deleted behaviors to E2E tests.
2. Consolidate Phases 2-4 into a single deletion phase.
3. Specify that deletions should occur in reverse line order (or by section name) to avoid line number drift.
4. Run both `npm run test` and `npm run test:e2e` in Phase 1 and Phase 5 for complete verification.

These are minor refinements. The plan is sound and should proceed.
