# Research Review: Wiki Link Feature

## Overall Assessment
**Approve with Minor Suggestions**

The research is thorough, well-structured, and provides actionable guidance for implementation. It correctly identifies the multi-layer architecture required for Milkdown custom nodes and provides practical code examples. The recommendation aligns with project patterns documented in `7_milkdown_doc.md`.

---

## Strengths

1. **Comprehensive Layer Coverage**: The research correctly identifies all four layers needed for custom nodes (remark plugin, node schema, input rule, NodeView) and provides concrete code examples for each.

2. **Strong Alignment with Project Patterns**: The code examples follow the exact patterns documented in `7_milkdown_doc.md`, using `$remark`, `$node`, `$inputRule`, and `$view` utilities from `@milkdown/utils`. Uses individual packages as required (not `@milkdown/kit`).

3. **Well-Structured Comparison Tables**: The autocomplete and transclusion approach comparison tables provide clear pros/cons with complexity ratings, enabling informed decision-making.

4. **Practical Interface Design**: The proposed `WikiLinkResolver` interface is clean and follows the project's async boundary architecture (server provides resolution, library is UI-only).

---

## Critical Issues (MUST address)

None. The research is sufficient to proceed with implementation.

---

## Suggestions (Non-blocking)

**[SUGGESTION] Clarify SlashProvider `[[` trigger behavior**
- Issue: The research recommends `@milkdown/plugin-slash` with `trigger: '[['` but provides limited detail on how this differs from the standard `/` slash command behavior. The plugin documentation is primarily focused on `/` triggers.
- Impact: May require investigation during implementation to confirm `[[` works as expected.
- Recommendation: Add a note acknowledging this is less documented and may need validation during implementation spike. Consider `prosemirror-autocomplete` as fallback if SlashProvider doesn't handle `[[` cleanly.

**[SUGGESTION] Input rule vs autocomplete interaction**
- Issue: The research shows both an input rule (`/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/`) that fires on completion AND autocomplete triggered by `[[`. These could conflict - user types `[[`, autocomplete appears, user selects item, but input rule might also fire.
- Impact: Could cause double-node creation or unexpected behavior.
- Recommendation: Note that input rule should likely be disabled when autocomplete is active, OR autocomplete should handle the full flow (prevent input rule from firing).

**[SUGGESTION] Transclusion parsing location**
- Issue: Research mentions transclusion as block-level, but `![[...]]` inside a paragraph is inline text. Need to clarify: does transclusion break out of paragraphs, or can it be inline?
- Impact: Affects node schema design (`group: 'block'` vs `group: 'inline'`).
- Recommendation: Clarify that Obsidian-style transclusion is typically block-level (paragraph break before/after), and the remark plugin may need to handle this specially.

---

## Missing Topics

1. **Keyboard navigation in autocomplete dropdown**: The research covers showing/filtering the dropdown but doesn't address keyboard navigation (arrow keys, Enter to select, Escape to dismiss). This is standard UX but worth noting.

2. **Heading anchor links**: Requirements mention `[[link#heading]]` support but the research regex patterns don't parse the `#heading` suffix. This may be out of scope for initial implementation but should be flagged.

3. **Tag syntax (`#tag-name`)**: Listed in project overview but not covered in this research. Intentional scoping decision or oversight? (Likely intentional - separate feature.)

---

## Questions for Researcher

1. Was the `@milkdown/plugin-slash` with `[[` trigger tested or verified from documentation? The examples shown seem extrapolated from `/` trigger patterns.

2. For the async placeholder pattern in NodeViews, is there a concern about layout shift when titles resolve? Should we reserve space or show skeleton states?

---

## Verdict
**APPROVE**

The research provides sufficient foundation to begin implementation. The identified suggestions are minor and can be addressed during the implementation spike. The recommended architecture (full Milkdown plugin + SlashProvider + static transclusion) is sound and follows the 80/20 principle - it delivers the core functionality without over-engineering.

### Implementation Ready Checklist
- [x] Custom inline node architecture documented
- [x] Autocomplete approach selected with alternatives
- [x] Async data fetching pattern established
- [x] Transclusion approach selected (static rendering)
- [x] Interface design provided
- [x] Project patterns followed (individual packages, $remark/$node/$view utilities)

### Recommended Next Steps
1. Implement basic wiki link node (no autocomplete, no async resolution) as proof of concept
2. Add NodeView with async title resolution
3. Integrate autocomplete with `[[` trigger
4. Add transclusion support
5. Handle alias configuration
