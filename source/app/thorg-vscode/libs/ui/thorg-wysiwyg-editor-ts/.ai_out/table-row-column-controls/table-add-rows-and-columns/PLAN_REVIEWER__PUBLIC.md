# Plan Review: Table Row/Column Visual Controls

## Executive Summary

The plan is well-structured with clear requirements, thorough approach analysis, and a sensible recommendation (Option D: ProseMirror Plugin). The main concerns are: (1) the command execution challenge around selection manipulation is acknowledged but under-specified, (2) the plan introduces a new pattern (`$prose` ProseMirror plugin) that differs from existing codebase patterns (`$node`, `$view`, `$remark`), and (3) potential complexity in DOM positioning could be simplified. **Overall: solid foundation with refinements needed.**

---

## Critical Issues (BLOCKERS)

### Issue 1: Selection Manipulation is Under-Specified

**Description**: The plan acknowledges the need to manipulate selection before executing `addRowAfterCommand` / `addColAfterCommand` (Section 4, Phase 4 "Challenge"), but provides no concrete implementation approach.

**Impact**: This is the core complexity of the feature. The commands operate on the current selection, but clicking the overlay shifts focus away from the table. Without a clear algorithm, implementation will involve guesswork and potential bugs.

**Recommendation**:
The plan should specify the exact ProseMirror transaction sequence:
1. On overlay click, prevent default to avoid focus change
2. Create a TextSelection at the last cell of last row (for add row) or last cell of last column (for add column)
3. Dispatch the selection change
4. Execute the command
5. Optionally move selection to new cell

Provide code sketch:
```typescript
// Add row: select last cell of last row
const lastRow = findLastRow(table);
const lastCell = lastRow.lastChild;
const pos = getPos() + /* offset to last cell */;
view.dispatch(view.state.tr.setSelection(TextSelection.create(view.state.doc, pos)));
editor.action(callCommand(addRowAfterCommand.key));
```

---

## Major Concerns

### Concern 1: New Plugin Pattern Without Existing Codebase Example

**Description**: The plan proposes using `$prose` utility for a ProseMirror plugin. The existing codebase uses `$node`, `$view`, `$remark`, `$inputRule`, `$command` - but no `$prose` plugins exist yet.

**Why This Matters**: Introducing a new pattern increases cognitive load and may have unexpected interactions. The plan states "While we don't have a ProseMirror plugin example in this codebase, it's a standard ProseMirror pattern" - but this downplays the learning curve.

