# Plan Review: Mermaid Auto-Expand Edit Area

## Executive Summary

The plan proposes a clean, CSS-first approach using `field-sizing: content` with an optional JavaScript fallback. This is technically sound and aligns well with KISS/PARETO principles. The approach correctly identifies that VSCode webview uses Chromium, making the CSS-only solution sufficient for the primary use case (approximately 85% coverage). The test strategy is comprehensive but could be simplified.

**Recommendation: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified. The plan is technically sound and implementable.

---

## Major Concerns

### 1. Test M-AE4/M-AE5 Screenshot Tests May Be Overkill

**Concern**: Visual regression screenshot tests for height behavior add maintenance burden without proportional value.

**Why**: Height assertions (numerical checks) are more deterministic and less brittle than screenshot comparisons. Screenshots change with font rendering, browser versions, and minor CSS changes unrelated to the feature.

**Suggestion**: Replace screenshot tests with assertion-based tests:
- Assert `scrollHeight === clientHeight` (no internal scrollbar)
- Assert `height >= minHeight` (floor preserved)
- Assert `height > thresholdForLongCode` (expansion works)

Screenshot tests should be reserved for complex visual layouts (tables, wiki-links rendering), not single-property verification.

### 2. Phase 2 JavaScript Fallback - Premature

**Concern**: Plan suggests deferring Phase 2, but then provides detailed implementation anyway.

**Why**: If Phase 2 is truly optional (and it is, given VSCode Chromium usage), the detailed implementation code in the plan adds cognitive load without value.

**Suggestion**: Either:
- Remove Phase 2 entirely from the plan (decision already made: CSS-only is sufficient)
- Or clearly mark Phase 2 as "DEFERRED - implement only if Safari support becomes a requirement"

---

## Simplification Opportunities (PARETO)

### 1. Remove `resize: vertical` Interaction Concern

**Current**: Plan notes "Conflicts with `resize: vertical`... or keep for manual override"

**Simpler**: Remove `resize: vertical` when using `field-sizing: content`. They serve the same purpose (user controls height), and keeping both creates ambiguity. `field-sizing: content` is strictly better UX because it auto-sizes.

**Value**: Clearer CSS, no interaction edge cases.

### 2. Consolidate Test File Location

**Current**: Plan suggests creating `e2e/mermaid-auto-expand.spec.ts`

**Simpler**: Add tests to existing `e2e/mermaid-interactions.spec.ts` under a new `describe` block. The file already has mermaid entry/exit tests; height behavior is related.

**Value**: Fewer files, easier discovery, shared setup.

### 3. Skip CSS Variable for Min Height

**Current**: Plan suggests `--thorg-mermaid-edit-min-height: 180px`

**Simpler**: The existing `min-height: 180px` in `.mermaidDiagramTextarea` is already working. CSS variables are for theming; min-height is unlikely to need theming.

**Value**: Less indirection. Add the variable later if theming need arises.

---

## Minor Suggestions

1. **Test Data**: The plan mentions "Use the provided long mermaid code from task context" but doesn't include the actual code. Include a representative example (15+ lines) in the plan or test file for reproducibility.

2. **Container Height Check (M-AE2)**: The test "After exit, diagram shows natural height" should verify that the container height is approximately the SVG height, not just "different from edit mode height." Use `svgBoundingClientRect.height` for comparison.

3. **Edge Case - Empty Code Block**: Plan mentions this uses minimum height (correct), but no explicit test case is defined. Consider adding a test or noting it's covered by M-AE3.

---

## Strengths

1. **Correct Technical Choice**: `field-sizing: content` is the right modern CSS solution for this problem. The plan correctly identifies browser support and the VSCode Chromium environment.

2. **KISS Alignment**: CSS-only for 80%+ coverage is a textbook 80/20 decision.

3. **Comprehensive Test Coverage**: The test matrix (M-AE1 through M-AE5) covers the core behaviors. The helper functions (`getMermaidTextareaHeight`, `isMermaidTextareaScrollable`) are reusable.

4. **Risk Assessment**: The plan correctly identifies low-probability risks and appropriate mitigations.

5. **Existing Pattern Alignment**: The proposed test helpers follow the pattern already established in `editor-helpers.ts`.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions

1. **Remove screenshot tests** - Replace M-AE4/M-AE5 with assertion-based height checks
2. **Decide on Phase 2** - Either remove the detailed JS implementation or explicitly mark as deferred

### Optional Improvements (Not Blocking)

- Remove `resize: vertical` from CSS
- Add tests to existing `mermaid-interactions.spec.ts` instead of new file
- Skip the CSS variable for now

---

## Files Referenced

| File | Path |
|------|------|
| Mermaid CSS | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/mermaidDiagram.css` |
| Mermaid View | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/MermaidDiagramView.tsx` |
| Editor Variables | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` |
| E2E Helpers | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/helpers/editor-helpers.ts` |
| Mermaid E2E Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/mermaid-interactions.spec.ts` |
