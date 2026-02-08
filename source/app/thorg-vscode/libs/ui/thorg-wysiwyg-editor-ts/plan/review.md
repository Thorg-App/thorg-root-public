# Wiki Link High-Level Design Review

**Document Reviewed**: `plan/wiki-link/wiki-link-high-level.md`
**Reviewer**: Claude (AI Assistant)
**Date**: 2026-01-22

---

## Overall Assessment

**READY FOR IMPLEMENTATION**

The high-level design is comprehensive, well-structured, and addresses the critical issues raised in the previous architecture review. The design appropriately follows the 80/20 principle and maintains clean boundaries between UI and business logic.

---

## Previous Review Conditions - Status

The previous architecture review (`ARCHITECTURE_REVIEW__PUBLIC.md`) had two blocking conditions:

| Condition | Status | Notes |
|-----------|--------|-------|
| Document context passing mechanism for NodeViews | ✅ ADDRESSED | Decision #6 clearly specifies React Context with `WikiLinkContext` |
| Specify transclusion depth tracking | ✅ ADDRESSED | Decision #7 specifies path-based loop detection using Note IDs |

**Both conditions are satisfactorily addressed.** The design has evolved from simple depth counting to path-based detection with Note IDs, which is more precise.

---

## Strengths

1. **Clear Interface Design**: `WikiLinkResolver` with `getMetadataForWikiLink` (title + id) and `getContent` is minimal and sufficient
2. **Proper Loop Detection**: Path-based using Note IDs instead of arbitrary max depth - detects actual loops
3. **Well-Defined Scope**: Clear in/out scope with rationale
4. **Comprehensive Test Plan**: `DevWikiResolver` with test scenarios covering loops, nesting, broken links
5. **Phased Implementation**: 5 phases with clear deliverables, each tested before proceeding
6. **Block vs Inline Transclusion**: Thoughtful UX distinction based on context
7. **Dumb UI Principle**: `onWikiLinkClick(target)` without exists flag - consumer fetches fresh status

---

## Minor Gaps to Clarify During Implementation

These are NOT blocking issues, but should be addressed in each relevant phase:

### 1. CSS/Styling Strategy (Phase 1)

**Gap**: Phase 1 mentions "CSS class naming convention" but no detail on:
- Where styles live (CSS modules? global CSS file? styled-components?)
- Integration with existing Nord theme
- Specific class names

**Recommendation**: Define in Phase 1 planning:
```
wiki-link
wiki-link--loading
wiki-link--broken
wiki-link--error
transclusion
transclusion--block
transclusion--inline
transclusion--loop-detected
```

### 2. Loading State UX (Phase 2)

**Gap**: What does user see while `getMetadataForWikiLink` resolves?

**Recommendation**: Render target text immediately with `wiki-link--loading` class (subtle opacity or shimmer). Title resolves within ~30ms so minimal visual impact.

### 3. Read-only Transclusion Enforcement (Phase 3)

**Gap**: Decision #11 says "read-only mode" but doesn't specify implementation.

**Recommendation**: Nested Milkdown configured with ProseMirror's `editable: false` prop. Should be explicit in Phase 3 spec.

### 4. Inline Transclusion Block Content (Phase 3)

**Gap**: "Renders inline" but what if transcluded content has block elements (headers, lists)?

**Recommendation**: Either:
- Strip block elements to inline-safe content (simplest)
- Treat as block transclusion if content contains block elements
- Document this edge case for Phase 3

### 5. Parsing Edge Cases (Phase 1)

**Gap**: Not documented:
- `[[]]` - empty target
- `[[note|]]` - empty alias
- `[[|alias]]` - empty target with alias
- `[[note|a|b]]` - multiple pipes

**Recommendation**: Document behavior in Phase 1:
- Empty target: Render as literal text `[[]]`
- Empty alias: Use target as display
- Empty target with alias: Render as literal text
- Multiple pipes: First pipe is divider, rest is part of alias

---

## Non-Issues (80/20 - Correctly Deferred)

The following are sometimes raised in reviews but are correctly out of scope for V1:

| Topic | Why It's Fine |
|-------|---------------|
| Keyboard navigation | Can be added later without architecture changes |
| Accessibility (ARIA) | NodeViews render semantic HTML; screen reader support is additive |
| Performance (50 links) | Async loading handles this; optimize only if measured issues |
| Copy/paste behavior | ProseMirror handles clipboard; markdown serialization is correct |
| Escape sequences `\[[` | Documented as out of V1 scope |

---

## Evolution from Architecture Doc

The high-level design evolved from `ARCHITECT__PUBLIC.md`. Key changes worth noting:

| Aspect | Architecture Doc | High-Level Design | Assessment |
|--------|------------------|-------------------|------------|
| Autocomplete | In scope with SlashProvider | Explicitly V2/deferred | ✅ Correct (80/20) |
| Interface | `getTitle(target): string \| null` | `getMetadataForWikiLink(target): WikiLinkMetadata \| null` | ✅ Improved (returns id for loop detection) |
| Loop detection | Depth counter | Path-based with Note IDs | ✅ More precise |
| Transclusion content | Not specified renderer | Nested Milkdown (read-only) | ✅ Enables nested wiki-links |

All evolutions are improvements.

---

## Questions for Product Owner (Resolved)

~~These are design choices that could go either way. Defaults are reasonable; only surface if stakeholder has preference:~~

1. **Inline transclusion with block content**: ~~Strip to inline, or auto-promote to block?~~ → **RESOLVED**: V1 always renders as block (simplest). V2 will add true inline rendering.

2. **Multiple alias dividers**: `[[note|display|extra]]` - should "extra" be part of alias or error? (Recommend: part of alias) → *Still open, low priority*

3. **Transclusion loading**: ~~Show skeleton/shimmer or just "Loading..."?~~ → **RESOLVED**: `WikiLinkLoading` component shows target text immediately. V2 can add shimmer/loading icon.

---

## Verdict

### ✅ READY FOR IMPLEMENTATION

The design is complete and addresses all critical concerns from the previous architecture review. The minor gaps identified above can be resolved during each phase's detailed planning - they do not require changes to the high-level design.

**Recommended next step**: Proceed to Phase 0 (Dev bootstrap setup).

---

## Implementation Checklist

Before starting Phase 0:
- [x] Interfaces defined
- [x] Architecture documented
- [x] Loop detection specified
- [x] Context passing mechanism specified
- [x] Test scenarios defined
- [x] Scope boundaries clear

Phase-specific clarifications to add:
- [ ] Phase 1: CSS class naming convention
- [ ] Phase 1: Edge case parsing behavior
- [x] Phase 2: Loading state UX specification (`WikiLinkLoading` component - shows target text immediately)
- [x] Phase 3: Read-only enforcement mechanism (ProseMirror's `editable: false` prop)
- [x] Phase 3: Inline transclusion block content handling (V1: always break to block)
