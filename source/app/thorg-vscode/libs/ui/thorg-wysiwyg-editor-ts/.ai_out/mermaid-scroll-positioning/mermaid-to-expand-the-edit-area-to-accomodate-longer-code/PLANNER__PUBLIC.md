# Implementation Plan: Smart Scroll Positioning When Exiting Mermaid Edit Mode

## 1. Problem Understanding

### Goal
After exiting mermaid edit mode (via ArrowDown on last line, ArrowUp on first line, etc.), scroll the viewport so that the cursor position is approximately centered on screen, providing better context for continued editing.

### Key Constraints
- Current behavior: ProseMirror's `scrollIntoView()` only ensures cursor is visible (minimal scroll)
- Must work for both "above" and "below" exit directions
- Must be testable with Playwright
- Exit via blur (clicking outside) should NOT trigger smart scroll

### Assumptions
- The viewport scrolling context is the first scrollable ancestor (detected dynamically)
- The diagram node DOM element is accessible via the component's `containerRef`
- Exit direction "below" is the primary use case (navigating down after editing)

---

## 2. High-Level Architecture

### Approach: Post-Scroll Adjustment

Rather than modifying ProseMirror's scroll behavior, we add a **post-scroll adjustment** after the cursor is placed. This is simpler and avoids interfering with ProseMirror internals.

```
Exit Edit Mode (keyboard navigation only)
    |
    v
saveAndExitToDirection() --> moveProseMirrorCursor(direction)
                                  |
                                  v
                            setSelection + scrollIntoView (default ProseMirror behavior)
                                  |
                                  v
                            smartScrollAfterExit() [NEW]
                                  |
                                  v
                            Check if cursor in dead zone (35%-65% viewport)
                                  |
                            /           \
                       YES /             \ NO
                          v               v
                     No scroll      Calculate scroll to center cursor
                                          |
                                          v
                                    Apply instant scroll adjustment
```

### Components Affected
- `MermaidDiagramView.tsx` - Add scroll adjustment logic after cursor movement

### Key Interfaces

```typescript
/**
 * Calculates and applies smart scroll positioning after exiting mermaid edit mode.
 * Only called for keyboard navigation exits (NOT blur/click-outside).
 *
 * @param editorView - ProseMirror editor view
 * @param scrollContainer - Optional explicit scroll container (auto-detected if not provided)
 */
function smartScrollAfterExit(
  editorView: EditorView,
  scrollContainer?: HTMLElement | null
): void

/**
 * Finds the first scrollable ancestor element.
 * Falls back to document.scrollingElement if no scrollable ancestor found.
 */
function findScrollableAncestor(element: HTMLElement): HTMLElement

/**
 * Calculates scroll delta to center cursor, with dead-zone tolerance.
 * Returns 0 if cursor is already within 35%-65% of viewport (no adjustment needed).
 */
function calculateScrollAdjustment(
  cursorY: number,
  viewportHeight: number
): number
```

---

## 3. Implementation Phases

### Phase 1: Implement Scroll Utility Functions

**Goal:** Create utility functions for scroll calculation and container detection.

**Key Steps:**
1. Create `src/internal/plugins/mermaid/mermaidScrollUtils.ts`
2. Implement `findScrollableAncestor()`:
   - Walk up parent chain checking `overflowY` style
   - Return first element with `auto` or `scroll`
   - Fallback to `document.scrollingElement`
3. Implement `calculateScrollAdjustment()`:
   - Calculate cursor position as ratio of viewport height
   - Return 0 if cursor in dead zone (35%-65%)
   - Otherwise return delta to center cursor at 50%

**Dependencies:** None

**Verification:**
- Manual code review (algorithm is trivial, no unit tests needed)

### Phase 2: Implement Smart Scroll Function

**Goal:** Create the function that applies the scroll adjustment.

**Key Steps:**
1. Add `smartScrollAfterExit()` function in the utility file
2. Get cursor Y position via ProseMirror's `coordsAtPos()` on selection head
3. Find scroll container via `findScrollableAncestor()`
4. Get viewport height from scroll container
5. Call `calculateScrollAdjustment()`
6. If delta is non-zero, apply scroll via `scrollBy()` with `behavior: 'instant'`

