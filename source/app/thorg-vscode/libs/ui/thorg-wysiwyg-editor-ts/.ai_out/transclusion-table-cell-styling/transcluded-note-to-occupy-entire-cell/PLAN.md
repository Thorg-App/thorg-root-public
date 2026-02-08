# Implementation Plan: Transclusion Styling in Table Cells

## 1. Problem Understanding

### Goal
When a transclusion (`![[note]]`) is placed inside a table cell, it should:
1. Fill the entire cell
2. Use the cell's border instead of its own card border
3. Keep the title badge (header with source pill)
4. Keep the same background color

### Current Behavior
Transclusions render as floating cards with:
- Border radius (8px)
- Padding (12px 14px)
- Box-shadow for border effect
- Margin (spacing-md top/bottom)

This creates visual clutter inside table cells where space is constrained.

### Key Constraints
- **80/20 Rule**: Simple CSS solution preferred over complex React changes
- **DRY**: Background styling should be shared between contexts
- **Maintain existing behavior**: Normal (non-table) transclusions must look identical

### Assumptions
1. Tables use standard GFM markup rendered via Milkdown/ProseMirror
2. DOM structure: `td > .standardTransclusion` (transclusion is direct or nested child of td)
3. Modern browser support is acceptable (`:has()` selector available in all major browsers since 2023)

---

## 2. High-Level Architecture

### Approach: CSS-Only with Descendant/Ancestor Selectors

**Why CSS-only?**
- Simplest solution delivering 80%+ value
- No React context or prop drilling needed
- No runtime detection overhead
- Changes isolated to CSS file

**Key CSS Pattern:**
```
td .standardTransclusion { /* transclusion inside table cell */ }
td:has(.standardTransclusion) { /* table cell containing transclusion */ }
```

### Component Diagram (Unchanged)

```
StandardTransclusionView.tsx (React component - NO CHANGES NEEDED)
        |
        v
standardTransclusion.css (CSS - CHANGES HERE)
        |
        +-- .standardTransclusion (base styles)
        +-- td .standardTransclusion (table cell context overrides)
        +-- td:has(.standardTransclusion) (cell styling when containing transclusion)
```

---

## 3. Implementation Phases

### Phase 1: CSS Overrides for Table Cell Context

**Goal:** Remove card styling when transclusion is inside a table cell.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/standardTransclusion.css`

**Key Steps:**
1. Add new CSS section for table cell context
2. Override card properties when inside `td`:
   - Remove `border-radius` (set to 0)
   - Remove `margin` (set to 0)
   - Remove `box-shadow` (set to none)
   - Adjust padding to match cell padding (use CSS variables or inherit)
3. Keep `background` color (the subtle tint that distinguishes transclusion content)
4. Keep header styling (the decorative lines + source pill)

**Dependencies:** None

**Verification:**
- Visual test: Create markdown with table containing transclusion
- Card border should NOT appear
- Background tint should remain
- Header with title pill should remain
- Content should fill cell

### Phase 2: Table Cell Styling Enhancement (Optional)

**Goal:** Style the containing `td` appropriately when it contains a transclusion.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css` (table styles)

**Key Steps:**
1. Use `:has()` selector to target cells containing transclusions
2. Consider removing default cell padding (let transclusion fill entire cell)
3. Ensure cell border provides the visual boundary

**Dependencies:** Phase 1

**Verification:**
- Transclusion should extend edge-to-edge within cell
- Cell border provides clear boundary
- No double-border effect

### Phase 3: Nested Transclusion Handling in Tables

**Goal:** Ensure nested transclusions (transclusion within transclusion within table) look correct.

**File:** `standardTransclusion.css`

**Key Steps:**
1. Review existing nested transclusion styles
2. Verify they still work correctly in table context
3. Adjust if needed (likely no changes required due to specificity)

**Dependencies:** Phase 1, Phase 2

**Verification:**
- Nested transclusion within table cell renders correctly
- Nesting depth accent colors still apply

---

## 4. Technical Considerations

### CSS Specificity Strategy

The base `.standardTransclusion` styles have moderate specificity. Table context overrides need higher specificity:

```css
/* Base (specificity: 0,1,0) */
.standardTransclusion { ... }

/* Table context override (specificity: 0,1,1) */
td .standardTransclusion { ... }

/* Or with ProseMirror prefix for consistency (specificity: 0,2,1) */
.ProseMirror td .standardTransclusion { ... }
```