**Suggestion**: Either:
- (A) Add a brief code sketch showing the `$prose` plugin structure in the plan
- (B) Consider if this can be achieved with `$view` on the table node (the plan dismissed this as "risky" but didn't deeply explore partial NodeView approaches)

### Concern 2: Overlay Positioning Complexity with Scrolling

**Description**: The plan mentions using `position: fixed` with scroll offset calculation as mitigation for positioning issues. Fixed positioning plus scroll tracking is notoriously brittle.

**Why This Matters**: The Milkdown editor can be inside scrollable containers, nested in iframes, or have complex viewport relationships. Fixed positioning often fails in these scenarios.

**Suggestion**: Use `position: absolute` within a positioned parent that's a sibling to the table. The overlay container should be inside `.milkdown` (not as a sibling as the plan suggests in DOM Structure). This keeps positioning local and scroll-agnostic.

### Concern 3: Event Listener Cleanup Not Explicitly Addressed

**Description**: The plan mentions "Need to handle cleanup carefully" as a con but doesn't detail the cleanup strategy.

**Why This Matters**: ProseMirror plugins must clean up DOM elements and event listeners on destroy. Memory leaks in editors compound rapidly.

**Suggestion**: Add explicit cleanup phase in implementation steps. The plugin's `destroy` method should remove overlay elements and any document-level event listeners.

---

## Simplification Opportunities (PARETO)

### Opportunity 1: Simpler Hover Detection

**Current Approach**: Plugin listens to `mousemove` on the entire editor, calculates distances, manages state.

**Simpler Alternative**: Use CSS `:hover` on invisible trigger zones positioned at table edges. The JavaScript only handles the click events on these zones.

```html
<div class="table-wrapper" style="position: relative;">
  <table>...</table>
  <div class="add-row-zone" style="position: absolute; bottom: -10px; height: 20px; width: 100%;">
    <button>+</button>
  </div>
</div>
```

**Value**:
- No `mousemove` listener
- No hover zone calculation code
- No debouncing needed
- CSS handles visibility via `:hover` on parent
- JavaScript only handles clicks

**Trade-off**: Requires wrapping the table, which may conflict with plan's goal of "not interfering with table NodeView structure". However, using a ProseMirror `Decoration` (not NodeView) to add these zones could work without modifying the table node.

### Opportunity 2: Skip Transitions Initially

**Current Approach**: Phase 5 includes CSS transitions for smooth appearance.

**Simpler Alternative**: Get the functional feature working first without transitions. Add transitions in a polish phase only if needed.

**Value**: Reduces initial scope. Transitions can mask bugs during development. Direct visibility changes are easier to debug.

### Opportunity 3: Single Control Button Per Edge

**Current Approach**: A "bar" spanning the full table width/height with a centered "+" button.

**Simpler Alternative**: Just the "+" button at a fixed corner position (bottom-right for row, right-center for column). No bars.

**Value**: Simpler CSS, no width/height calculations, cleaner visual.

---

## Minor Suggestions

1. **Testing**: The plan mentions console.log verification for early phases. Consider test-driven development for `hoverZoneDetection.ts` from the start - it's pure logic with no DOM dependency.

2. **CSS Variables**: The plan proposes adding to `editor-variables.css`. Verify this file exists first (I didn't find it in the codebase search). If not, create it or add to existing style file.

3. **Threshold Configuration**: Plan says "Fixed at 20px for now. Can be exposed as CSS variable later." - CSS cannot control JavaScript logic. If configurability is ever needed, it should be a JS constant from the start.

4. **Phase Naming**: "Phase 7: Edge Cases & Polish" bundles multiple concerns. Consider separating "edge cases" (functional correctness) from "polish" (UX enhancements).

---

## Strengths

1. **Thorough Options Analysis**: The plan evaluates 5 approaches with clear pros/cons. The rejection of Milkdown's `tableBlock` component (Vue dependency, behavioral mismatch) is well-reasoned.

2. **Non-Goals Are Explicit**: Clearly stating what's out of scope (delete, drag, align) prevents scope creep.

3. **Existing Command Usage**: Leveraging `@milkdown/preset-gfm`'s existing `addRowAfterCommand` and `addColAfterCommand` is the right call. No reinventing wheel.

4. **Acceptance Criteria Are Testable**: The AC list is specific and verifiable (e.g., "within 20px", "blue matching Nord theme").

5. **Risk Table**: Including likelihood/impact/mitigation for known risks shows mature planning.

6. **File Structure Follows Codebase Patterns**: `src/plugins/table-controls/` with `index.ts`, `*.test.ts` files matches existing `wiki-link/` and `standard-transclusion/` structure.

---

## Decision Items Requiring Clarification

1. **Q1 (Selection Behavior)**: The plan recommends Option C (leave cursor in new cell). This is reasonable, but should this be documented as a user-facing behavior spec before implementation?

2. **Corner Case Clarification**: When both controls appear at bottom-right corner (AC4), what happens if user clicks the intersection point? Does row or column take precedence? Should this be explicit?

3. **Keyboard Accessibility**: The plan doesn't mention keyboard navigation. Is this a non-goal for this phase, or an oversight?

4. **Multiple Tables**: AC8 says "Controls work correctly when multiple tables exist." Does this mean only one table shows controls at a time, or can multiple tables show controls simultaneously (unlikely but possible with complex mouse movement)?

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale**: The plan demonstrates solid analysis and picks a reasonable approach. The critical issue around selection manipulation needs specification before implementation begins - this should be a 30-minute research spike, not a redesign. The simplification opportunities (especially CSS-based hover zones) deserve consideration but are not blocking. Proceed with implementation after addressing the selection manipulation gap.

---

## Iteration 1 - Verification

### Critical Issue: Selection Manipulation - ADEQUATELY ADDRESSED

The updated plan now includes:
1. **Concrete code sketch** in Phase 4 showing `handleAddRowClick` with ProseMirror transaction sequence
2. **Explicit selection strategy** using `TextSelection.create(view.state.doc, cellPos + 1)`
3. **Focus preservation** via `event.preventDefault()` and `event.stopPropagation()`
4. **Clear decision** documented in Q1: cursor stays in new cell (no restoration needed)

The code sketch demonstrates understanding of the table node structure (`table > tableRow > tableCell`) and provides a reasonable algorithm for finding the last row/cell. This is sufficient detail for implementation to proceed.

### Concern 1: New `$prose` Pattern - ADEQUATELY ADDRESSED

Phase 1 now includes an explicit plugin structure code sketch showing:
- `Plugin` with `PluginKey`
- `handleDOMEvents` for `mousemove` and `mouseleave`
- `view()` method with `update()` and `destroy()`
- Critical cleanup comments in `destroy()`

This reduces the learning curve significantly.

### Concern 2: Overlay Positioning - ADEQUATELY ADDRESSED

Phase 3 now explicitly states:
- "Use `position: absolute` relative to `.milkdown` container (NOT `position: fixed`)"
- "Calculate offset from table's bounding rect relative to editor container"
- "This keeps positioning local and scroll-agnostic"

The CSS in Phase 5 also shows `position: absolute` consistently.

### Concern 3: Event Listener Cleanup - ADEQUATELY ADDRESSED

Multiple additions address this:
- Phase 1 code sketch includes `destroy()` with cleanup comments
- Risk table includes memory leaks row with mitigation
- Phase 4 click handler shows proper `addEventListener` pattern

### Simplification Decisions Review

| Suggestion | Decision | Assessment |
|------------|----------|------------|
| CSS-based hover zones | REJECTED | **Reasonable.** Decorations are also a new pattern; mousemove is more direct. |
| Skip transitions | ACCEPTED | **Good.** Moved to Phase 8 as optional polish. |
| Single button per edge | REJECTED | **Reasonable.** Spec explicitly requires bars for visual affordance. |

All rejections have clear rationale and are defensible.

### Clarification Items - ALL ADDRESSED

1. **Selection behavior**: Documented in Q1 - cursor stays in new cell
2. **Corner click precedence**: Documented in Q4 - both visible, user clicks whichever they want
3. **Keyboard accessibility**: Documented in Q5 - explicitly out of scope for v1
4. **Multiple tables**: Documented in Phase 7 - plugin tracks currently hovered table (only one at a time)

### Minor Notes

- AC10 (smooth transitions) correctly removed from acceptance criteria
- CSS file existence verified by planner
- Threshold correctly documented as JS constant (not CSS variable)
- Edge cases split from polish (Phase 7 vs Phase 8)

---

## Final Verdict

- [x] **APPROVED_FOR_IMPLEMENTATION**
- [ ] REQUEST_FURTHER_ITERATION

**Rationale**: All critical issues and major concerns have been adequately addressed. The plan now provides:
1. Concrete selection manipulation strategy with code sketch
2. Explicit plugin structure with cleanup
3. Correct positioning approach (absolute, not fixed)
4. Clear decisions on all open questions

The remaining implementation risk is acceptable. The code sketches are detailed enough to guide implementation while leaving room for tactical decisions during coding.

**Signal**: This plan is ready for the IMPLEMENTER role to begin work.
