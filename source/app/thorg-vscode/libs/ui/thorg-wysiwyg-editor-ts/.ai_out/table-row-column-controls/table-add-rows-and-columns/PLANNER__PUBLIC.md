# Implementation Plan: Table Row/Column Visual Controls

## 1. Overview

**Goal**: Add visual hover controls to tables allowing users to add rows (bottom) and columns (right) through an intuitive UI.

**Requirements**:
1. **Normal state**: Table displays without any plus signs or controls
2. **Hover near bottom**: Blue horizontal bar with "+" appears at bottom to add rows
3. **Hover near right**: Blue vertical bar with "+" appears on right to add columns

**Non-Goals** (may be added later):
- Delete row/column controls
- Drag-and-drop row/column reordering
- Column alignment controls

---

## 2. Approach Analysis

### Option A: Use Milkdown's `tableBlock` Component

**Description**: Milkdown provides `@milkdown/components/table-block` which includes add row/column buttons, drag handles, and alignment controls out of the box.

**Pros**:
- Zero implementation effort for core logic
- Maintained by Milkdown team
- Includes additional features (drag, delete, align)

**Cons**:
- **Vue-based** - Uses Vue internally, not React. Would require mixing Vue into our React codebase
- **Over-featured** - Includes many controls we don't need (delete, drag, align)
- **Styling mismatch** - Different visual design than our requirements (shows controls on cell hover, not edge hover)
- **No CSS included** - Still requires writing all CSS from scratch
- **Behavioral mismatch** - Shows controls per-cell, not the edge-hover pattern we need

**Verdict**: **Not recommended** - The behavioral mismatch and Vue dependency outweigh the benefits.

---

### Option B: Pure CSS Solution

**Description**: Use CSS `:hover` and `::after` pseudo-elements to show controls without any JavaScript.

**Pros**:
- Simplest possible implementation
- No JavaScript state management
- No ProseMirror plugin complexity

**Cons**:
- **Cannot execute commands** - CSS cannot trigger ProseMirror commands (`addRowAfter`, `addColAfter`)
- Would require additional JavaScript anyway to handle clicks

**Verdict**: **Not viable** - Cannot complete the feature with CSS alone.

---

### Option C: Custom React NodeView for Table (Wrapper Approach)

**Description**: Create a React NodeView that wraps the existing table rendering and adds hover zones with click handlers.

**Pros**:
- Full control over UI/UX
- Follows existing project patterns (`WikiLinkView`, `StandardTransclusionView`)
- Can use Milkdown's existing table commands directly
- React-native solution

**Cons**:
- More implementation effort
- Need to understand ProseMirror NodeView lifecycle
- Table is a complex node with nested content (rows, cells)

**Challenge**: Table NodeViews are complex because `contentDOM` must be the `<tbody>` element for ProseMirror to manage cell content. The wrapper approach could interfere with this.

**Verdict**: **Risky** - Table NodeView complexity may cause issues.

---

### Option D: ProseMirror Plugin (DOM Manipulation)

**Description**: Create a ProseMirror plugin that:
1. Detects when cursor enters/hovers over a table
2. Dynamically injects "add" buttons into the DOM as overlay elements
3. Handles click events to dispatch table commands

**Pros**:
- Doesn't interfere with table NodeView structure
- Can position overlays precisely using table geometry
- Clean separation of concerns (table structure vs. controls)
- Uses Milkdown's existing table commands

**Cons**:
- More manual DOM manipulation
- Need to handle cleanup carefully
- Slightly more complex than React component

**Verdict**: **Recommended** - Best balance of reliability and control.

---

### Option E: Hybrid (ProseMirror Plugin + React Portal)

**Description**: ProseMirror plugin manages state and positioning, but renders controls using React via a portal.

**Pros**:
- React rendering for controls (consistent with project)
- Plugin handles positioning logic
- Clean separation

**Cons**:
- Added complexity of bridging plugin state to React
- May be over-engineering for simple "+" buttons

**Verdict**: **Viable but overkill** - Simple buttons don't need React rendering.

---

## 3. Recommended Approach: Option D (ProseMirror Plugin)

