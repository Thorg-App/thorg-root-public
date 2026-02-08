# HTML Support for Milkdown - Research Report

## Executive Summary

- **Milkdown actively filters HTML** via `filterHTMLPlugin` in `preset-commonmark`; full HTML support is "a major direction" but incomplete upstream
- **Three viable approaches exist**: full remark/rehype pipeline (complex), scoped HTML blocks (safe), or surgical custom nodes (pragmatic)
- **The surgical approach** (custom nodes for specific HTML elements) delivers ~80% of value with minimal complexity - matching this project's existing plugin patterns
- **Security is non-trivial** for raw HTML; DOMPurify is OWASP-recommended; allowlist-based sanitization is essential
- **Pandoc-style attribute syntax** (`![](img.jpg){width=100}`) offers an HTML-free alternative for image sizing

---

## Research Questions

1. How can HTML be supported in Milkdown's Markdown-to-ProseMirror pipeline?
2. What security considerations apply to HTML in a WYSIWYG editor?
3. What approaches have minimal complexity while covering common use cases?
4. How do other editors (TipTap, Lexical) handle this problem?

---

## Findings by Theme

### 1. Remark/Rehype Ecosystem

The unified.js ecosystem provides mature tools for HTML handling in markdown:

**Key Components:**
- **remark-rehype**: Transforms mdast (markdown AST) to hast (HTML AST)
- **rehype-raw**: Parses embedded HTML strings in markdown into proper hast nodes
- **rehype-sanitize**: Sanitizes hast to prevent XSS

**Standard Pipeline:**
```javascript
unified()
  .use(remarkParse)
  .use(remarkRehype, { allowDangerousHtml: true })  // Flag intentionally scary
  .use(rehypeRaw)      // Parse raw HTML strings
  .use(rehypeSanitize) // Security layer
  .use(rehypeStringify)
```

**Trade-offs:**
- Full CommonMark HTML support
- Heavy dependency chain (parse5, etc.)
- Requires careful security configuration
- Not designed for bidirectional WYSIWYG editing

