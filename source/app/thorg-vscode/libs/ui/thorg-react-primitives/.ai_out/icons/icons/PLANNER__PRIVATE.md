# PLANNER Private State - Icon Component System

## Session Context

**Date**: 2026-01-28
**Task**: Create implementation plan for icon component system
**Status**: COMPLETE - Plan v2 delivered, READY_FOR_IMPLEMENTATION
**Iteration**: 2

## Revision History

### v2 (Current)
- Addressed all reviewer feedback
- Plan marked as READY_FOR_IMPLEMENTATION

### v1 (Initial)
- Original plan with 4 phases
- Had BaseIcon component
- Used different folder name (StackedPapersWithBadge)

## Key Decisions Made

### Architecture Decisions

1. **Two-layer structure confirmed**:
   - `src/internal/icon/` for visual icons
   - `src/external/icon/` for semantic wrappers
   - Only external icons exported from public API

2. **No BaseIcon component** (Changed in v2):
   - Use `IconBaseProps` type in `types.ts` instead
   - Follows Button pattern (no BaseButton exists)
   - KISS: Don't abstract until pattern proves needed

3. **Inline SVG over external files**:
   - Required for dynamic content (count badge)
   - Better control over styling
   - Theme support via `currentColor`

4. **REQUIRED props for dynamic data**:
   - No magic defaults for counts
   - Explicit is better than implicit
   - Type system enforces usage

5. **External icons = pure wrappers** (Clarified in v2):
   - No CSS files for external icons
   - All styling lives in internal icons
   - External icons only translate props and add semantics

### Naming Conventions Established

- **Internal folder name**: `PapersOverlaidOnEachOtherHasNumber` (existing folder, kept as-is)
  - More descriptive than originally proposed `StackedPapersWithBadge`
  - Follows CLAUDE.md guideline for visual description

- **External**: Semantic meaning (what it represents)
  - Example: `WikiLinkHasMultipleTargetNotesIcon`

### Count Display Logic (Refined in v2)

- `count <= 0`: Display "0"
- `count > 9`: Display "9+"
- Otherwise: Display as-is
- Internal icon accepts any integer
- External icon validates >= 2

## Reviewer Feedback Addressed

### Required Revisions (All Addressed)

1. **Folder naming**: Clarified to use existing `PapersOverlaidOnEachOtherHasNumber`
2. **BaseIcon simplified**: Now types-only, no component
3. **Count edge cases**: Documented <=0 shows "0", >9 shows "9+"

### Suggestions Accepted

1. **Merge Phase 1 and 2**: Accepted - now 3 phases instead of 4
2. **External icons no CSS**: Accepted - explicitly documented

## Files Referenced

- `/src/components/Button/Button.tsx` - Pattern reference
- `/src/components/Button/Button.css` - CSS pattern reference
- `/src/components/Button/Button.test.tsx` - Test pattern reference
- `/.tmp/icon-papers-overlaid-with-number.svg` - Provided SVG template
- `/src/internal/icon/CLAUDE.md` - Naming convention guidance
- `/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/` - Existing empty folder

## Patterns Observed from Button Component

1. Props interface extends HTML element attributes where applicable
2. JSDoc comments on types and components
3. CSS file imported in component
4. BEM-style class naming: `.button`, `.button--primary`
5. Tests use GIVEN/WHEN/THEN pattern
6. Barrel exports from index.ts at component and root level
7. `prefers-color-scheme: light` media query for light mode adjustments
8. **No BaseButton** - each variant handled via props (influenced v2 simplification)

## Phase Breakdown (v2)

1. **Phase 1 (Internal Icon)**: Build types + internal icon together
2. **Phase 2 (External Icon)**: Add semantic wrapper
3. **Phase 3 (Showcase)**: Visual verification

Reduced from 4 phases to 3 by merging infrastructure with first icon.

## Potential Implementation Concerns

1. **SVG text element**: Badge text uses `<text>` element - must ensure font is available
   - Mitigated: Uses `system-ui` font family (always available)

2. **Badge visibility**: Badge must be visible in both themes
   - Mitigated: Badge fill uses `currentColor`, text uses white

3. **Accessibility**: Icons need proper aria-labels
   - Addressed: External icons auto-generate semantic aria-label

## What Would Need Revisiting

If requirements change:
- If icons need to be used outside React (unlikely for this library)
- If count display needs different formatting (e.g., thousands: "1.2k")
- If icons need animation (would add CSS keyframes)
- If a second icon is added and common component extraction becomes worthwhile

## Convergence Status

**REACHED** - Plan is ready for implementation:
- All required revisions addressed
- All suggestions evaluated and accepted where appropriate
- No open questions remain
- Clear acceptance criteria defined