### Rationale

1. **Pareto Principle (80/20)**: A ProseMirror plugin with vanilla DOM manipulation is the simplest approach that delivers the full feature. The "+" buttons are trivial UI - no need for React.

2. **Non-Interference**: Unlike a NodeView wrapper, a plugin doesn't modify how ProseMirror manages table content. This avoids the complexity of table cell editing.

3. **Existing Commands**: Milkdown's `@milkdown/preset-gfm` already exports `addRowAfterCommand` and `addColAfterCommand`. We just need to trigger them.

4. **Established Pattern**: While we don't have a ProseMirror plugin example in this codebase, it's a standard ProseMirror pattern and well-documented.

---

## 4. High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                  ThorgMarkdownEditor                        │
│                                                             │
│  ┌───────────────────────────────────────────────────────┐  │
│  │                ProseMirror Editor                     │  │
│  │                                                       │  │
│  │  ┌─────────────────────────────────────────────────┐  │  │
│  │  │              Table Node                         │  │  │
│  │  │  (managed by @milkdown/preset-gfm)              │  │  │
│  │  └─────────────────────────────────────────────────┘  │  │
│  │                                                       │  │
│  │  ┌─────────────────────────────────────────────────┐  │  │
│  │  │   tableControlsPlugin (new)                     │  │  │
│  │  │   - Listens to mouse events                     │  │  │
│  │  │   - Detects table hover                         │  │  │
│  │  │   - Shows/hides control overlays                │  │  │
│  │  │   - Dispatches addRowAfter/addColAfter          │  │  │
│  │  └─────────────────────────────────────────────────┘  │  │
│  └───────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

**Data Flow**:
1. User hovers over table edge (bottom or right)
2. Plugin detects hover via `mousemove` handler
3. Plugin shows overlay with "+" button at appropriate position
4. User clicks "+"
5. Plugin dispatches `addRowAfterCommand` or `addColAfterCommand`
6. Table updates, overlay repositions

---

## 5. Implementation Steps

### Phase 1: Plugin Foundation

**Goal**: Create plugin structure with mouse event handling

**Files**:
- `src/plugins/table-controls/tableControlsPlugin.ts` - Main plugin
- `src/plugins/table-controls/index.ts` - Exports

**Steps**:
1. Create plugin using Milkdown's `$prose` utility for ProseMirror plugin integration
2. Implement `Plugin` with `props.handleDOMEvents` for `mousemove`, `mouseleave`
3. Detect when mouse is over a table element
4. Store table position in plugin state

**Plugin Structure** (for implementer reference):
```typescript
import { $prose } from '@milkdown/utils';
import { Plugin, PluginKey } from '@milkdown/prose/state';

export const tableControlsPluginKey = new PluginKey('tableControls');

export const tableControlsPlugin = $prose((ctx) => {
  return new Plugin({
    key: tableControlsPluginKey,
    props: {
      handleDOMEvents: {
        mousemove: (view, event) => {
          // Find table element from event target
          // Calculate hover zone
          // Update overlay visibility/position
          return false; // Don't consume the event
        },
        mouseleave: (view, event) => {
          // Hide overlays when leaving editor
          return false;
        },
      }
    },
    view: (editorView) => ({
      update: (view, prevState) => {
        // Optional: React to state changes
      },
      destroy: () => {
        // CRITICAL: Remove overlay elements from DOM
        // CRITICAL: Clean up any document-level listeners
      },
    }),
  });
});
```

**Verification**: Mouse over table logs to console; mouse leave clears log.

---

### Phase 2: Hover Zone Detection

**Goal**: Distinguish "near bottom" vs "near right" vs "interior"

**Files**:
- `src/plugins/table-controls/hoverZoneDetection.ts` - Pure function
- `src/plugins/table-controls/hoverZoneDetection.test.ts` - Unit tests