**Source**: [remark-rehype](https://github.com/remarkjs/remark-rehype), [rehype-raw](https://github.com/rehypejs/rehype-raw)

### 2. Milkdown-Specific Patterns

**Current Behavior:**
- `preset-commonmark` includes `filterHTMLPlugin` that strips HTML from markdown
- Removing this plugin allows HTML to pass through as `html` mdast nodes
- Maintainer confirmed HTML/MDX support is a priority but "still far from complete"

**Plugin Architecture:**
This project already uses the `$remark` + `$node` pattern for wiki-links and transclusion. The same pattern applies:

```typescript
// 1. Remark plugin: parse HTML element in markdown to custom mdast node
const remarkImgWithSize = $remark('remarkImgWithSize', () => () => (tree) => {
  visit(tree, 'html', (node, index, parent) => {
    // Match <img src="..." width="..." height="..." />
    // Transform to custom mdast node type
  });
});

// 2. Node schema: define ProseMirror node with attributes
const imgWithSizeNode = $node('imgWithSize', () => ({
  group: 'inline',
  inline: true,
  atom: true,
  attrs: { src: {}, width: {}, height: {}, alt: {} },
  parseMarkdown: { /* match and runner */ },
  toMarkdown: { /* serialize back to HTML */ },
}));
```

**Source**: [Milkdown GitHub Issue #1249](https://github.com/Milkdown/milkdown/issues/1249), [preset-commonmark docs](https://milkdown.dev/docs/api/preset-commonmark)

### 3. ProseMirror Layer

**Schema Constraints:**
- ProseMirror discards content not matching the schema (not configurable)
- Adding new HTML elements requires explicit schema definitions
- NodeViews enable custom React rendering for complex nodes

**Image Sizing:**
- Default schema includes only `src`, `title`, `alt` - no width/height
- Must extend schema to add sizing attributes:

```typescript
const imageWithSizeNode = $node('image', () => ({
  attrs: {
    src: {},
    alt: { default: null },
    title: { default: null },
    width: { default: null },
    height: { default: null },
  },
  parseDOM: [{
    tag: 'img[src]',
    getAttrs: (dom) => ({
      src: dom.getAttribute('src'),
      width: dom.getAttribute('width'),
      height: dom.getAttribute('height'),
      // ...
    })
  }],
  toDOM: (node) => ['img', {
    src: node.attrs.src,
    width: node.attrs.width,
    height: node.attrs.height
  }]
}));
```

**Source**: [ProseMirror Guide](https://prosemirror.net/docs/guide/), [ProseMirror Issue #54](https://github.com/ProseMirror/prosemirror/issues/54)

### 4. Security Approaches

**DOMPurify (Recommended):**
- OWASP-recommended for HTML sanitization
- Uses browser's native DOM parsing (resistant to mXSS attacks)
- Allowlist-based: only explicitly allowed tags/attributes pass through
- Works in browser and Node.js (via jsdom)

```javascript
import DOMPurify from 'dompurify';

const clean = DOMPurify.sanitize(dirty, {
  ALLOWED_TAGS: ['img', 'br', 'ins', 'u'],
  ALLOWED_ATTR: ['src', 'width', 'height', 'alt']
});
```

**sanitize-html:**
- Alternative for Node.js (uses htmlparser2, not DOM)
- Fine-grained control over allowed tags/attributes
- Slightly higher risk of parser-diff attacks vs DOMPurify

**TipTap Experience:**
- Has known XSS vulnerabilities without external sanitization
- Relies on schema to limit tags (not sufficient alone)
- Recommends DOMPurify client-side, sanitize-html server-side

**Key Principle:** Never trust user HTML. Sanitize on input AND output.

**Source**: [DOMPurify](https://github.com/cure53/DOMPurify), [TipTap security discussion](https://github.com/ueberdosis/tiptap/discussions/2845)

### 5. Alternative Solutions

**Pandoc-Style Attributes:**
```markdown
![alt text](image.jpg){width=250px height=200px}
```
- Avoids raw HTML entirely
- Well-defined syntax from Pandoc
- Would require custom remark plugin to parse
- Cleaner markdown output

**remark-directive:**
```markdown
::img{src="image.jpg" width=250 height=200}
```
- Generic extension syntax for markdown
- Scoped and predictable
- Requires custom handling for each directive type

**Scoped HTML Blocks:**
````markdown
```html-block
<div align="center">
  <img src="image.jpg" width="250" />
</div>
```
````
- Contains HTML in fenced blocks
- Clear boundary for sanitization
- Preview-only or limited editing
- Suggested in Issue #1249 discussion

**Source**: [Pandoc Manual](https://pandoc.org/MANUAL.html), [remark-directive](https://github.com/remarkjs/remark-directive)

---

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Full HTML Pipeline** | remark-rehype + rehype-raw + rehype-sanitize | Complete CommonMark HTML support; Battle-tested libraries | Heavy dependencies (parse5); Complex integration with Milkdown; Requires careful security config | High | Apps needing full HTML compatibility |
| **Surgical HTML Nodes** | Custom $node for specific elements (img, br, ins) | Minimal attack surface; Follows existing plugin patterns; Easy to maintain | Limited to predefined elements; Each element needs implementation | Low-Medium | This project (80/20 approach) |
| **Scoped HTML Blocks** | Triple-backtick html-block syntax | Clear security boundary; Contains complexity; Easy to sanitize | Not true inline HTML; Different editing UX; May confuse users | Medium | Untrusted content; CMS-style editing |
| **Pandoc Attributes** | `![](img.jpg){width=100}` syntax | No raw HTML; Clean markdown; Portable | Non-standard; Requires custom parser; Limited to attributes | Medium | Image sizing without HTML |
| **remark-directive** | `::element{attrs}` generic syntax | Extensible; Scoped; Well-documented | Learning curve for users; Requires directive handlers | Medium | Complex custom elements |
| **Remove filterHTMLPlugin** | Allow HTML passthrough | Simple toggle; Immediate effect | No sanitization; Security risk; May break ProseMirror | Low (but risky) | Trusted content only (internal tools) |

---

## Open Questions

1. **#QUESTION_FOR_HUMAN:** What is the trust level of content authors? (Internal team vs public users affects security requirements)

2. **#QUESTION_FOR_HUMAN:** Is server-side sanitization available as a backup layer? (Defense in depth)

3. **#QUESTION_FOR_HUMAN:** Priority ranking: Which HTML elements are most needed?
   - Image sizing (`<img width="..." />`)
   - Line breaks (`<br>`)
   - Underline (`<ins>`, `<u>`)
   - Text alignment (`<p align="center">`)
   - HTML entities (`&nbsp;`, `&ndash;`)
   - Embedded media (`<video>`, `<audio>`)

4. **#QUESTION_FOR_HUMAN:** Is Pandoc-style attribute syntax acceptable as an alternative to HTML for image sizing?

---

## Recommendation

**Recommended Approach: Surgical HTML Nodes (Option 2)**

Based on the 80/20 principle, implementing custom Milkdown nodes for specific HTML elements delivers most of the value with minimal complexity:

### Rationale:

1. **Matches Existing Patterns**: This project already has `wikiLinkNode`, `standardTransclusionNode` - adding `htmlImgNode`, `brNode`, `insNode` follows the same architecture.

2. **Minimal Security Surface**: Only predefined elements with whitelisted attributes are supported. No need for full HTML parser or sanitizer.

3. **Incremental Implementation**: Start with the highest-priority element (image sizing), add others as needed.

4. **Maintainable**: Each node is a focused, testable plugin.

### Suggested Implementation Order:

1. **Phase 1: Image with dimensions** - Covers the primary use case from Issue #1249
   - Parse `<img src="..." width="..." height="..." />`
   - Store as ProseMirror node with sizing attributes
   - Render with proper dimensions
   - Round-trip to identical HTML

2. **Phase 2: Simple inline elements** - `<br>`, `<ins>`/`<u>`
   - Low complexity additions

3. **Phase 3 (if needed)**: Consider Pandoc-style attributes as a cleaner alternative for new content

### Alternative if Full HTML Required:

If the use case genuinely requires full HTML (e.g., importing from HTML-heavy sources), consider:
1. Use rehype-raw + rehype-sanitize in a pre-processing step
2. Transform sanitized HTML to custom Milkdown nodes before editing
3. Accept that round-trip fidelity may be imperfect

---

## Sources

### Primary
- [Milkdown GitHub Issue #1249](https://github.com/Milkdown/milkdown/issues/1249) - Feature request and discussion
- [Milkdown preset-commonmark](https://milkdown.dev/docs/api/preset-commonmark) - Official API docs
- [remark-rehype](https://github.com/remarkjs/remark-rehype) - Markdown to HTML transformation
- [rehype-raw](https://github.com/rehypejs/rehype-raw) - Raw HTML parsing

### Security
- [DOMPurify](https://github.com/cure53/DOMPurify) - XSS sanitizer
- [OWASP XSS Prevention](https://cheatsheetseries.owasp.org/cheatsheets/Cross_Site_Scripting_Prevention_Cheat_Sheet.html)
- [TipTap Security Discussion](https://github.com/ueberdosis/tiptap/discussions/2845)

### ProseMirror
- [ProseMirror Guide](https://prosemirror.net/docs/guide/) - Schema and document model
- [ProseMirror Image Sizing Issue](https://github.com/ProseMirror/prosemirror/issues/54)

### Alternatives
- [Pandoc Manual - Images](https://pandoc.org/MANUAL.html) - Attribute syntax
- [remark-directive](https://github.com/remarkjs/remark-directive) - Extension syntax
- [mdast specification](https://github.com/syntax-tree/mdast) - Markdown AST format

### Other Editors
- [Lexical Serialization](https://lexical.dev/docs/concepts/serialization) - HTML handling approach
- [TipTap Documentation](https://tiptap.dev) - ProseMirror-based editor
