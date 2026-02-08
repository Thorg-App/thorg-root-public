# Plan Feedback Response - Iteration 1

## Summary

Reviewed all four feedback points from PLAN_REVIEWER. Decision breakdown: 1 ACCEPT, 2 PARTIAL, 1 REJECT.

---

## Feedback Point 1: Incomplete Test File Inventory

**Reviewer Concern:** Plan lists only 4 test files but codebase has 11 test files. Several additional test files render `ThorgMarkdownEditor` and need updates.

**Decision: ACCEPT**

**Rationale:**
I verified the claim by running a grep for `ThorgMarkdownEditor` across all `.test.tsx` files. The reviewer is correct - there are 6 test files that render `ThorgMarkdownEditor`, not 4:

1. `src/external/ThorgMarkdownEditor.test.tsx` (listed)
2. `src/internal/dev/DevBootstrapApp.test.tsx` (listed)
3. `src/test/usecase/bracket-escaping.test.tsx` (MISSING)
4. `src/test/usecase/mermaid-integration.test.tsx` (MISSING)
5. `src/test/usecase/mermaid-navigation.test.tsx` (MISSING)
6. `src/internal/plugins/html-elements/htmlElements.integration.test.tsx` (MISSING)

Each of the missing test files renders `ThorgMarkdownEditor` directly (not through the test helper) and only provides `inMarkdown` and `onUserEdit` props. They will fail to compile after the interface change.

**Action:** Added Phase 6.6 to audit and update all test files.

---

## Feedback Point 2: Remove NoteFrontmatter Re-export

**Reviewer Concern:** Re-exporting `NoteFrontmatter` from the barrel file creates a second source of truth. Consumers should import from `@thorg/core-data-only` directly.

**Decision: PARTIAL (ACCEPT removing the re-export, ADD documentation)**

**Rationale:**
The reviewer's DRY argument is valid - re-exporting creates coupling and maintenance burden. However, completely removing without guidance leaves consumers guessing.

The compromise:
- Remove Phase 5 (no re-export from barrel)
- Add JSDoc documentation on the `inFrontmatter` prop pointing to the correct import

This follows the principle of **explicit is better than implicit** - the type comes from a different package, and consumers should import it from there.

**Action:** Removed Phase 5, added documentation requirement to Phase 2.

---

## Feedback Point 3: Merge Phases 2-4 into Single Atomic Change

**Reviewer Concern:** Three separate phases for interface changes means multiple intermediate broken states. Combining them reduces context switching.

**Decision: PARTIAL (Merge 2 and 3, keep 4 separate)**

**Rationale:**
- Phases 2 and 3 both modify `ThorgMarkdownEditor.tsx` and are tightly coupled (adding a prop that's immediately used in output). Merging makes sense.
- Phase 4 is conceptually distinct - it's about the **internal** usage of `inFrontmatter.id`, not the interface definition. Keeping it separate:
  1. Makes the plan easier to follow (interface change vs. internal wiring)
  2. Allows verification that the interface is correct before internal wiring
  3. Follows SRP - Phase 2+3 is "define the contract", Phase 4 is "use the contract internally"

The intermediate state between Phase 2+3 and Phase 4 is not "broken" - it compiles, just doesn't use frontmatter.id yet. This is acceptable for a short-lived intermediate state.

**Action:** Merged Phases 2 and 3 into "Phase 2: Update Editor Interfaces". Phase 4 (now Phase 3) remains separate.

---

## Feedback Point 4: Single testHelpers.ts Instead of fixtures/ Directory

**Reviewer Concern:** Creating `fixtures/` directory with two single-export files adds navigation overhead. A single `testHelpers.ts` is simpler.

**Decision: REJECT**

**Rationale:**
1. **SRP:** Test frontmatter fixtures and mock resolvers are different concerns. Combining them violates SRP.
2. **Scalability:** The `fixtures/` pattern is standard and scales better. As more test utilities are needed (e.g., mock OutFactory, test markdown constants), individual files prevent a single bloated `testHelpers.ts`.
3. **Discoverability:** `fixtures/testFrontmatter.ts` is self-documenting. A `testHelpers.ts` with mixed concerns requires reading the file to understand what's available.
4. **Low overhead:** Two files in a directory is not significant navigation overhead with modern IDEs.

The 80/20 argument could go either way here, but I favor the slightly more structured approach because:
- Test utilities tend to grow over time
- The cost now is minimal (2 files vs 1)
- The benefit is cleaner organization as the test suite grows

**Action:** No change - keeping `src/test/fixtures/` structure.

---

## Updated Plan Summary

| Original Phase | New Phase | Change |
|----------------|-----------|--------|
| Phase 1: Add Dependency | Phase 1 | No change |
| Phase 2: Update ThorgEditorProps | Phase 2 | Merged with Phase 3, added JSDoc requirement |
| Phase 3: Update UserEdit | - | Merged into Phase 2 |
| Phase 4: Replace currentNoteId | Phase 3 | Renumbered |
| Phase 5: Update barrel export | - | REMOVED |
| Phase 6: Update Test Files | Phase 4 | Renumbered, added 6.6 for additional test files |

---

## Reviewer Acknowledgment

The reviewer correctly identified a significant gap in the test file inventory. This was a valuable catch that would have caused compilation failures during implementation. The other suggestions were thoughtfully considered but partially or fully rejected based on KISS, SRP, and scalability principles.