**Algorithm**:
```
Given: mouseX, mouseY, tableRect

EDGE_THRESHOLD = 20px  // Distance from edge to trigger

nearBottom = (tableRect.bottom - mouseY) <= EDGE_THRESHOLD
             && mouseY <= tableRect.bottom
             && mouseX >= tableRect.left
             && mouseX <= tableRect.right

nearRight = (tableRect.right - mouseX) <= EDGE_THRESHOLD
            && mouseX <= tableRect.right
            && mouseY >= tableRect.top
            && mouseY <= tableRect.bottom

// Note: Corner (bottom-right) shows BOTH controls
```

**Return Type**:
```typescript
type HoverZone = 'none' | 'bottom' | 'right' | 'both';
```

**Verification**: Console logs correct zone as mouse moves.

---

### Phase 3: Overlay Rendering

**Goal**: Show/hide visual controls based on hover zone

**DOM Structure** (rendered as siblings inside `.milkdown` container):
```html
<!-- Overlay container positioned absolutely within .milkdown -->
<div class="thorg-table-controls" data-table-pos="123">
  <!-- Add row control (horizontal bar at bottom) -->
  <div class="thorg-table-add-row">
    <button class="thorg-table-add-btn">+</button>
  </div>

  <!-- Add column control (vertical bar at right) -->
  <div class="thorg-table-add-col">
    <button class="thorg-table-add-btn">+</button>
  </div>
</div>
```

**Positioning Strategy**:
- Use `position: absolute` relative to `.milkdown` container (NOT `position: fixed`)
- Calculate offset from table's bounding rect relative to editor container
- This keeps positioning local and scroll-agnostic

**Steps**:
1. Create overlay container on plugin init, append to editor DOM
2. On hover zone change, update overlay visibility and position
3. Position relative to table bounding rect within editor coordinate space

**Verification**: Hovering near bottom shows horizontal bar; near right shows vertical bar.

---

### Phase 4: Command Execution (Selection Handling)

**Goal**: Add row/column when "+" is clicked

**Critical Challenge**: The GFM commands (`addRowAfterCommand`, `addColAfterCommand`) operate on the row/column containing the current selection. When user clicks the overlay button, we need to ensure the selection is inside the table.

**Selection Strategy**:

```typescript
function handleAddRowClick(view: EditorView, tablePos: number) {
  // 1. Prevent default to avoid losing focus
  event.preventDefault();
  event.stopPropagation();

  // 2. Find the table node and its last row
  const $pos = view.state.doc.resolve(tablePos);
  const table = $pos.nodeAfter;
  if (!table || table.type.name !== 'table') return;

  // 3. Find last cell in last row
  // Table structure: table > tableRow > tableCell/tableHeader
  let lastRowStart = tablePos + 1; // Skip table opening
  table.forEach((row, offset) => {
    lastRowStart = tablePos + 1 + offset;
  });

  // 4. Get position inside first cell of last row
  const lastRow = view.state.doc.nodeAt(lastRowStart);
  if (!lastRow) return;
  const cellPos = lastRowStart + 1; // First cell of last row

  // 5. Set selection to that cell
  const tr = view.state.tr.setSelection(
    TextSelection.create(view.state.doc, cellPos + 1)
  );
  view.dispatch(tr);

  // 6. Execute command via Milkdown's callCommand
  editor.action(callCommand(addRowAfterCommand.key));
}

function handleAddColumnClick(view: EditorView, tablePos: number) {
  // Similar logic, but select last cell of first row (any row works)
  // ...
  editor.action(callCommand(addColAfterCommand.key));
}
```

**Key Insight**: We don't need to restore the original selection. After adding a row/column, having the cursor in the new cell is natural UX.

**Click Handler Setup**:
```typescript
// In overlay creation
addRowButton.addEventListener('click', (event) => {
  event.preventDefault();
  event.stopPropagation();
  handleAddRowClick(view, storedTablePos);
});
```

**Verification**: Clicking "+" adds row/column; markdown output reflects the change.

---

### Phase 5: Styling

**Goal**: Match the specified visual design (blue bars with "+")

**CSS Variables** (add to `src/styling/editor-variables.css`):
```css
/* Table Controls */
--thorg-table-control-color: #88c0d0;  /* Nord frost blue */
--thorg-table-control-hover-color: #8fbcbb;
--thorg-table-control-size: 20px;
--thorg-table-control-btn-size: 24px;
```

