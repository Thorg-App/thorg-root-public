# Plan Review: Transclusion Styling in Table Cells

## Executive Summary

The plan proposes a CSS-only solution that achieves the immediate visual goal (fill cell, use cell border) but **does not address the explicit user requirement to "refactor the transcluded card into multiple components"** for flexible design iteration. The CSS approach is appropriate for the visual changes but leaves the React component monolithic, which contradicts the DRY/flexibility rationale the user provided.

## Critical Issues (BLOCKERS)

### 1. Explicit Requirement Not Addressed
- **Issue:** User explicitly stated: "refactor the transcluded card into multiple components so that those components can be re-combined in a way that fits better with the flexible design"
- **Impact:** The plan does not refactor `StandardTransclusionView.tsx` at all. The user wants component composition (Header, ContentArea, TabBar as separate composable pieces), not just CSS context switches.
- **Recommendation:** The plan must include React component refactoring. Proposal:
  - Extract `TransclusionHeader` component (decorative lines + source pill)
  - Extract `TransclusionTabBar` component
  - Extract `TransclusionContentArea` component (or rename existing `TabContent`)
  - Create a `TransclusionCard` wrapper that composes them (default "card" appearance)
  - This allows table-cell context to compose them differently (e.g., minimal header variant)

### 2. User's DRY Rationale Misunderstood
- **Issue:** User said "very much FOLLOWs DRY as we will be iterating on design". This implies they want reusable building blocks for experimentation, not just shared CSS variables.
- **Impact:** CSS-only approach locks in a fixed relationship between elements. Future design iterations (e.g., "show only pill in table, full header elsewhere") require CSS hacks or duplicating JSX.
- **Recommendation:** Component refactoring enables DRY iteration - swap compositions without duplicating markup.

## Major Concerns

### 1. CSS `:has()` Selector Assumption
- **Concern:** Plan assumes `td:has(> p > .standardTransclusion)` will match. This depends on ProseMirror's DOM structure for block nodes inside table cells being exactly `td > p > .standardTransclusion`.
- **Why:** If the transclusion is block-level (`display: block`), ProseMirror may not wrap it in a `<p>`. The actual DOM structure should be verified.
- **Suggestion:** Before finalizing selectors, inspect actual DOM in dev bootstrap with a table containing transclusion.

### 2. `!important` Usage
- **Concern:** Plan uses `padding: 0 !important;` on table cells. This is a code smell and can cause specificity wars.
- **Why:** Violates principle of avoiding CSS hacks. If specificity is an issue, use more specific selectors.
- **Suggestion:** Use `.ProseMirror table td:has(.standardTransclusion)` for higher specificity instead of `!important`.

### 3. No Component-Level Testability
- **Concern:** CSS-only changes are tested via visual inspection only. Component refactoring would enable unit tests for composition logic.
- **Why:** "Manual visual testing" as primary strategy doesn't scale for iteration.
- **Suggestion:** With component extraction, Storybook stories can document each composition (card variant, table-cell variant).

## Simplification Opportunities (PARETO)

The CSS-only approach is actually too simple - it doesn't deliver the full value the user requested (component flexibility). However, the following simplifications apply to the recommended component refactoring:

| Current Approach | Simpler Alternative | Value |
|-----------------|---------------------|-------|
| Detect context via CSS selectors | Use React Context to pass `variant: 'card' \| 'table-cell'` | Components explicitly know their context; clearer than CSS inference |
| Three phases with optional Phase 2/3 | Single phase: extract components + add CSS overrides | Faster iteration, single PR |

**Note:** I am NOT suggesting React context detection is simpler than CSS detection. The component refactoring is needed regardless. Once components exist, how they receive context (CSS vs props) is a secondary decision.

## Minor Suggestions

1. **CSS Variable for Table-Cell Padding**: Instead of hardcoding `8px 10px`, introduce `--thorg-editor-transclusion-table-padding` for consistency.

2. **Storybook Story**: Add a story for "Transclusion in Table Cell" to document the expected appearance.

3. **Consider Cell Content Alignment**: When transclusion fills the cell, vertical alignment (top/middle) may matter. Worth noting in plan.

## Strengths

1. **Correct Understanding of Visual Goal**: The plan accurately describes what the user wants visually (fill cell, no card border, keep header/background).

2. **Low-Risk CSS Changes**: The CSS modifications are isolated and easily reversible.

3. **Browser Support Analysis**: Good justification for `:has()` selector usage with specific browser versions.

4. **Rollback Plan**: Clear and simple rollback path.

5. **Phased Approach**: Breaking into phases (even if scope needs adjustment) shows good planning discipline.

6. **Attention to Nested Transclusions**: Plan considers nested transclusions in tables, which is thorough.

## Questions for Clarification

#QUESTION_FOR_HUMAN: The user asked to "refactor the transcluded card into multiple components." The current plan is CSS-only with no component refactoring.

Options:
1. **Require component refactoring** (as user explicitly requested) - expands scope but delivers full value
2. **Defer component refactoring** - do CSS-only now, refactor later (violates explicit ask)
3. **Clarify with user** - confirm whether CSS-only is acceptable for V1

Which approach should the plan take?

## Verdict

- [ ] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [x] NEEDS REVISION
- [ ] REJECTED

**Rationale:** The plan does not address the explicit user requirement for component refactoring. The CSS approach handles the visual goal but ignores the architectural goal (composable components for flexible design iteration). The plan must be revised to include component extraction or the PLANNER must document why the explicit user requirement is being deferred/rejected.

---

## Recommended Plan Changes

### Add Phase 0: Component Extraction

**Goal:** Refactor `StandardTransclusionView` into composable pieces.

**File:** `StandardTransclusionView.tsx`

**Extracted Components:**

```
src/internal/plugins/standard-transclusion/
  StandardTransclusionView.tsx (orchestrator - uses card composition)
  components/
    TransclusionHeader.tsx (decorative lines + source pill)
    TransclusionTabBar.tsx (multi-note tabs)
    TransclusionStatusMessage.tsx (loading/error/notFound messages)
    TransclusionContent.tsx (nested editor wrapper)
```

**Benefits:**
- Each piece can be styled independently
- Table-cell context can use different composition (e.g., compact header)
- Aligns with user's DRY rationale for design iteration
- Storybook can document each component

### Revise Phase 1: Add Context Awareness

After component extraction, add a mechanism for components to know their rendering context:
- Option A: CSS class on container (`.standardTransclusion--in-table`)
- Option B: React Context providing `variant`
- Option C: Keep CSS descendant selectors (as planned)

Option C (CSS selectors) is fine for V1 if components are extracted first.
