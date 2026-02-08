# Multi-line HTML Elements in Milkdown: Research Findings

## Summary

- Multi-line HTML elements like `<details>` are **split into multiple mdast nodes** by remark-parse when blank lines are present
- The blank line is the **mode switch trigger** per CommonMark spec - markdown parsing resumes after a blank line
- `<details>` and `<summary>` ARE in CommonMark's Type 6 block-level tag list
- ProseMirror fundamentally **cannot mix block and inline content** in a single node
- Milkdown has explicitly **rejected native HTML support** due to schema incompatibility and security concerns

## Research Questions Answered

### 1. How does mdast handle multi-line HTML?

**Critical Finding**: The behavior depends entirely on **blank lines**.

**Without blank line** - Single HTML node containing everything:
```markdown
<details class="bordered-when-open">
<summary>Summary</summary>
Details without blank line
</details>
```
Produces:
```json
{
  "type": "html",
  "value": "<details class=\"bordered-when-open\">\n<summary>Summary</summary>\nDetails without blank line\n</details>"
}
```

**With blank line** - Multiple nodes, markdown IS parsed:
```markdown
<details class="bordered-when-open">
<summary>Summary</summary>

Details
more details
</details>
```
Produces THREE separate nodes:
1. `html` node: `<details class="bordered-when-open">\n<summary>Summary</summary>`
2. `paragraph` node: `Details\nmore details` (markdown mode!)
3. `html` node: `</details>`

### 2. Can markdown be rendered inside HTML blocks?

**Yes, BUT only after a blank line**. This is CommonMark's "mode switch" behavior:

```markdown
<details>
<summary>Click me</summary>

**Bold** and *italic* inside

- list item 1
- list item 2
</details>
```

Produces:
1. `html` node: opening tags
2. `paragraph` node with `strong` and `emphasis` children (fully parsed!)
3. `list` node with `listItem` children (fully parsed!)
4. `html` node: `</details>`

### 3. CommonMark HTML Block Rules

`<details>` triggers **Type 6** HTML block parsing:
- Type 6 tags: `address`, `article`, `aside`, `details`, `div`, `summary`, `table`, etc.
- **End condition**: Blank line or end of document
- Can interrupt paragraphs

### 4. ProseMirror Schema Considerations

From the Milkdown maintainer:
> "HTML tags has both inline and block types, which cannot be supported by prosemirror schema."

ProseMirror strictly separates:
- Block nodes (`group: 'block'`)
- Inline nodes (`group: 'inline'`)

**Mixing is not allowed.** A `<details>` element that contains both block content (paragraphs, lists) and the element itself being block-level is architecturally challenging.

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Raw passthrough** | Store entire HTML block as opaque string, render as `dangerouslySetInnerHTML` | Simple, preserves original | No editing inside, XSS risk, no markdown parsing | Low | Read-only HTML display |
| **Split node handling** | Handle opening/closing HTML as separate nodes, let markdown flow between | Markdown IS parsed, matches mdast structure | Complex state tracking, need to pair open/close tags, serialization tricky | High | Full markdown-inside-HTML support |
| **Semantic custom nodes** | Create specific nodes like `detailsNode` with structured schema | Type-safe, editable, no XSS | Must implement per element, not generic HTML | Medium | Known set of HTML elements |
| **MDX approach** | Use remark-mdx to parse JSX-style components | Full component support, React-native | Heavy dependency, different syntax, learning curve | High | React-centric applications |

## Key Implications for Thorg

1. **The "surgical HTML node" approach has limitations**:
   - If the HTML has no blank lines, it's one opaque blob - cannot edit markdown inside
   - If the HTML has blank lines, it's split into multiple nodes requiring coordination

2. **For `<details>` specifically**:
   - Users typically WANT markdown inside (bold, lists, etc.)
   - This means blank lines ARE present in typical usage
   - Therefore: opening tags, content, and closing tags are THREE separate mdast nodes

3. **Recommended approach for `<details>`**:
   - Create a **semantic `detailsNode`** with structured schema
   - Schema: `{ summary: string, content: ProseMirror content }`
   - This is more maintainable than trying to track raw HTML fragments

## Sources

- [CommonMark Spec 0.31.2 - HTML Blocks](https://spec.commonmark.org/0.31.2/)
- [mdast specification - HTML node](https://github.com/syntax-tree/mdast)
- [Milkdown Issue #105 - HTML tag support rejection](https://github.com/Milkdown/milkdown/issues/105)
- [Milkdown Issue #1249 - Limited HTML support feature request](https://github.com/Milkdown/milkdown/issues/1249)
- [unified - HTML and remark recipe](https://unifiedjs.com/learn/recipe/remark-html/)
- [ProseMirror Schema Guide](https://github.com/ProseMirror/website/blob/master/markdown/guide/schema.md)

## Open Questions

1. How should we serialize a `detailsNode` back to markdown? Preserve blank lines for compatibility?
2. Should we support arbitrary attributes on `<details>` (like `class="bordered-when-open"`)? Or just `open`?
3. What about nested `<details>` elements?

## Recommendation

**Do NOT attempt generic multi-line HTML support.** Instead:

1. Identify specific HTML elements Thorg needs (e.g., `<details>`, `<kbd>`, `<mark>`)
2. Create semantic ProseMirror nodes for each with proper schemas
3. Handle serialization to preserve markdown-compatible output
4. This follows Milkdown's recommended pattern: "custom syntax extensions through the plugin system"
