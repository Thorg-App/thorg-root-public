# Plan Review: HTML Inline Element Support

**Reviewer**: Plan Reviewer
**Date**: 2026-01-24
**Plan Version**: PLANNER__PUBLIC.md (revision 2)

---

## Executive Summary

The updated plan has addressed all raised concerns. The Playwright strategy now correctly uses MCP-based tools (no new infrastructure), a spike task has been added for Phase 2 mark parsing, file references are corrected, and CSS file location is specified. The plan is ready for implementation.

**Overall Assessment**: **APPROVED**

---

## Re-review Status: APPROVED

---

## Concerns Resolution

### M1: Playwright Infrastructure - RESOLVED

**Original Concern**: Task 1.8 proposed setting up new Playwright infrastructure which conflicted with existing MCP-based approach.

**Resolution**: Task 1.8 now explicitly states:
- "Use the existing Playwright MCP tools to visually verify"
- "This is NOT a new test infrastructure"
- "No New Files"
- Lists specific MCP tool names (`mcp__playwright__browser_navigate`, `mcp__playwright__browser_snapshot`, etc.)

**Status**: Fully addressed.

---

### M2: Mark Parsing Spike - RESOLVED

**Original Concern**: Phase 2 mark parsing complexity was underestimated; wiki-link pattern doesn't directly apply to marks wrapping content.

**Resolution**: Task 2.0 added as "Spike - Mark Parsing Complexity Investigation" with:
- Clear investigation goals (MDAST structure, prototype parsing)
- Specific procedure (test simple case, nested content, nested marks)
- Documented findings output (`SPIKE_FINDINGS.md`)
- Explicit timebox (2-4 hours)
- Possible outcomes defined (simple vs complex path)

**Status**: Fully addressed.

---

### S2: File Reference - RESOLVED

**Original Concern**: Task 1.7 referenced non-existent `MilkdownEditorCore.tsx`.

**Resolution**: Task 1.7 now correctly references `src/components/ThorgMarkdownEditor.tsx`.

**Status**: Fully addressed.

---

### S4: CSS Location - RESOLVED

**Original Concern**: CSS file location for marks was not specified.

**Resolution**:
- Tasks 2.2, 2.3, 2.4, 3.2, 3.3 all specify `src/plugins/html-elements/htmlElements.css`
- Final file structure (line 713) includes `htmlElements.css` explicitly
- CSS purpose clearly stated: "CSS styles for all HTML elements (marks)"

**Status**: Fully addressed.

---

## Outstanding Items (Non-Blocking)

### Q3: Toolbar Integration for Marks

The original review asked about toolbar/menu integration for marks. This is not addressed in the plan.

**Recommendation**: This is acceptable for initial implementation. Toolbar integration can be added as a follow-up enhancement after marks are working. The plan correctly focuses on the core functionality first (80/20 principle).

---

## Strengths (From Original Review - Unchanged)

1. **Excellent Pattern Adherence**: Correctly follows wiki-link and mermaid patterns
2. **Clear Task Decomposition**: Specific files, dependencies, and purpose per task
3. **Correct Architecture Implementation**: Extends image node, uses marks, tracks origin
4. **Comprehensive Acceptance Criteria**: Testable, specific with input/expected output
5. **Risk Mitigations**: Realistic risks with sensible mitigations
6. **Security Consideration**: Surgical allowlist approach eliminates sanitization complexity
7. **Final File Structure**: Well-organized with collocated tests

---

## Final Verdict

- [x] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

---

## Implementation Authorization

**Phase 1 may begin immediately.** All blocking concerns have been addressed.

The plan correctly:
- Uses existing Playwright MCP for visual verification (no new infrastructure)
- Includes spike task for Phase 2 mark complexity investigation
- References correct file paths
- Specifies CSS file location

**Recommended implementation sequence:**
1. Begin Phase 1 tasks 1.1-1.7
2. Use Playwright MCP for visual verification (Task 1.8)
3. Complete Phase 1 IMPLEMENTATION_REVIEW cycle
4. Proceed to Phase 2 spike (Task 2.0) before full Phase 2 implementation

---

## Summary

The PLANNER has thoroughly addressed all feedback. The phased approach with the added spike task appropriately manages complexity risk. The plan demonstrates good understanding of the codebase patterns and follows PARETO principles (80/20 for visual testing, spike before complex parsing).

**Recommendation**: Proceed with Phase 1 implementation.