**CSS** (new file `src/plugins/table-controls/tableControls.css`):
```css
.thorg-table-controls {
  position: absolute;
  pointer-events: none;
  z-index: 100;
}

.thorg-table-add-row,
.thorg-table-add-col {
  position: absolute;
  pointer-events: auto;
  display: none;  /* Shown via JS adding .visible class */
}

.thorg-table-add-row.visible,
.thorg-table-add-col.visible {
  display: flex;
  align-items: center;
  justify-content: center;
}

.thorg-table-add-row {
  height: var(--thorg-table-control-size);
  background: var(--thorg-table-control-color);
}

.thorg-table-add-col {
  width: var(--thorg-table-control-size);
  background: var(--thorg-table-control-color);
}

.thorg-table-add-btn {
  width: var(--thorg-table-control-btn-size);
  height: var(--thorg-table-control-btn-size);
  border-radius: 50%;
  border: none;
  background: white;
  color: var(--thorg-table-control-color);
  font-size: 18px;
  font-weight: bold;
  cursor: pointer;
}

.thorg-table-add-btn:hover {
  background: #f0f0f0;
}
```

**Note**: Transitions intentionally omitted from initial implementation. Can be added in polish phase if desired.

**Verification**: Visual appearance matches requirements.

---

### Phase 6: Integration

**Goal**: Wire plugin into ThorgMarkdownEditor

**Changes to `ThorgMarkdownEditor.tsx`**:
```typescript
import { tableControlsPlugin } from '../plugins/table-controls';

// In useEditor:
.use(tableControlsPlugin)
```

**Verification**: Full e2e test - hover table edge, click "+", see new row/column.

---

### Phase 7: Edge Cases

**Goal**: Handle edge cases for functional correctness

**Edge Cases**:
1. **Multiple tables on page**: Each should have independent controls. Plugin tracks currently hovered table.
2. **Table at edge of viewport**: Controls should remain within editor bounds (clamp positioning).
3. **Empty table (1x1)**: Should still work - verify command behavior.
4. **Table inside transclusion**: May need to skip or handle specially (out of scope for v1).

**Verification**: Test each edge case manually.

---

### Phase 8: Polish (Optional - Post-MVP)

**Goal**: Improve UX with nice-to-haves

**Polish Items**:
1. Smooth transitions when controls appear/disappear (add CSS transitions)
2. Controls disappear when typing (hide on keyboard input)
3. Corner precedence (if both visible at corner click, determine which fires)

**These are NOT blocking for MVP.**

---

## 6. File Structure

```
src/plugins/table-controls/
├── index.ts                    # Public exports
├── tableControlsPlugin.ts      # Main plugin implementation
├── tableControlsPlugin.test.ts # Unit tests
├── hoverZoneDetection.ts       # Hover zone calculation logic
├── hoverZoneDetection.test.ts  # Unit tests for zone detection
└── tableControls.css           # Styles for controls

src/styling/
└── editor-variables.css        # Add table control CSS variables
```

---

## 7. Acceptance Criteria

### Functional

- [ ] **AC1**: When mouse is NOT near table edge, no controls are visible
- [ ] **AC2**: When mouse hovers within 20px of table bottom, horizontal blue bar with "+" appears
- [ ] **AC3**: When mouse hovers within 20px of table right edge, vertical blue bar with "+" appears
- [ ] **AC4**: When mouse hovers near bottom-right corner, BOTH controls appear
- [ ] **AC5**: Clicking "+" on bottom bar adds a new row at the end of the table
- [ ] **AC6**: Clicking "+" on right bar adds a new column at the end of the table
- [ ] **AC7**: After adding row/column, markdown output reflects the change
- [ ] **AC8**: Controls work correctly when multiple tables exist on page

### Visual

- [ ] **AC9**: Controls are blue (matching Nord theme)
- [ ] **AC10**: "+" button has white background with blue text
- [ ] **AC11**: "+" button has hover state

### Edge Cases