**Dependencies:** Phase 1

**Verification:**
- Manual testing: exit mermaid edit mode and verify scroll behavior

### Phase 3: Integrate into Exit Flow

**Goal:** Call the smart scroll function when exiting mermaid edit mode via keyboard.

**Key Steps:**
1. Modify `moveProseMirrorCursor()` in `MermaidDiagramView.tsx`
2. After `view.focus()`, use `requestAnimationFrame` to call `smartScrollAfterExit()`
3. Pass only `view` - scroll container will be auto-detected

**Integration Point:** Only in `moveProseMirrorCursor()`, which is called from `saveAndExitToDirection()`. This ensures blur exits (which call `saveCode()` directly) do NOT trigger smart scroll.

**Dependencies:** Phase 2

**Verification:**
- Exit via ArrowDown on last line - scroll adjusts (if cursor outside dead zone)
- Exit via ArrowUp on first line - scroll adjusts (if cursor outside dead zone)
- Exit via blur (click outside) - NO scroll adjustment
- Cursor already centered - no scroll adjustment

### Phase 4: Add E2E Tests

**Goal:** Automated verification of scroll behavior.

**Key Steps:**
1. Add test cases in `e2e/mermaid-scroll-positioning.spec.ts` (new file)
2. Test scenarios using Playwright's `evaluate()` to measure scroll positions

**Dependencies:** Phase 3

**Verification:**
- All E2E tests pass
- Tests are stable across viewport sizes

---

## 4. Algorithm: Scroll Adjustment Calculation

### Constants
```typescript
const DEAD_ZONE_MIN = 0.35;  // 35% from top
const DEAD_ZONE_MAX = 0.65;  // 65% from top
const TARGET_RATIO = 0.50;   // Center of viewport
```

### Algorithm (Pseudocode)
```
FUNCTION calculateScrollAdjustment(cursorY, viewportHeight):
  cursorRatio = cursorY / viewportHeight

  // Dead zone check - cursor already reasonably positioned
  IF cursorRatio >= DEAD_ZONE_MIN AND cursorRatio <= DEAD_ZONE_MAX:
    RETURN 0  // No adjustment needed

  // Calculate delta to center cursor
  targetCursorY = viewportHeight * TARGET_RATIO
  scrollDelta = cursorY - targetCursorY

  RETURN scrollDelta
```

### Edge Cases
1. **Cursor in dead zone (35%-65%)**: Return 0, no scroll needed
2. **Cursor above dead zone (<35%)**: Scroll up (negative delta)
3. **Cursor below dead zone (>65%)**: Scroll down (positive delta)
4. **Very short document**: Browser will clamp scroll to bounds (no special handling needed)

### PARETO Note
This is the simple "center cursor" algorithm. If user feedback indicates tall diagrams need special handling (showing diagram top + cursor at bottom), that logic can be added later. For 80% of cases, centering the cursor is sufficient.

---

## 5. Technical Considerations

### Getting Cursor Position
```typescript
const sel = view.state.selection;
const coords = view.coordsAtPos(sel.head);
const cursorY = coords.top;
```

### Robust Scroll Container Detection
```typescript
function findScrollableAncestor(element: HTMLElement): HTMLElement {
  let current = element.parentElement;
  while (current) {
    const { overflowY } = getComputedStyle(current);
    if (overflowY === 'auto' || overflowY === 'scroll') {
      return current;
    }
    current = current.parentElement;
  }
  return document.scrollingElement as HTMLElement ?? document.documentElement;
}
```

### Instant Scrolling (Not Smooth)
Using instant scroll to avoid race conditions where user starts typing during smooth scroll animation:
```typescript
scrollContainer.scrollBy({
  top: scrollDelta,
  behavior: 'instant'
});
```

### Timing
Call scroll adjustment after `view.focus()` to ensure layout is stable:
```typescript
view.focus();
requestAnimationFrame(() => {
  smartScrollAfterExit(view);
});
```

