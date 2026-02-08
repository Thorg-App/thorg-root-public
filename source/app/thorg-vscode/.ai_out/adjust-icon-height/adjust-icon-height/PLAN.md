# Plan: Icon Core Content Sizing (Typography-Inspired Approach)

## Problem Understanding

### Goal
Enable icons with decorative elements (like badges) to be sized based on their "core content" rather than total bounding box. When `size=14` is specified, the main visual element (papers) should be approximately 14px tall, with decorative elements (badge) allowed to extend beyond.

### Context
The `WikiLinkHasMultipleTargetNotesIcon` wraps `PapersOverlaidOnEachOtherHasNumber` and is displayed inline with text in the WYSIWYG editor. Currently at `size=14`, the entire 24x24 viewBox scales to 14x14px, making the papers portion only ~10px - too small to read.

### Constraints
- Browser-safe (no Node.js APIs)
- Must work inline with text (vertical alignment matters)
- Follow KISS - simple solution
- Follow DRY - reusable if this pattern applies to multiple icons

### Current SVG Geometry Analysis
```
viewBox: "0 0 24 24"

Papers (main content):
- Back note:   y=2  to y=14 (2+12=14)
- Middle note: y=4  to y=16 (4+12=16)
- Front note:  y=6  to y=18 (6+12=18)
- Core content vertical span: y=2 to y=18 = 16 SVG units

Badge (decorative):
- Circle: cy=19, r=4 -> y=15 to y=23
- Extends 5 units below the papers (y=18 to y=23)
```

### Typography Analogy
- **x-height**: The papers (y=2 to y=18 = 16 units) - this is what `size` should reference
- **Descender**: The badge extends below (y=18 to y=23 = 5 units)
- Total content height: 21 units (y=2 to y=23)

---

## Solution Design

### Approach: CSS-Based Sizing with Semantic Props

The simplest approach is to let the internal icon (`PapersOverlaidOnEachOtherHasNumber`) understand its own geometry and expose a prop for "core content sizing mode". This keeps the complexity localized and doesn't require callers to understand the icon's internal structure.

### Key Design Decisions

**Decision 1: Where to implement the scaling logic?**

| Option | Pros | Cons |
|--------|------|------|
| A. In `PapersOverlaidOnEachOtherHasNumber` | Encapsulates icon geometry knowledge | Internal icon shouldn't know about semantic use cases |
| B. In `WikiLinkHasMultipleTargetNotesIcon` | Semantic layer decides how to size | Duplicates logic if multiple external icons need this |
| C. New utility/wrapper component | Reusable, DRY | Over-engineering if only one icon needs this |

**Recommendation: Option B with CSS approach**

Since this is currently a single use case, implement in `WikiLinkHasMultipleTargetNotesIcon` using CSS. If more icons need this pattern, extract to a utility later (YAGNI).

**Decision 2: How to achieve the sizing?**

| Option | Pros | Cons |
|--------|------|------|
| A. Modify viewBox | Clean SVG scaling | Changes aspect ratio, complex math |
| B. Use CSS transform scale | Simple to calculate | May affect hit targets, rendering quality |
| C. Different width/height than viewBox | SVG naturally handles overflow | Very simple, just calculate ratio |
| D. Wrapper div with overflow visible | Controls alignment separately | Extra DOM node |

**Recommendation: Option C (Asymmetric SVG sizing)**

The SVG `width`/`height` attributes control rendered size, while `viewBox` controls what content is visible. By making `height` larger than `width` proportionally, and using CSS to handle overflow, we can achieve the desired effect.

**Calculation:**
- Core content (papers): 16 SVG units (y=2 to y=18)
- Total content: 21 SVG units (y=2 to y=23)
- Ratio: 21/16 = 1.3125

When caller specifies `size=14` (wanting papers to be 14px):
- Actual SVG height needed: 14 * (21/16) = 18.375px
- We can set height to accommodate the descender

**Decision 3: How to handle vertical alignment?**

The icon should align with text baseline. CSS `vertical-align` can handle this:
- `baseline` - aligns SVG bottom with text baseline
- `middle` - centers SVG vertically with text
- Custom offset using `vertical-align: -Xpx` to account for descender

