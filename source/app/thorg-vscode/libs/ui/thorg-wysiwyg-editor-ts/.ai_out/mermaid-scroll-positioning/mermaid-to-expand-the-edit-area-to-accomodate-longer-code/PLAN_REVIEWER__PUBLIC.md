# Plan Review: Smart Scroll Positioning When Exiting Mermaid Edit Mode

## Executive Summary

The plan proposes a solid, well-structured approach to smart scroll positioning using post-scroll adjustment. The architecture is sound (separate calculation logic from DOM manipulation), and the phased implementation is reasonable. However, there are several concerns regarding algorithm correctness, missing edge cases, and the testing strategy that should be addressed before implementation.

**Overall Recommendation: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified. The plan is implementable as-is.

---

## Major Concerns

### 1. Algorithm Edge Case: Cursor Already Visible and Well-Positioned

**Concern:** The algorithm does not account for cases where the cursor is already reasonably well-positioned. If the cursor is at ~40% viewport height (close to center), the algorithm would still calculate a scroll delta to move it to exactly 50%.

**Why:** This could cause unnecessary, jarring scroll adjustments for small movements. Users expect smooth transitions, not pixel-perfect centering every time.

**Suggestion:** Add a "dead zone" threshold (e.g., if cursor is within 35%-65% of viewport, do not adjust):

```typescript
const CENTERING_TOLERANCE = 0.15; // 15% tolerance around center
if (Math.abs(cursorY / viewportHeight - CURSOR_CENTER_RATIO) < CENTERING_TOLERANCE) {
  return 0; // No adjustment needed
}
```

### 2. Missing Exit Method: Exit via Blur (Clicking Outside)

**Concern:** The plan correctly states "Exit via Blur: Should blur trigger scroll adjustment? Recommendation: No" but this is only documented in "Open Questions." The implementation must explicitly handle this.

**Why:** Looking at `MermaidDiagramView.tsx:419-431`, the `handleBlur` function calls `saveCode()` which exits to diagram mode. If we call `smartScrollAfterExit()` in `saveAndExitToDirection()` only, blur exits will NOT trigger scroll adjustment. But if we add it to `saveCode()`, ALL exits (including blur) will scroll.

**Suggestion:** Either:
1. Add a parameter to `saveCode(triggerSmartScroll: boolean)` to control scroll behavior, OR
2. Only call `smartScrollAfterExit()` from `saveAndExitToDirection()` (current plan) - this is correct, just document explicitly that blur does NOT trigger scroll

### 3. Scroll Container Assumption May Be Fragile

**Concern:** The plan assumes scroll container is `.milkdown` or `view.dom.parentElement`:
```typescript
const scrollContainer = view.dom.closest('.milkdown') as HTMLElement ?? view.dom.parentElement;
```

**Why:** This is fragile. The WYSIWYG editor is designed to be embedded in various contexts (VSCode webview, dev bootstrap, etc.). The scroll container could be different.

**Suggestion:** Accept scroll container as an optional parameter or use a more robust detection:
```typescript
// Find the first scrollable ancestor
function findScrollableAncestor(element: HTMLElement): HTMLElement | null {
  let current = element.parentElement;
  while (current) {
    const { overflowY } = getComputedStyle(current);
    if (overflowY === 'auto' || overflowY === 'scroll') {
      return current;
    }
    current = current.parentElement;
  }
  return document.scrollingElement as HTMLElement;
}
```

---

## Simplification Opportunities (PARETO)

### 1. Simplify the Algorithm for Initial Implementation

**Current:** Complex algorithm with tall-diagram threshold, minimum cursor space, diagram-top-visibility compromise.

**Simpler 80% Solution:** For the first iteration, just center the cursor. Users can scroll manually if they want to see more diagram.

```typescript
function calculateScrollAdjustment(cursorY: number, viewportHeight: number): number {
  const targetCursorY = viewportHeight * 0.5;
  return cursorY - targetCursorY;
}
```

**Value:** 80% of the UX benefit with 20% of the complexity. The "tall diagram" logic can be added later if users complain.

### 2. Skip Unit Tests for Phase 1 if Algorithm is Simple

**Current:** Plan proposes unit tests for calculation logic + E2E tests.

**Suggestion:** If we adopt the simple algorithm above, the calculation is trivial (one subtraction). Unit testing a one-liner is over-engineering. Focus on E2E tests which verify the actual user experience.

**Value:** Faster implementation, tests where they matter most (user behavior).

---

## Minor Suggestions

### 1. Consider `scrollIntoView` with Options Instead of `scrollBy`

Modern browsers support:
```typescript
cursorElement.scrollIntoView({ block: 'center', behavior: 'smooth' });
```

This might be simpler than manual calculation, though it has browser support caveats.

### 2. Test File Naming

**Current:** `e2e/mermaid-scroll.spec.ts`

**Suggestion:** Follow existing pattern: `e2e/mermaid-interactions.spec.ts` covers mermaid behaviors. Consider adding scroll tests to existing file or name it `e2e/mermaid-scroll-positioning.spec.ts` for clarity.

### 3. requestAnimationFrame Timing

The plan suggests:
```typescript
view.focus();
requestAnimationFrame(() => {
  smartScrollAfterExit(direction, containerRef.current, view);
});
```

Consider using `setTimeout(fn, 0)` or double-RAF if single RAF is insufficient:
```typescript
requestAnimationFrame(() => {
  requestAnimationFrame(() => {
    smartScrollAfterExit(...);
  });
});
```

This ensures layout has fully settled. Test to verify which is needed.

### 4. Document Edge Case: Very Short Documents

If the document is shorter than the viewport, no scrolling is needed. The algorithm should handle this gracefully (return 0).

---

## Strengths

1. **Post-scroll adjustment approach is correct.** This avoids fighting with ProseMirror's internal scrolling and keeps concerns separated.

2. **Phased implementation is well-structured.** Each phase has clear goals, dependencies, and verification criteria.

3. **Testing strategy covers key scenarios.** Unit tests for calculation + E2E for integration is a good balance.

4. **Rationale section is excellent.** Documenting WHY post-scroll adjustment was chosen (vs modifying scrollIntoView, vs scrollMargin) helps future maintainers.

5. **Open questions are identified upfront.** Smooth vs instant scroll, blur behavior - these are called out for decision before implementation.

6. **Existing codebase patterns are understood.** The plan correctly identifies `MermaidDiagramView.tsx` and the exit flow (`saveAndExitToDirection`).

---

## Questions for Planner

1. **Smooth scroll delay:** With `behavior: 'smooth'`, the scroll animation takes ~300ms. During this time, if the user starts typing, what happens? Should we use instant scroll to avoid race conditions?

2. **Exit via Enter (newline insert):** The plan mentions "Exit via Enter (insert newline)" but looking at the code, plain Enter exits WITHOUT inserting a newline. Only Ctrl+Enter inserts newline. Is this intentional or a documentation error?

3. **Multiple mermaid diagrams:** If there are multiple mermaid diagrams on the page, does the scroll container assumption hold? Or could scrolling one diagram affect visibility of another?

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**
1. Add dead-zone tolerance to avoid micro-adjustments
2. Explicitly document that blur exits do NOT trigger smart scroll
3. Make scroll container detection more robust

**Optional simplifications:**
1. Start with simple center-cursor algorithm; add tall-diagram logic later if needed
2. Skip unit tests if algorithm is trivial
