# Phase 2 Implementation Notes (Private)

## Implementation State

Phase 2 is complete. All text formatting marks (ins, u, mark, kbd) implemented and tested.

## Phase 2 Key Implementation Decisions

### 1. Stack-Based Mark Parsing

The MDAST structure from remark splits HTML mark tags into separate nodes:
```
paragraph
  html: "<mark>"
  text: "content"
  html: "</mark>"
```

Used a stack-based approach to:
1. Track open tags
2. Collect content between opening and closing tags
3. Handle nested marks correctly

### 2. Mark vs Node Architecture

Chose marks over nodes because:
- Marks allow cursor inside text
- Marks compose (bold + italic pattern)
- Better UX for inline formatting

### 3. `<u>` to `<ins>` Normalization

Both `<u>` and `<ins>` map to same `insert` mark type.
Output always serializes to `<ins>` (semantically correct HTML5).

### 4. toMarkdown HTML Output

Used `state.withMark(mark, 'html', undefined, { open: '<tag>', close: '</tag>' })` pattern.
This wraps content with HTML open/close tags during serialization.

## Test Pattern

Tests extract schema logic and test in isolation (same as Phase 1):
- Mock `state.openMark`, `state.next`, `state.closeMark` for parseMarkdown
- Mock `state.withMark` for toMarkdown
- Integration tests verify DOM rendering

## Potential Issues for Future Phases

### Sub/Sup Marks (Phase 3)

Should follow exact same pattern:
1. Add to `HTML_MARK_TAGS` in remarkHtmlMarks.ts
2. Create `subMark.ts` and `supMark.ts` with same schema pattern
3. Add CSS for vertical positioning

### Known Limitations

1. **No input rules**: Users can't type `<mark>` to create marks (must paste)
2. **Attributes ignored**: `<mark class="foo">` ignores the class attribute
3. **Unclosed tags**: `<mark>text` leaves content as HTML nodes (no error shown)
4. **Case sensitivity**: Tags are case-insensitive for matching, always lowercase on output

## Files Modified/Created (Phase 2)

### Created
- `src/plugins/html-elements/marks/remarkHtmlMarks.ts`
- `src/plugins/html-elements/marks/remarkHtmlMarks.test.ts`
- `src/plugins/html-elements/marks/insertMark.ts`
- `src/plugins/html-elements/marks/insertMark.test.ts`
- `src/plugins/html-elements/marks/highlightMark.ts`
- `src/plugins/html-elements/marks/highlightMark.test.ts`
- `src/plugins/html-elements/marks/kbdMark.ts`
- `src/plugins/html-elements/marks/kbdMark.test.ts`
- `src/plugins/html-elements/marks/index.ts`
- `src/plugins/html-elements/marks/SPIKE_FINDINGS.md`
- `src/plugins/html-elements/htmlElements.css`

### Modified
- `src/plugins/html-elements/index.ts` - Added mark imports and exports
- `src/plugins/html-elements/CLAUDE.md` - Updated documentation
- `src/plugins/html-elements/htmlElements.integration.test.tsx` - Added mark tests
- `src/components/ThorgMarkdownEditor.tsx` - Added CSS import

## Visual Verification Performed

Via Playwright MCP:
- `<mark>` - Yellow background visible
- `<ins>` - Underline visible
- `<u>` - Underline visible (same as ins)
- `<kbd>` - Keyboard key styling (border, background, monospace)
- Nested marks - Both highlight and underline visible on same text
- Markdown - Bold and italic still render correctly

Screenshot saved: `.playwright-mcp/html-marks-test.png`

## Build/Test Commands

```bash
# Run all html-elements tests
npx vitest run src/plugins/html-elements/

# Run all tests
npm run test:run

# Start dev server for visual testing
npm run dev
```

## Notes for Phase 3 Implementation

Phase 3 (sub/sup) is straightforward - follow Phase 2 pattern:

1. Add entries to `HTML_MARK_TAGS`:
   ```typescript
   'sub': 'subscript',
   'sup': 'superscript',
   ```

2. Create mark schemas (copy/paste from kbdMark, change type name)

3. Add CSS:
   ```css
   .ProseMirror sub { vertical-align: sub; font-size: 0.8em; }
   .ProseMirror sup { vertical-align: super; font-size: 0.8em; }
   ```

4. Add to index.ts exports

5. Add integration tests
