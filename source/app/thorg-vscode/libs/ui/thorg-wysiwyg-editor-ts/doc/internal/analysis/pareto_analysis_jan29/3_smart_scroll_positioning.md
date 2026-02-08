# Pareto Violation: Smart Scroll Positioning After Edit Exit

## Component
Mermaid Scroll Utilities

## File(s)
- `src/internal/plugins/mermaid/mermaidScrollUtils.ts`
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx` (lines using `smartScrollAfterExit`)

## Description
The smart scroll positioning feature automatically centers the cursor in the viewport after exiting mermaid edit mode via keyboard navigation. It:
1. Finds the scrollable ancestor element
2. Calculates cursor position relative to viewport
3. Applies a "dead zone" check (35%-65% of viewport)
4. Scrolls to center cursor if outside dead zone

## Complexity Cost
- **Additional file**: ~80 lines of code in `mermaidScrollUtils.ts`
- **DOM traversal**: Walking up ancestors to find scrollable container
- **Coordinate calculations**: Multiple coordinate transformations (document -> viewport -> container-relative)
- **Timing concern**: Uses `requestAnimationFrame` to wait for DOM updates
- **Edge cases**: Different scroll containers, nested scrolling, etc.

## Value Delivered
After exiting a mermaid diagram with keyboard navigation (ArrowUp/Down, Enter), the cursor is centered in the viewport rather than being at the edge. This provides "better context for continued editing."

## 80/20 Analysis
**This violates Pareto because:**

1. **ProseMirror already handles scrolling**: The code already calls `view.state.tr.setSelection(selection).scrollIntoView()` which ensures the cursor is visible. The smart scroll is an enhancement on top of this.

2. **Marginal UX improvement**: Users editing a mermaid diagram then exiting will have the cursor visible (via scrollIntoView). The "centering" is a polish feature, not core functionality.

3. **Low frequency scenario**: This only triggers on keyboard navigation exits (ArrowUp/Down on boundaries, Enter). Most users use mouse/blur to exit.

4. **Complexity is hidden but real**:
   - Finding scrollable ancestors works differently across browsers/containers
   - The dead zone logic (35%-65%) is somewhat arbitrary
   - `requestAnimationFrame` timing can be fragile

5. **The 80% solution exists**: Simply rely on `scrollIntoView()` which ProseMirror already provides. It guarantees visibility, just not centering.

## Potential Simplification
**Remove `mermaidScrollUtils.ts` entirely and the call to `smartScrollAfterExit`.**

The existing `scrollIntoView()` in the transaction handles visibility. The minor UX improvement of centering does not justify:
- 80+ lines of code
- DOM traversal logic
- Coordinate calculations
- Additional timing concerns
- Edge case handling

If centering is truly needed later, consider using ProseMirror's own scroll options or a simpler `element.scrollIntoView({ block: 'center' })` approach directly on the cursor element.
