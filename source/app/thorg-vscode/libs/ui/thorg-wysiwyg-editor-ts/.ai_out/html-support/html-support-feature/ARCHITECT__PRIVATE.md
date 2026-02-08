# ARCHITECT Private Notes - HTML Inline Element Support

## State

Architecture design complete. Iteration 1 complete - addressed reviewer feedback (M1, M2, M3).
Ready for re-review.

## Reviewer Feedback Addressed (Iteration 1)

### M1: Image Node Extension Mechanism

**Research findings from Milkdown source**:
- `@milkdown/preset-commonmark/src/node/image.ts` uses `$nodeSchema('image', ...)`
- Milkdown uses last-registered-wins for duplicate schema names
- `$nodeAttr` exists for attribute extension, but full schema replacement is cleaner for our case

**Decision**: Use schema replacement. Create `$nodeSchema('image', ...)` that loads after commonmark.

### M2: `<img>` Remark Plugin Behavior

**Research findings**:
- Standard markdown images become MDAST `{ type: 'image', url, alt, title }`
- HTML `<img>` tags become MDAST `{ type: 'html', value: '<img ...>' }`
- Need to transform at MDAST level before PM sees it

**Decision**: Remark plugin visits `html` nodes, extracts `<img>` tags, transforms to `image` nodes with extended properties (width, height).

### M3: `<br>` Round-Trip Format

**Research findings**:
- `hardbreakSchema.parseDOM` already parses `<br>` (line 35)
- `hardbreakSchema.toMarkdown` serializes to MDAST `break` type
- MDAST `break` becomes markdown hard break syntax, NOT `<br>`

**Decision**: Preserve user intent via origin tracking. Add `isHtmlBr` attribute. Serialize back to `<br>` only if originated from `<br>`.

## Key Decisions Made

1. **Extend image node** - Not a separate htmlImg node. Cleaner, less confusing.

2. **Marks for text formatting** - This was the core architectural question. Marks are correct because:
   - They wrap content (cursor goes inside)
   - They compose (multiple marks on same text)
   - They split during editing (unlike atomic nodes)
   - They match ProseMirror's design intent

3. **No input rules initially** - KISS. Add if proven need.

4. **Defer HTML entities** - Orthogonal problem, different parsing, low priority.

5. **Schema replacement for extensions** - Milkdown's intended pattern for customizing presets.

## Research Documents Reviewed

- RESEARCH__PUBLIC.md - Comprehensive comparison of approaches
- RESEARCH_REVIEW__PUBLIC.md - Approval of surgical approach
- MULTILINE_HTML_RESEARCH.md - Confirms why generic HTML doesn't work
- `node_modules/@milkdown/preset-commonmark/src/node/image.ts` - Schema definition
- `node_modules/@milkdown/preset-commonmark/src/node/hardbreak.ts` - Hardbreak schema

## Existing Patterns Analyzed

Files read:
- `src/plugins/wiki-link/remarkWikiLink.ts` - Remark plugin pattern with visit()
- `src/plugins/wiki-link/wikiLinkNode.ts` - Node schema with parseMarkdown/toMarkdown
- `src/plugins/wiki-link/wikiLinkInputRule.ts` - Input rule pattern
- `src/plugins/wiki-link/index.ts` - Plugin bundling and export pattern
- `src/plugins/wikiFeaturePlugins.ts` - Feature composition pattern
- `src/plugins/shared/mdastUtils.ts` - Shared utilities

## Trade-offs Considered

### Image: Extend vs New Node

Extend wins because:
- User sees "one image type" not two
- Serialization can be smart (HTML only if sizing present)
- Avoids schema conflicts

New node would have meant:
- Parallel handling in editor
- Potential confusion about which to use
- More code

### Marks vs Nodes for Formatting

Marks win because of ProseMirror architecture:
- Marks are designed for inline formatting
- Marks can overlap and compose
- Marks allow cursor positioning inside
- Atomic nodes would break editing UX

### Single vs Multiple Remark Plugins for Marks

Single plugin wins because:
- All marks share same parsing logic
- Only tag name differs
- DRY: One regex pattern, one visitor

### `<br>` Round-Trip Format

Origin tracking wins because:
- Preserves user intent
- Backward compatible with existing hard breaks
- Explicit over implicit

Alternative (always `<br>`) rejected because:
- Changes behavior for markdown-originated hard breaks
- May surprise users who expect markdown output

## Potential Risks

1. **Image node schema replacement complexity** - Mitigated by understanding Milkdown's last-registered-wins pattern.

2. **Mark serialization** - Need to ensure marks serialize to correct HTML tags. May need custom toMarkdown runner.

3. **Ordering with existing plugins** - HTML parsing should happen early in remark pipeline.

4. **`isHtmlBr` attribute roundtrip** - Need to ensure this attribute is not lost during editing operations.

## Open Items for Implementation

1. Verify mark composition works as expected in PM schema

2. Determine exact regex patterns for HTML tag attribute extraction

3. Test schema replacement with existing editor functionality

4. Verify `isHtmlBr` attribute persists through editing operations

## File Structure Updates

Added `brSerializationOverride.ts` to file locations table - this handles the custom serialization for tracking `<br>` origin.

## Future Considerations

- If user demand emerges, could add Pandoc-style attribute syntax as alternative to HTML for images
- Could add toolbar buttons for marks in future UI enhancement
- HTML entities could be added as separate feature if needed
