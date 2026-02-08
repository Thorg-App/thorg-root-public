# Plan Review - Private Notes

## Review Session: 2026-01-24

### Files Examined

1. `PLANNER__PUBLIC.md` - The plan under review
2. `ARCHITECT__PUBLIC.md` - Approved architecture
3. `src/plugins/wiki-link/remarkWikiLink.ts` - Pattern reference (remark plugin)
4. `src/plugins/wiki-link/wikiLinkNode.ts` - Pattern reference (node schema)
5. `src/plugins/wiki-link/index.ts` - Pattern reference (plugin composition)
6. `src/plugins/mermaid/remarkMermaid.ts` - Pattern reference (node replacement)
7. `src/components/ThorgMarkdownEditor.tsx` - Integration point
8. `package.json` - Dependencies check

### Key Findings

1. **No existing Playwright config** - Glob returned no `playwright.config.ts`. Project uses MCP Playwright (`.playwright-mcp/` exists). This is a significant concern for Task 1.8.

2. **File naming mismatch** - Plan references `MilkdownEditorCore.tsx` but it's actually a function inside `ThorgMarkdownEditor.tsx`. Minor issue.

3. **Existing shared utils pattern** - `src/plugins/shared/mdastUtils.ts` exists, suggesting htmlParseUtils might belong there instead of `html-elements/shared/`.

4. **Mark parsing is genuinely complex** - Unlike wiki-links (regex on text nodes), marks need to handle:
   - Content between tags
   - Nested marks
   - Mixed with existing markdown marks (bold, italic)

   The plan acknowledges this ("Pattern Note: Unlike wiki-links...") but may underestimate the implementation effort.

5. **No CSS files specified for marks** - The plan mentions CSS rules but doesn't add explicit tasks for creating CSS files.

### Decisions Made

- **APPROVED WITH MINOR REVISIONS** because:
  - Phase 1 is solid and follows patterns correctly
  - Issues are addressable without fundamental plan changes
  - Phased approach allows iteration

- Did NOT reject because:
  - No blocking technical issues
  - Plan is faithful to approved architecture
  - Task decomposition is reasonable

### Potential Risks Not Raised

1. **Schema replacement timing** - If commonmark's image schema loads after the extension, it would override our extension. The plan addresses this with "load order" notes, which is correct.

2. **remark-stringify HTML output** - The `toMarkdown` for marks needs to output HTML tags, which may require custom remark-stringify handlers (similar to existing bracket escaping workaround in ThorgMarkdownEditor.tsx).

3. **MDAST type pollution** - Adding custom properties like `width`, `height` to image nodes pollutes the MDAST types. TypeScript may complain. Plan doesn't address type safety.

### Follow-up for Next Phase

- Monitor Phase 1 implementation for schema replacement issues
- Request Phase 2 spike results before reviewing Phase 2 detailed plan
- Verify Playwright testing strategy decision with human

### Human Escalation Needed

Flagged in public review:
- Q1: Playwright testing strategy clarification needed