---

## High-Level Architecture

### Data Flow
```
WikiLinkView
    |
    v
WikiLinkHasMultipleTargetNotesIcon (external - semantic)
    |-- receives: targetCount, size (logical/core size), className
    |-- calculates: actual SVG dimensions based on core size + descender ratio
    |-- applies: CSS for alignment
    |
    v
PapersOverlaidOnEachOtherHasNumber (internal - visual)
    |-- receives: count, size (actual SVG size), className
    |-- renders: SVG with fixed viewBox="0 0 24 24"
```

### Key Interface Changes

**No changes to `IconBaseProps`** - the `size` prop continues to mean "logical size". Each icon that needs this pattern implements the scaling internally.

**`WikiLinkHasMultipleTargetNotesIcon`** will:
1. Accept `size` as "core content size" (papers height)
2. Calculate actual SVG dimensions
3. Apply appropriate CSS for alignment

---

## Implementation Phases

### Phase 1: Update PapersOverlaidOnEachOtherHasNumber for Asymmetric Sizing

**Goal**: Allow the internal icon to accept separate width/height or a more flexible sizing approach.

**Components Affected**:
- `/libs/ui/thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.tsx`

**Key Steps**:
1. Add optional `height` prop alongside existing `size` prop
2. When `height` is provided, use it; otherwise default to square (size x size)
3. Keep `width` based on `size` prop
4. Update CSS to handle overflow visibility

**Dependencies**: None

**Verification**:
- Existing tests pass (backward compatible)
- New test: renders with asymmetric width/height when height prop provided

### Phase 2: Implement Core Content Sizing in WikiLinkHasMultipleTargetNotesIcon

**Goal**: Make `size` prop reference the core content (papers) height, with badge extending below.

**Components Affected**:
- `/libs/ui/thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx`
- `/libs/ui/thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.css` (new file)

**Key Steps**:
1. Define constants for the icon geometry:
   ```typescript
   const CORE_CONTENT_UNITS = 16  // papers: y=2 to y=18
   const TOTAL_CONTENT_UNITS = 21 // including badge: y=2 to y=23
   const VIEWBOX_SIZE = 24
   ```
2. Calculate actual SVG dimensions:
   ```typescript
   const coreSize = size ?? DEFAULT_CORE_SIZE
   const scale = coreSize / CORE_CONTENT_UNITS
   const actualWidth = VIEWBOX_SIZE * scale
   const actualHeight = VIEWBOX_SIZE * scale
   // Note: We keep square, but position the icon to account for descender
   ```
3. Apply CSS class that handles vertical alignment to account for badge descender
4. Pass calculated size to internal icon

**Dependencies**: Phase 1

**Verification**:
- Unit test: when size=14, the calculated dimensions allow papers to be ~14px
- Unit test: CSS class applied for alignment
- Visual test: icon aligns properly inline with text

### Phase 3: Update WikiLinkView Integration

**Goal**: Verify the icon displays correctly in the WYSIWYG editor context.

**Components Affected**:
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.tsx`
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css`

**Key Steps**:
1. Review current `size={14}` usage - may need adjustment
2. Update CSS `.wikiLinkMultiIcon` for proper alignment
3. May need to wrap icon or adjust vertical-align

**Dependencies**: Phase 2

**Verification**:
- Visual inspection: icon papers portion is readable at inline text size
- Badge is visible but extends slightly below text baseline
- Click target includes the badge

### Phase 4: Document the Pattern

**Goal**: Document the typography-inspired sizing pattern for future icon development.

**Components Affected**:
- `/libs/ui/thorg-react-primitives/src/external/icon/CLAUDE.md`

**Key Steps**:
1. Document the "core content vs decorative elements" concept
2. Explain when to use this pattern
3. Provide example code/calculations

**Dependencies**: Phases 1-3 complete and verified

**Verification**: Documentation review

---

## Technical Considerations

### Geometry Constants
These should be defined where they're used (in `WikiLinkHasMultipleTargetNotesIcon`) with clear documentation:

