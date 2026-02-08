# Research Review: HTML Support for Milkdown

## Overall Assessment
**Approve**

The research is thorough, well-structured, and provides clear, actionable recommendations. It correctly applies the 80/20 principle and aligns with the project's existing patterns.

---

## What Was Done Well

1. **Strong 80/20 Analysis**: The surgical HTML nodes approach is correctly identified as delivering most value with minimal complexity. This matches the project's existing wiki-link and transclusion patterns.

2. **Comprehensive Comparison Table**: Six distinct approaches are compared across multiple dimensions (complexity, security, use cases). Trade-offs are clearly articulated.

3. **Security-Conscious**: The research appropriately emphasizes security (DOMPurify, allowlist approach, defense in depth) without over-engineering for the recommended surgical approach.

4. **Well-Sourced**: Primary sources (Milkdown GitHub issues, remark/rehype docs, ProseMirror guide) are cited and relevant.

5. **Actionable Open Questions**: The `#QUESTION_FOR_HUMAN` items are well-formulated and decision-relevant (trust level, priority ranking, alternative syntax acceptance).

---

## Critical Issues (must address)

None. The research is sufficient to proceed with implementation planning.

---

## Suggestions (non-blocking)

**[SUGGESTION]** Minor code example refinement
- Issue: The `imgWithSizeNode` example uses `group: 'inline'` but images in markdown context are typically handled as block-level or as a special "leaf" node.
- Impact: Low - implementor will need to verify correct group setting against Milkdown's existing image schema.
- Recommendation: Consider noting that the implementation should extend/override the existing `image` node from commonmark preset rather than creating a parallel node type.

**[SUGGESTION]** Testing considerations
- Issue: No mention of how to test HTML node implementations.
- Impact: Low - testing patterns are documented elsewhere in CLAUDE.md.
- Recommendation: Could add a brief note about round-trip testing (markdown -> editor -> markdown) for the surgical nodes.

---

## Missing Perspectives

The following could strengthen the research but are not blocking:

1. **Backward Compatibility**: What happens to existing content if HTML support is added? (Likely non-issue since content currently lacks HTML, but worth noting)

2. **Performance**: Any performance considerations for parsing HTML in markdown? (Probably negligible for surgical approach)

3. **Upstream Watch**: Is there a Milkdown roadmap item to track for official HTML support? (Mentioned as "major direction" but no timeline)

---

## Verdict

**APPROVE**

The research provides sufficient depth and clarity to proceed with implementation planning. The recommended surgical HTML nodes approach is well-justified and aligns with:
- Project's 80/20 principle
- Existing plugin architecture (wiki-links, transclusion)
- Security best practices (minimal attack surface, allowlist-based)

The open questions are appropriate for stakeholder input before implementation begins.

**Next Step**: Route to stakeholder for answers to `#QUESTION_FOR_HUMAN` items, then proceed to planning phase.