- [ ] **AC12**: Controls do not appear when mouse is inside table but not near edge
- [ ] **AC13**: Controls disappear when mouse leaves table area
- [ ] **AC14**: Adding row/column to a 1x1 table works correctly

---

## 8. Testing Strategy

### Unit Tests

**`hoverZoneDetection.test.ts`**:
- GIVEN mouse at various positions relative to table rect
- WHEN `detectHoverZone` is called
- THEN correct zone is returned ('bottom', 'right', 'both', 'none')

```typescript
describe('detectHoverZone', () => {
  describe('GIVEN mouse near bottom edge', () => {
    it('WHEN within threshold THEN returns "bottom"', () => { /* ... */ });
    it('WHEN outside threshold THEN returns "none"', () => { /* ... */ });
  });
  describe('GIVEN mouse near right edge', () => { /* ... */ });
  describe('GIVEN mouse at bottom-right corner', () => { /* ... */ });
});
```

### Integration Tests

**`tableControlsPlugin.test.ts`**:
- Test plugin initialization
- Test that overlay elements are created
- Test visibility toggling based on mock mouse events

### Visual/E2E Tests (Playwright)

**Test scenarios**:
1. Load page with table, take screenshot (no controls visible)
2. Hover near bottom, take screenshot (row control visible)
3. Hover near right, take screenshot (column control visible)
4. Click add row, verify markdown has new row
5. Click add column, verify markdown has new column

---

## 9. Open Questions / Decisions Needed

### Q1: Selection Behavior After Add

**Decision**: Cursor stays in new cell. This is natural UX for adding content to the new row/column.

### Q2: Threshold Distance

**Decision**: Fixed at 20px. Implemented as a constant (not CSS variable since CSS cannot control JS logic).

### Q3: Control on Header Row

**Decision**: Yes - the right-edge control appears regardless of which row is hovered.

### Q4: Corner Click Precedence

**Decision**: Both controls visible at corner. Whichever button the user clicks determines the action. No special handling needed.

### Q5: Keyboard Accessibility

**Decision**: Out of scope for v1. Can be added later via keyboard shortcuts (e.g., Alt+R for row).

---

## 10. Dependencies

**Existing (no new packages needed)**:
- `@milkdown/preset-gfm` - Already included, provides `addRowAfterCommand`, `addColAfterCommand`
- `@milkdown/utils` - Already included, provides `callCommand`, `$prose`

**No new npm dependencies required.**

---

## 11. Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Command execution requires specific selection | Medium | High | Addressed in Phase 4 with explicit selection manipulation |
| Overlay positioning issues with scrolling | Low | Medium | Use `position: absolute` within editor, not `position: fixed` |
| Controls interfere with cell editing | Low | Medium | Hide controls when mouse not near edge |
| Performance with many tables | Low | Low | Single event listener on editor, not per-table |
| Memory leaks from DOM elements | Medium | Medium | Explicit cleanup in plugin destroy() |

---

## 12. Future Enhancements (Out of Scope)

These are NOT part of this implementation but could be added later:

1. **Delete row/column controls** - Similar pattern, different commands
2. **Drag-and-drop reordering** - More complex, use Milkdown's drag utilities
3. **Column alignment controls** - Context menu or toolbar
4. **Insert row/column at specific position** - Click between rows/columns to insert there
5. **Keyboard shortcuts** - Alt+R for row, Alt+C for column when in table

---

## 13. Summary

**Approach**: ProseMirror plugin with vanilla DOM overlays

**Complexity**: Medium - Standard ProseMirror plugin pattern, but requires careful positioning and command execution

**Estimated Effort**:
- Phase 1-3 (Plugin + Hover + Overlay): ~4 hours
- Phase 4 (Commands + Selection): ~2 hours
- Phase 5-6 (Styling + Integration): ~2 hours
- Phase 7 (Edge cases): ~1 hour
- Testing: ~2 hours

**Total**: ~11 hours

**Key Success Factors**:
1. Clean separation between hover detection and command execution
2. Proper positioning of overlays relative to table (absolute, not fixed)
3. Correct selection manipulation before command execution
4. Explicit cleanup in plugin destroy()

---