```typescript
/**
 * Icon geometry constants for PapersOverlaidOnEachOtherHasNumber.
 *
 * Typography analogy:
 * - CORE_CONTENT: The "x-height" - the papers portion users focus on
 * - DESCENDER: The badge that extends below the core content
 *
 * SVG coordinate reference:
 * - Papers span y=2 to y=18 (16 units)
 * - Badge extends to y=23 (5 additional units below papers)
 * - Total viewBox is 24x24
 */
const ICON_GEOMETRY = {
  VIEWBOX_SIZE: 24,
  CORE_START_Y: 2,
  CORE_END_Y: 18,
  CONTENT_END_Y: 23,
} as const

const CORE_HEIGHT_UNITS = ICON_GEOMETRY.CORE_END_Y - ICON_GEOMETRY.CORE_START_Y // 16
const DESCENDER_UNITS = ICON_GEOMETRY.CONTENT_END_Y - ICON_GEOMETRY.CORE_END_Y // 5
```

### CSS Vertical Alignment Strategy

For inline icons with descenders, use:
```css
.wikiLinkMultiIcon {
  vertical-align: baseline;
  /* Shift up to account for the top padding in the SVG */
  margin-top: -Xpx; /* calculated based on core content position */
}
```

Or simpler approach with `overflow: visible`:
```css
.papers-overlaid-icon {
  overflow: visible;
}
```

### Error Handling
- If `size` is 0 or negative, use default size
- No special error handling needed - SVG handles edge cases gracefully

### Performance Considerations
- Calculations are simple arithmetic, no performance concerns
- No runtime dependencies or external calls

---

## Testing Strategy

### Unit Tests

**PapersOverlaidOnEachOtherHasNumber**:
- GIVEN height prop provided WHEN rendered THEN uses separate width/height

**WikiLinkHasMultipleTargetNotesIcon**:
- GIVEN size=14 WHEN rendered THEN SVG dimensions allow core content to be ~14px
- GIVEN default size WHEN rendered THEN backward compatible behavior

### Visual Tests (Playwright)
- Screenshot of icon inline with text at various sizes
- Verify badge visibility and alignment

### Integration Tests
- WikiLinkView with multi-note icon displays correctly
- Icon is clickable (hit target includes badge)

---

## Open Questions / Decisions Needed

1. **Exact alignment preference**: Should the papers align with text baseline, middle, or have custom offset?
   - **Recommendation**: Start with `vertical-align: middle` which is current behavior, refine based on visual testing

2. **Size prop semantics clarification**: Should we rename `size` to something more explicit like `coreSize` in `WikiLinkHasMultipleTargetNotesIcon`?
   - **Recommendation**: Keep as `size` for simplicity - the component's documentation explains what it means

3. **Backward compatibility**: Does anything else use these icons that might break?
   - **Analysis needed**: Check if `PapersOverlaidOnEachOtherHasNumber` is used elsewhere
   - Current usage in codebase appears to be only through `WikiLinkHasMultipleTargetNotesIcon`

---

## Alternative Approaches Considered

### Alternative A: ViewBox Manipulation
Modify the viewBox to crop out empty space at top. Rejected because:
- Changes the coordinate system, making maintenance harder
- Badge would still scale proportionally with papers

### Alternative B: Transform Scale
Apply CSS `transform: scale()` to enlarge the icon. Rejected because:
- Affects hit targets
- Can cause blurry rendering
- More complex to calculate alignment

### Alternative C: Two-Layer SVG
Separate papers and badge into two SVG elements. Rejected because:
- Over-engineering for current use case
- Makes the icon more complex to maintain
- Harder to ensure consistent styling

---

## Files Summary

| File | Action | Description |
|------|--------|-------------|
| `thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.tsx` | Modify | Add optional `height` prop for asymmetric sizing |
| `thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.css` | Modify | Add `overflow: visible` |
| `thorg-react-primitives/src/internal/icon/types.ts` | No change | Keep IconBaseProps as-is |
| `thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx` | Modify | Add geometry constants, calculate actual size |
| `thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.css` | Create | Alignment styles |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css` | Modify | Update `.wikiLinkMultiIcon` alignment |
| `thorg-react-primitives/src/external/icon/CLAUDE.md` | Modify | Document the pattern |