Use the `.ProseMirror` prefix for consistency with existing table styles in `editorContent.css`.

### Browser Support

`:has()` selector support:
- Chrome 105+ (Aug 2022)
- Firefox 121+ (Dec 2023)
- Safari 15.4+ (Mar 2022)
- Edge 105+ (Aug 2022)

This is acceptable for a developer-focused PKM tool in 2026.

### Performance

CSS descendant selectors are highly optimized. No performance concerns for this use case.

### Error Handling

CSS gracefully degrades - if selectors don't match, base styles apply. No error states to handle.

---

## 5. Testing Strategy

### Manual Visual Testing (Primary)

1. **Basic case:** Single transclusion in table cell
   - Verify: No card border, background tint visible, header visible
   
2. **Multiple cells:** Table with transclusions in multiple cells
   - Verify: Each cell styled independently
   
3. **Mixed content:** Cell with text + transclusion
   - Verify: Styling only affects transclusion element
   
4. **Nested:** Transclusion containing another transclusion inside table
   - Verify: Depth tiers still work
   
5. **Standalone transclusion:** Transclusion outside table
   - Verify: Original card styling unchanged

### Playwright E2E Test (Optional)

File: `e2e/transclusion-table.spec.ts`

```typescript
test('transclusion in table cell fills cell without card border', async ({ page }) => {
  // Navigate to dev bootstrap with test markdown
  // Use page.screenshot() to capture visual state
  // Compare against baseline or verify CSS properties
});
```

### CSS Variables Test (Unit)

No unit tests needed for pure CSS changes.

---

## 6. Open Questions / Decisions Needed

### Q1: Padding Inheritance

**Question:** Should the transclusion inside a table cell have:
- (A) Zero padding (content touches cell edges), or
- (B) Small padding (some breathing room)?

**Recommendation:** (B) Small padding - Use reduced but non-zero padding (e.g., `8px`) for readability while removing the card appearance.

### Q2: Header Positioning

**Question:** The header with decorative lines may look odd at cell edges. Should we:
- (A) Keep header as-is
- (B) Simplify header for table context (pill only, no decorative lines)
- (C) Hide header entirely in table context

**Recommendation:** (A) Keep as-is initially. The gradient lines will simply extend to cell edges, which may look intentional. Revisit based on visual testing.

### Q3: Loading/Error States in Tables

**Question:** Loading and error states currently show centered text. Should these change in table context?

**Recommendation:** No change needed. These transient states are acceptable as-is.

---

## 7. Implementation Snippets

### Core CSS Changes

Add to `standardTransclusion.css`:

```css
/* ==========================================================================
 * Table Cell Context
 * When transclusion is inside a table cell, remove card styling
 * and let the cell border define the boundary.
 * ========================================================================== */

.ProseMirror td .standardTransclusion,
.milkdown-theme-nord td .standardTransclusion {
  /* Remove card appearance */
  border-radius: 0;
  box-shadow: none;
  margin: 0;
  
  /* Reduced padding for table context (breathing room without card feel) */
  padding: 8px 10px;
}

/* Nested transclusions within table cells should also be flat */
.ProseMirror td .standardTransclusionContent .standardTransclusion {
  margin: 4px 0;
  padding: 6px 8px;
}
```

Add to `editorContent.css`:

```css
/* ==========================================================================
 * Table Cells Containing Transclusions
 * Remove default cell padding when transclusion fills the cell.
 * ========================================================================== */

.ProseMirror td:has(> p > .standardTransclusion),
.milkdown-theme-nord td:has(> p > .standardTransclusion) {
  /* Let transclusion's padding control spacing */
  padding: 0 !important;
}
```

**Note:** The selector `td:has(> p > .standardTransclusion)` accounts for the ProseMirror structure where inline nodes are wrapped in paragraphs.

---

## 8. File Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `src/internal/plugins/standard-transclusion/standardTransclusion.css` | MODIFY | Add table cell context overrides |
| `src/internal/styling/editorContent.css` | MODIFY | Add cell styling when containing transclusion |
| `e2e/transclusion-table.spec.ts` | CREATE (optional) | Visual regression test |

---

## 9. Rollback Plan

If the CSS changes cause unintended visual issues:
1. Remove the added CSS sections
2. No data migration needed
3. No configuration changes needed

This is a low-risk change with easy rollback.
