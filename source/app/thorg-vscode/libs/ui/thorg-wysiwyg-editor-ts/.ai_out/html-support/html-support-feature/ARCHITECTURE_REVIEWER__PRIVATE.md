# Architecture Review - Private Notes

## Review Process Notes

### Files Analyzed
- `ARCHITECT__PUBLIC.md` - Main architecture document
- `proposal-from-researcher.md` - Original proposal
- `src/plugins/wiki-link/` - Existing plugin pattern reference
  - `index.ts` - Export pattern, combined plugin structure
  - `wikiLinkNode.ts` - Node schema with parseMarkdown/toMarkdown
  - `remarkWikiLink.ts` - Remark plugin pattern, MDAST transformation
- `src/plugins/shared/mdastUtils.ts` - Shared utilities pattern

### Key Observations

1. **Codebase is well-structured**: The existing wiki-link plugin is clean and follows SRP. The proposed HTML elements architecture correctly mirrors this pattern.

2. **No existing image handling in codebase**: Searched for "image" in TypeScript files - no matches. This means the image handling is entirely from `@milkdown/preset-commonmark`. Good - means we can override without touching existing code.

3. **Extension mechanism research needed**: Milkdown's documentation and GitHub issues would clarify whether schema override (registering same node name) or another mechanism is preferred. This is a known pattern in ProseMirror (later registered schema wins).

4. **Mark pattern is standard ProseMirror**: Using marks for inline formatting is textbook ProseMirror. The architecture correctly applies this.

## Concerns Not Raised (Minor/Stylistic)

1. **File naming**: `imgNodeExtension.ts` vs `imageNodeExtension.ts` - minor, but `image` would be more consistent with Milkdown's naming.

2. **Test file locations**: Architecture doesn't specify test file locations explicitly, but the codebase pattern (collocated tests) is established.

3. **CSS class naming**: No convention specified for mark CSS classes. Existing codebase uses `.wikiLink` (camelCase). Should HTML elements use similar (`markHighlight`) or different (`thorg-mark-highlight`)?

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Image node extension breaks commonmark | Low | High | Test thoroughly; have `htmlImg` fallback |
| Mark composition edge cases | Medium | Low | Follow ProseMirror mark patterns exactly |
| Regex-based HTML parsing fragility | Low | Medium | Keep regex simple; test edge cases |
| Phase 2-3 scope creep | Low | Low | Defer per PARETO |

## Implementation Recommendations (Internal)

1. **Start with a spike**: Before full Phase 1 implementation, do a minimal spike to confirm image node extension works. Create a test file that loads both commonmark and a custom `$node('image', ...)` to verify last-loaded wins.

2. **Consider `rehype-raw` for parsing only**: While the architecture correctly rejects full rehype-raw integration for rendering, it could potentially be used just for parsing HTML strings in remark plugins. However, regex-based parsing for the limited elements is likely simpler.

3. **Watch for mark exclusivity**: Some marks may need `excludes` configuration (e.g., can you have both `<sub>` and `<sup>` on same text? Probably not meaningful). This is ProseMirror schema territory.

## Questions I Did Not Ask

1. **Toolbar/menu integration**: Architecture doesn't mention how users will apply marks. This is intentional - it's out of scope for the architecture (just parsing/rendering). A separate feature for toolbar would be needed.

2. **Copy/paste behavior**: When pasting HTML with these elements, will they be recognized? This depends on ProseMirror's clipboard parsing using `parseDOM`. The architecture includes `parseDOM` for each node/mark, so paste should work.

3. **Collaborative editing**: The architecture is silent on this. Not a concern for current scope - Thorg's sync is at document level, not operation level.

## Confidence Assessment

- **ARCHITECT's key decisions**: HIGH confidence they are correct
- **Phase 1 implementation success**: MEDIUM confidence (image extension is complex)
- **Phase 2-3 implementation success**: HIGH confidence (follows established mark pattern)

## Notes for Future Reference

If ARCHITECT asks about extension mechanism, the Milkdown pattern is:
```typescript
// Later-registered node with same name replaces earlier one
Editor.make()
  .use(commonmark)  // Registers 'image' node
  .use(myImageExtension)  // Registers 'image' node again - this one wins
```

This is a known ProseMirror pattern where schema is merged and later registrations override.
