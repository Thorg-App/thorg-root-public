# Plan Review: Icon Core Content Sizing

## Executive Summary

The plan addresses a real problem (badge shrinks the core papers icon when scaling) with a typography-inspired mental model that is sound. However, the proposed implementation is overcomplicated for what amounts to a simple scale factor calculation. The plan conflates several concepts (asymmetric sizing, CSS alignment, geometry constants) when a simpler approach would suffice.

**Recommendation**: Simplify by removing the `height` prop concept entirely and just calculate the scale factor in `WikiLinkHasMultipleTargetNotesIcon`.

## Critical Issues (BLOCKERS)

### 1. Math Error in Geometry Analysis
- **Issue**: The plan states "Core content vertical span: y=2 to y=18 = 16 SVG units" but this represents the papers, not the "core content" users visually perceive.
- **Impact**: Looking at the actual SVG code, the papers span y=2 to y=18 (16 units), but the viewBox is 24x24. When we want papers to be 14px, we need to scale by `14/16` (not `14/24`), meaning the SVG should be `24 * (14/16) = 21px` not the calculated 18.375px from the plan.
- **Recommendation**: Verify the math. If `size=14` means "papers should be 14px tall", then:
  - Papers occupy 16 SVG units in a 24-unit viewBox
  - Scale factor = 14/16 = 0.875
  - Rendered SVG size = 24 * 0.875 = 21px

### 2. Unnecessary Complexity: Adding `height` Prop to Internal Icon
- **Issue**: Phase 1 proposes adding an optional `height` prop to `PapersOverlaidOnEachOtherHasNumber`.
- **Impact**: This violates SRP - the internal icon should not know about "core content sizing". It adds complexity to an internal component for a single use case.
- **Recommendation**: Keep `PapersOverlaidOnEachOtherHasNumber` unchanged. Let `WikiLinkHasMultipleTargetNotesIcon` calculate the appropriate `size` to pass down and add `overflow: visible` via its own CSS class.

## Major Concerns

### 1. Over-Documentation for a Simple Change
- **Concern**: The plan proposes Phase 4 to "Document the Pattern" in a new CLAUDE.md file.
- **Why**: This is a single icon with a badge. If this pattern becomes common, document then. YAGNI applies.
- **Suggestion**: Skip Phase 4 entirely. A comment in the code is sufficient.

### 2. CSS Alignment Strategy is Speculative
- **Concern**: The plan discusses `vertical-align`, `margin-top`, and `overflow: visible` without testing which actually works.
- **Why**: Typography analogies are nice, but the actual rendering depends on the surrounding DOM context (inline text in a Milkdown/ProseMirror editor).
- **Suggestion**: The current `vertical-align: middle` in the CSS should work. Just add `overflow: visible` and test visually. If alignment is off, adjust then.

### 3. Constants Placement is Inconsistent
- **Concern**: The plan defines `ICON_GEOMETRY` in `WikiLinkHasMultipleTargetNotesIcon` but this hardcodes knowledge of the internal icon's structure.
- **Why**: If `PapersOverlaidOnEachOtherHasNumber` changes, `WikiLinkHasMultipleTargetNotesIcon` breaks silently.
- **Suggestion**: Either:
  - (a) Keep it simple and just use a hardcoded scale factor with a clear comment, OR
  - (b) Export the geometry constants from `PapersOverlaidOnEachOtherHasNumber` if you want the coupling to be explicit.

## Simplification Opportunities (PARETO)

### Current Plan (4 Phases, ~7 file changes)
```
Phase 1: Modify PapersOverlaidOnEachOtherHasNumber (add height prop, overflow CSS)
Phase 2: Modify WikiLinkHasMultipleTargetNotesIcon (geometry constants, calculate size, new CSS file)
Phase 3: Update WikiLinkView integration (review and update CSS)
Phase 4: Document the pattern
```

### Simpler Alternative (1-2 files, same result)
```typescript
// In WikiLinkHasMultipleTargetNotesIcon.tsx
// Papers occupy 16/24 of viewBox. To make papers match requested size, scale up.
const PAPERS_TO_VIEWBOX_RATIO = 16 / 24  // ~0.667
const effectiveSize = size ? size / PAPERS_TO_VIEWBOX_RATIO : undefined

return (
  <PapersOverlaidOnEachOtherHasNumber
    count={targetCount}
    size={effectiveSize}  // e.g., 14 / 0.667 = 21
    className={`wikiLinkMultipleNotes ${className ?? ''}`}
    aria-label={ariaLabel}
  />
)
```

Then add `overflow: visible` to the existing CSS class.

- **Value**: Same visual result. 2-3 lines of code change. No new props, no new files, no phases.

## Minor Suggestions

1. **Test the current behavior first**: Before implementing, verify that simply passing a larger `size` value (e.g., 21 instead of 14) already achieves the desired effect. The plan may be solving a problem that CSS `overflow: visible` alone handles.

2. **Naming nitpick**: "Core content sizing" is verbose. If you keep the approach, just call it "scale factor" in comments.

3. **Open Questions section**: The plan's open question about `vertical-align` preference should be answered by visual testing, not guessing. Use the dev storybook/playground.

## Strengths

1. **Good problem analysis**: The typography analogy (x-height vs. descenders) is a helpful mental model for understanding the problem.

2. **Alternative approaches considered**: The plan explicitly lists and rejects ViewBox manipulation, CSS transform, and two-layer SVG approaches with clear reasoning.

3. **YAGNI awareness**: The plan correctly identifies that extracting to a utility is premature for a single use case.

4. **Backward compatibility**: The plan considers whether other components use these icons and proposes non-breaking changes.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation**:
1. Remove Phase 1 (no changes to internal icon).
2. Simplify Phase 2 to just calculate scale factor and pass adjusted size.
3. Drop Phase 4 (documentation can come later if pattern emerges).
4. Verify the math: confirm that `size / (16/24)` gives the desired visual result.
5. Test with just `overflow: visible` first to see if that alone solves the issue.
