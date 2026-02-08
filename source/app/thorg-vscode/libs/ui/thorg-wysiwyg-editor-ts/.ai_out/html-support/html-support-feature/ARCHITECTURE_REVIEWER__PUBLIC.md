# Architecture Review: HTML Inline Element Support

**Document Under Review**: `ARCHITECT__PUBLIC.md`
**Reviewer**: ARCHITECTURE_REVIEWER
**Date**: 2024-01-24
**Status**: **APPROVED**

---

## Re-Review Summary (2024-01-24)

The ARCHITECT has addressed all three major concerns (M1, M2, M3) with clear, implementable solutions. The architecture is now **APPROVED** for implementation.

---

## Concerns Resolution

### M1: Image Node Extension Mechanism - RESOLVED

**Original Concern**: The mechanism for extending commonmark's image node was unspecified.

**Resolution**: The ARCHITECT has provided explicit clarification:

1. **Mechanism**: Schema replacement via `$nodeSchema('image', ...)` using Milkdown's **last-registered-wins** policy
2. **Loading order**: `commonmark` preset first, then `extendedImageSchema` to override
3. **Fallback**: Separate `htmlImg` node if schema replacement proves problematic

The provided code example (lines 332-407) demonstrates the exact implementation with:
- Extended `attrs` including `width` and `height`
- `parseDOM` that extracts dimension attributes from HTML
- `toDOM` that conditionally renders dimensions
- `parseMarkdown` that reads extended MDAST properties
- `toMarkdown` with conditional serialization (HTML vs markdown)

**Verdict**: Adequately addressed. The approach is sound and follows established Milkdown patterns.

---

### M2: HTML `<img>` Transformation Path - RESOLVED

**Original Concern**: The MDAST transformation path from HTML `<img>` (which parses as `html` type) to `image` type was unclear.

**Resolution**: The ARCHITECT has documented the explicit transformation flow (lines 424-493):

1. **Remark parses** `<img>` as `{ type: 'html', value: '<img ...>' }`
2. **remarkHtmlImg plugin intercepts** `html` nodes containing `<img>` tags
3. **Transforms to** `{ type: 'image', url, alt, title, width, height }` (extended `image` MDAST type)
4. **PM schema's `parseMarkdown.match`** catches both standard markdown images and transformed HTML images using `({ type }) => type === 'image'`

The key insight is documented: "The convergence happens at the MDAST level, not the PM level."

**Verdict**: Adequately addressed. The transformation flow is now explicit and implementable.

---

### M3: `<br>` Round-Trip Format - RESOLVED

**Original Concern**: It was unclear whether `<br>` should serialize back to HTML or markdown hard break syntax.

**Resolution**: The ARCHITECT has made a clear decision with rationale (lines 499-549):

1. **Decision**: `<br>` should round-trip to `<br>` (HTML preservation)
2. **Rationale**: User intent preservation, markdown hard breaks are invisible/ambiguous, consistency with other HTML elements
3. **Mechanism**: Track origin via `isHtmlBr` attribute on the hardbreak node
4. **Implementation**:
   - `remarkHtmlBr.ts` adds `data: { isHtmlBr: true }` to MDAST break nodes parsed from `<br>`
   - `brSerializationOverride.ts` checks `node.attrs.isHtmlBr` and serializes to HTML or markdown accordingly

This approach maintains backward compatibility: users who enter hard breaks via Shift+Enter continue to get markdown syntax, while explicit `<br>` input returns HTML.

**Verdict**: Adequately addressed. The decision is clear and the implementation approach is sound.

---

## Original Review Content

### Overall Assessment

The architecture is **well-designed and follows established codebase patterns**. The "surgical HTML nodes" approach is the right choice for this codebase - it aligns with PARETO (80/20), maintains security through allowlisting, and reuses proven patterns from wiki-link and transclusion plugins.

The key decisions (extend vs new node, mark vs node, defer entities) are **well-reasoned and correctly applied**.

---

### Strengths

#### 1. Correct Application of PARETO Principle
- Targets specific, high-value elements rather than generic HTML passthrough
- Defers HTML entities (correct - orthogonal problem, marginal value)
- No input rules initially (correct - KISS, can add if demand emerges)

#### 2. Sound Architecture Decisions

| Decision | Assessment |
|----------|------------|
| **Extend image node** | Correct. Single image concept in editor; conditional serialization (HTML vs markdown) based on attributes is elegant. |
| **Marks for text formatting** | Correct. `<ins>`, `<mark>`, `<kbd>`, `<sub>`, `<sup>` naturally wrap text; marks compose correctly (e.g., `<mark><ins>text</ins></mark>`). |
| **Extend hardbreak for `<br>`** | Correct. Same semantic, different syntax. |

#### 3. Follows Established Patterns
- Directory structure mirrors `wiki-link/`, `standard-transclusion/`
- Component separation (remark plugin, node schema, index.ts) is consistent
- Export pattern with both individual exports and combined plugin matches existing code

#### 4. Security by Design
- Explicit allowlisting - only implemented elements work
- No sanitizer needed because there is nothing to sanitize
- Attribute extraction is targeted, not generic HTML parsing

#### 5. Clear Data Flow Documentation
- Parse and serialize flows are well-documented with ASCII diagrams
- The conditional serialization logic (HTML when width/height present, markdown otherwise) is explicit

---

### Minor Concerns (Non-Blocking)

**m1: Single Remark Plugin for All Marks May Grow Unwieldy**

**Status**: Acceptable as designed. If `remarkHtmlMarks.ts` grows beyond ~150 lines, consider splitting.

**m2: Missing CSS/Styling Considerations**

**Status**: Add a note that each mark/node will need associated CSS (e.g., `html-elements.css` with `.thorg-mark-highlight`, `.thorg-mark-kbd`, etc.).

---

### Simplification Opportunities

The architecture already applies PARETO well:
- Defers entities (correct)
- No input rules initially (correct)
- Single remark plugin for marks (correct DRY application)

No additional simplifications recommended.

---

## Approval Status

### **APPROVED**

The architecture is sound, well-documented, and all major concerns have been adequately addressed.

**Ready for**: DETAILED_PLANNING phase

**Implementation recommendations**:
1. **Phase 1 spike**: Before full implementation, create a minimal test to confirm image node schema replacement works as expected (5-10 lines of code).
2. **CSS planning**: Add a note to Phase 1 about creating `html-elements.css` for element styling.

---

## Summary

| Category | Status |
|----------|--------|
| Requirements Alignment | GOOD - All priority 1-3 elements addressed |
| Component Design | GOOD - Clear boundaries, follows existing patterns |
| Complexity ROI | EXCELLENT - PARETO applied correctly |
| Scalability | GOOD - Phased approach, incremental |
| Security | GOOD - Allowlist-only, no sanitizer needed |
| Maintainability | GOOD - Isolated plugins, testable |
| Clarifications | COMPLETE - M1, M2, M3 resolved |

The architecture demonstrates strong understanding of the codebase patterns and makes correct trade-offs. Approved for implementation.
