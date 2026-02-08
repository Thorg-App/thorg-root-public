# Spike Findings: MDAST Structure for HTML Marks

**Date**: January 2026
**Spike Task**: 2.0 - Mark Parsing Complexity Investigation

## Key Finding

HTML mark elements (`<mark>`, `<ins>`, `<u>`, `<kbd>`) are parsed by remark as **separate HTML nodes** for opening and closing tags, with content nodes in between.

## MDAST Structure

### Simple Case: `<mark>text</mark>`

```
paragraph
  html: "<mark>"        # Opening tag is separate html node
  text: "text"          # Content is text node
  html: "</mark>"       # Closing tag is separate html node
```

### With Surrounding Text: `before <mark>middle</mark> after`

```
paragraph
  text: "before "
  html: "<mark>"
  text: "middle"
  html: "</mark>"
  text: " after"
```

### Nested Markdown Content: `<mark>hello **bold** world</mark>`

```
paragraph
  html: "<mark>"
  text: "hello "
  strong              # Markdown formatting is preserved as normal MDAST
    text: "bold"
  text: " world"
  html: "</mark>"
```

### Nested HTML Marks: `<mark><ins>both</ins></mark>`

```
paragraph
  html: "<mark>"
  html: "<ins>"
  text: "both styles"
  html: "</ins>"
  html: "</mark>"
```

## Implementation Implications

### What This Means for remarkHtmlMarks

1. **Pattern Matching Required**: We need to match opening tags `<mark>`, find content between, and match closing tags `</mark>`.

2. **Sibling-Based Processing**: Opening/closing tags are siblings in the paragraph children array, not parent-child relationships.

3. **Stack-Based Approach**: For nested marks, need to track which marks are "open" to properly match closing tags.

4. **Content Collection**: Must collect all nodes between opening and closing tags as children of the mark.

5. **Markdown Interoperability**: Markdown formatting (bold, italic) inside marks is already parsed correctly by remark - we just need to wrap it.

### Algorithm Sketch

```typescript
// For each paragraph, process children as a sequence:
// 1. Scan for opening tags (e.g., <mark>, <ins>)
// 2. Track open marks on a stack
// 3. Collect content until matching closing tag
// 4. Transform to mark MDAST node with collected children
// 5. Handle nesting via stack

// Example transformation:
// Input children:  [html:"<mark>", text:"foo", html:"</mark>"]
// Output children: [{ type: 'highlight', children: [text:"foo"] }]
```

### Complexity Assessment

**Medium Complexity** - More complex than `<br>` (single node replacement) but manageable:

1. Need stack-based parsing for proper nesting
2. Need to handle content between tags (not just replace single node)
3. Need to preserve/pass through nested markdown formatting

**Recommendation**: Proceed with full implementation. The structure is predictable and well-suited to a stack-based approach.

## Edge Cases to Handle

1. **Unclosed tags**: `<mark>text` - probably ignore (leave as html node)
2. **Mismatched nesting**: `<mark><ins>text</mark></ins>` - process in order, may not render perfectly
3. **Self-closing marks**: `<mark/>` - treat as invalid, leave as html node
4. **Attributes on marks**: `<mark class="foo">` - initially ignore attributes (KISS)
5. **Multiline content**: Works fine - text nodes can contain newlines

## Files Removed After Spike

- `spike.mdast.test.ts` - Temporary test file, will be deleted

## Next Steps

1. Implement `remarkHtmlMarks.ts` with stack-based approach
2. Start with simple non-nested case, add nesting support
3. Test thoroughly with the edge cases identified above