## Iteration 1 - Feedback Response

### Critical Issue: Selection Manipulation Under-Specified

**Status**: ACCEPTED

**Rationale**: The reviewer correctly identified this as the core technical challenge. Phase 4 has been substantially updated with:
- Concrete code sketch for `handleAddRowClick`
- Explicit selection strategy using `TextSelection.create`
- Prevention of focus loss via `event.preventDefault()`
- Decision that cursor stays in new cell (no restoration needed)

This addresses the blocker.

---

### Concern 1: New `$prose` Plugin Pattern

**Status**: ACCEPTED (with addition)

**Rationale**: Valid concern. Added explicit plugin structure code sketch in Phase 1 to reduce learning curve. The `$prose` utility is well-documented in Milkdown docs and is the standard way to integrate ProseMirror plugins. It's a simpler pattern than `$view` or `$node`.

**Action**: Added code sketch showing plugin structure with `handleDOMEvents` and `destroy()`.

---

### Concern 2: Overlay Positioning with `position: fixed`

**Status**: ACCEPTED

**Rationale**: Reviewer is correct that `position: fixed` with scroll tracking is brittle. Changed to `position: absolute` within the `.milkdown` container as suggested.

**Action**: Updated Phase 3 to specify absolute positioning relative to editor container.

---

### Concern 3: Event Listener Cleanup Not Explicit

**Status**: ACCEPTED

**Rationale**: Memory leaks are a real concern in editor plugins. Added explicit cleanup requirements.

**Action**:
- Added `destroy()` method in plugin structure (Phase 1)
- Added risk/mitigation row for memory leaks
- Added cleanup comments in code sketches

---

### Simplification 1: CSS-Based Hover Zones

**Status**: REJECTED

**Rationale**: While this would reduce JavaScript complexity, it introduces a different complexity: ProseMirror Decorations. Decorations are also a new pattern for this codebase, and they have their own learning curve. The `mousemove` approach in `handleDOMEvents` is more direct and easier to debug.

Additionally, CSS `:hover` doesn't give us precise control over the 20px threshold - we'd need pseudo-elements or invisible trigger divs, which is its own complexity.

The current approach is straightforward: listen to mouse events, calculate position, show/hide elements.

---

### Simplification 2: Skip Transitions Initially

**Status**: ACCEPTED

**Rationale**: Good PARETO suggestion. Transitions can mask bugs during development and are purely cosmetic.

**Action**:
- Removed transitions from Phase 5 CSS
- Moved to Phase 8 (Polish) as optional post-MVP
- Removed AC10 (smooth fade-in/fade-out)

---

### Simplification 3: Single Button Per Edge

**Status**: REJECTED

**Rationale**: The requirement explicitly states "blue horizontal bar with '+' at bottom" and "blue vertical bar with '+' on right". A single corner button would not match the spec. The bar provides better visual affordance and is consistent with the UX vision.

The CSS for bars is not significantly more complex than a single button.

---

### Minor Suggestions

1. **TDD for hoverZoneDetection**: ACCEPTED. This is pure logic, perfect for TDD. Phase 2 explicitly calls for unit tests first.

2. **CSS Variables file exists**: VERIFIED. `src/styling/editor-variables.css` exists and already has theme variables. Phase 5 adds to this file.

3. **Threshold as JS constant**: ACCEPTED. The 20px threshold must be a JS constant since CSS cannot control JavaScript logic. Updated Q2 decision.

4. **Separate edge cases from polish**: ACCEPTED. Split Phase 7 into "Edge Cases" (functional) and Phase 8 "Polish" (optional UX).

---

### Clarification Items

1. **Selection behavior spec**: Decision made (cursor stays in new cell). Documented in Q1.

2. **Corner click precedence**: Decision made - both controls visible, user clicks whichever they want. No special handling. Documented in Q4.

3. **Keyboard accessibility**: Explicitly marked as out of scope for v1. Documented in Q5.

4. **Multiple tables**: Clarified in Phase 7 - only one table shows controls at a time (whichever is currently hovered).

---

**Plan Status**: READY FOR IMPLEMENTATION
