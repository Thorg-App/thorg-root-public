# PLANNER__PRIVATE.md - HTML Inline Element Support

## Planning Notes

### Codebase Patterns Observed

1. **Plugin Structure**: Each plugin has its own folder with:
   - `index.ts` - exports and combined plugin
   - `remark*.ts` - MDAST transformation
   - `*Node.ts` or `*Mark.ts` - ProseMirror schema
   - `*.test.ts` - collocated tests
   - Optional `*View.ts/tsx` - React NodeView

2. **Testing Pattern**: Tests use BDD GIVEN/WHEN/THEN pattern with one assertion per test. Tests verify:
   - Serialization logic
   - DOM attributes
   - parseDOM extraction
   - parseMarkdown matching

3. **No Playwright Yet**: Project uses Vitest only. Playwright setup will be new.

4. **Schema Replacement**: The architecture assumes Milkdown's "last-registered-wins" behavior for schema replacement. This is mentioned in the architecture doc and appears to be the standard Milkdown pattern.

### Technical Decisions Made

1. **$nodeSchema vs $node**: The architecture doc uses `$nodeSchema` for schema replacement. Need to verify this is the correct API. Fallback would be `$node` with explicit load ordering.

2. **Marks Serialization**: The standard Milkdown toMarkdown for marks may not output raw HTML. May need custom remark-stringify handler or output as `html` MDAST node.

3. **MDAST `data` Property**: For `isHtmlBr` tracking, using MDAST's `data` property is standard practice. The parseMarkdown runner should check `node.data?.isHtmlBr`.

### Potential Issues Flagged

1. **Mark Parsing Complexity**: Parsing `<mark>text</mark>` from MDAST `html` nodes is more complex than atomic nodes. Need to handle:
   - Opening tag detection
   - Content extraction
   - Closing tag matching
   - Nested tags

   **Resolution**: Added Task 2.0 spike to investigate MDAST structure before implementation.
   Consider starting with simple non-nested cases and adding complexity incrementally.

2. **Schema Override Timing**: The `extendedImageSchema` must load AFTER `commonmark`. Need to verify this works consistently.

3. **Visual Testing**: Project uses MCP-based Playwright (`.playwright-mcp/` directory exists).
   **Resolution**: NOT creating new Playwright test infrastructure. Use existing Playwright MCP tools directly for visual verification during development and review. This follows 80/20 principle.

### Phasing Rationale

- **Phase 1**: Image + BR together because both are atomic elements (not marks) and both extend existing schemas. Good first phase to establish pattern.

- **Phase 2**: All marks together because they share the same remark plugin and parsing pattern. Doing them together avoids duplicate work.

- **Phase 3**: Sub/Sup separated only because they were lower priority. Trivial to implement once Phase 2 pattern exists.

### Review Checkpoint Notes

After each phase:
1. All unit tests must pass
2. Playwright visual tests must pass
3. Round-trip fidelity must be verified
4. No regressions in existing functionality (wiki-links, transclusion, mermaid)

### Open Questions (Resolved)

1. ~~How to handle mark serialization to HTML?~~
   Answer: Use custom toMarkdown that outputs `html` MDAST node type.

2. ~~Should `<u>` and `<ins>` be separate marks?~~
   Answer: No, same mark type, different parseDOM rules.

3. ~~Playwright or just unit tests?~~
   Answer: Unit tests for logic. Use Playwright MCP for visual verification (no new test infrastructure).

4. ~~Where does CSS for marks live?~~
   Answer: `src/plugins/html-elements/htmlElements.css`

### Review Feedback Addressed (Round 1)

- **M1**: Removed Task 1.8 (Playwright infrastructure). Using existing MCP-based Playwright instead.
- **M2**: Added Task 2.0 spike for mark parsing complexity investigation.
- **S2**: Fixed file reference in Task 1.7 from `MilkdownEditorCore.tsx` to `ThorgMarkdownEditor.tsx`.
- **S4**: Added CSS file location `src/plugins/html-elements/htmlElements.css` throughout plan.

### Implementation Order Recommendation

Within each phase, implement in this order:
1. Shared utilities (if any)
2. Remark plugin (MDAST transformation)
3. Tests for remark plugin
4. Node/Mark schema
5. Tests for schema
6. Integration into main plugin
7. Visual tests

This order ensures each component is tested before dependencies are added.

### Notes for Implementer

- Keep functions small and focused (SRP)
- Use descriptive variable names
- Add JSDoc to exported functions
- Follow existing code style exactly
- Don't over-engineer the regex parsing - simple cases first
- When in doubt, look at wiki-link implementation for patterns