---

## 6. Testing Strategy

### Unit Tests
**SKIP** - The calculation function is a trivial one-liner (subtract and check range). Unit testing this provides no value. E2E tests verify the actual user experience.

### E2E Tests (`e2e/mermaid-scroll-positioning.spec.ts`)

| Test Case | Description |
|-----------|-------------|
| Cursor below dead zone | GIVEN mermaid diagram WHEN exit via ArrowDown AND cursor is below 65% THEN cursor scrolls to approximately center |
| Cursor above dead zone | GIVEN mermaid diagram WHEN exit via ArrowUp AND cursor is above 35% THEN cursor scrolls to approximately center |
| Cursor in dead zone | GIVEN mermaid diagram WHEN exit AND cursor is between 35%-65% THEN no scroll adjustment |
| Exit via blur | GIVEN mermaid diagram WHEN exit via click outside THEN no scroll adjustment |

### Manual Test Checklist
- [ ] Exit with cursor far from center: scroll adjusts to center
- [ ] Exit with cursor near center: no scroll adjustment
- [ ] Exit by clicking elsewhere: no scroll adjustment
- [ ] Rapid keyboard exits: no stacking/queuing of scrolls

---

## 7. File Changes Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `src/internal/plugins/mermaid/mermaidScrollUtils.ts` | NEW | Scroll utilities: `findScrollableAncestor`, `calculateScrollAdjustment`, `smartScrollAfterExit` |
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | MODIFY | Add `smartScrollAfterExit()` call in `moveProseMirrorCursor()` |
| `e2e/mermaid-scroll-positioning.spec.ts` | NEW | E2E tests for scroll behavior |

---

## 8. Important Behaviors (Explicit Documentation)

### Exit Methods and Scroll Behavior

| Exit Method | Triggers Smart Scroll? | Rationale |
|-------------|------------------------|-----------|
| ArrowDown on last line | YES | Keyboard navigation, user expects to continue editing |
| ArrowUp on first line | YES | Keyboard navigation, user expects to continue editing |
| Click outside (blur) | NO | User explicitly moved focus elsewhere; respect their scroll position |
| Tab out | NO | Similar to blur - user is moving focus elsewhere |

### Why NO scroll on blur?
When a user clicks somewhere else in the document, they have intentionally moved to that location. Scrolling would be disorienting and fight against their explicit action.

---

## 9. Decisions Made

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Scroll behavior | `instant` | Avoids race conditions with typing during animation |
| Dead zone | 35%-65% | Prevents jarring micro-adjustments |
| Tall diagram handling | DEFERRED | PARETO: simple centering covers 80% of cases |
| Unit tests | SKIP | Algorithm is trivial; E2E tests verify behavior |
| Scroll container | Auto-detect | More robust across embedding contexts |

---

## 10. Rationale for Design Decisions

### Why Post-Scroll Adjustment (vs Modifying scrollIntoView)?
- **Simplicity**: ProseMirror's scrollIntoView is internal; modifying it would require deeper understanding of its scrolling mechanics
- **Separation of Concerns**: Cursor placement and smart scrolling are separate concerns
- **Reversibility**: Easy to remove or adjust without touching ProseMirror integration

### Why Dead Zone?
Without a dead zone, every exit would trigger a scroll adjustment, even if the cursor is already reasonably positioned. This causes unnecessary visual movement that feels "twitchy."

### Why Instant Scroll (Not Smooth)?
Smooth scroll takes ~300ms. During this time, if the user starts typing, the scroll animation continues while text is being inserted, which feels wrong. Instant scroll completes immediately, allowing seamless continued editing.

### Why Skip Unit Tests?
The calculation is: `cursorY - (viewportHeight * 0.5)` with a range check. This is not complex enough to warrant unit tests. E2E tests verify the actual user experience, which is what matters.

### Why requestAnimationFrame?
Ensures the DOM has finished updating after `focus()` before we measure positions. Without this, measurements might be stale.
