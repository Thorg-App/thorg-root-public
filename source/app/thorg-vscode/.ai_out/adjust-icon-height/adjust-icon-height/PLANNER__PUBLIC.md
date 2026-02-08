# Planner Public Summary: Icon Core Content Sizing

## Key Decision: CSS-Based Scaling at the Semantic Icon Layer

The solution implements typography-inspired sizing at the `WikiLinkHasMultipleTargetNotesIcon` level (not the internal icon), using simple CSS and calculated SVG dimensions.

### Why This Approach

1. **KISS**: No new abstractions - just math and CSS
2. **Encapsulation**: The semantic icon knows its use case and can calculate appropriate sizing
3. **DRY-ready**: If more icons need this, the pattern is clear and extractable
4. **No breaking changes**: Internal icon gets minimal changes (optional `height` prop)

### Core Concept

Typography analogy applied to icons:
- **x-height** (core content) = papers portion = what `size` references
- **descender** = badge = allowed to extend below

When `size=14`:
- Papers portion renders at ~14px height
- Badge extends ~4-5px below
- Total SVG height accommodates both

### Implementation Summary

1. **Phase 1**: Add optional `height` prop to internal icon + `overflow: visible`
2. **Phase 2**: Calculate dimensions in semantic icon based on geometry constants
3. **Phase 3**: Verify alignment in WikiLinkView context
4. **Phase 4**: Document pattern in CLAUDE.md

### Files Changed

| Layer | File | Change |
|-------|------|--------|
| Internal | `PapersOverlaidOnEachOtherHasNumber.tsx` | Add `height` prop |
| Internal | `PapersOverlaidOnEachOtherHasNumber.css` | Add `overflow: visible` |
| External | `WikiLinkHasMultipleTargetNotesIcon.tsx` | Add geometry calculation |
| External | `WikiLinkHasMultipleTargetNotesIcon.css` | New - alignment styles |
| Consumer | `wikiLink.css` | Update alignment |
| Docs | `external/icon/CLAUDE.md` | Document pattern |

### Verification Approach

1. Unit tests for dimension calculations
2. Visual verification with Playwright screenshots
3. Inline text rendering in WYSIWYG editor

### Risk Assessment

**Low risk**:
- Backward compatible (default behavior unchanged)
- Simple arithmetic calculations
- CSS-only alignment changes
- Localized changes to icon components
