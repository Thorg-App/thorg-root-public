# HTML Inline Element Support - Architecture Design

## Summary

This architecture defines how to add inline HTML element support to the Thorg WYSIWYG editor. The design follows the established Milkdown plugin pattern (remark + node schema) already used for wiki-links and transclusion.

The recommended approach is **"surgical HTML nodes"** - creating dedicated ProseMirror nodes for each supported HTML element rather than attempting generic HTML passthrough. This delivers approximately 80% of the value with minimal complexity, aligns with existing codebase patterns, and maintains security through explicit allowlisting rather than sanitization.

---

## Key Decisions Table

| Decision | Options | Recommendation | Rationale |
|----------|---------|----------------|-----------|
| **Image sizing** | A) Extend existing `image` node<br>B) Create separate `htmlImg` node | **A) Extend existing `image` node** | Cleaner UX (single image concept); avoids duplicate node types; markdown `![]()` and HTML `<img>` should resolve to same PM node with optional width/height attrs |
| **Text formatting (`<ins>`, `<mark>`, `<kbd>`)** | A) Marks (inline formatting)<br>B) Atomic nodes | **A) Marks** | Matches ProseMirror's design for inline formatting; allows composition (e.g., `<mark><ins>text</ins></mark>`); consistent with bold/italic pattern |
| **Subscript/superscript** | A) Marks<br>B) Atomic nodes | **A) Marks** | Same rationale as text formatting; these wrap text content |
| **Line break (`<br>`)** | A) Atomic node<br>B) Extend hard_break | **B) Extend existing `hard_break` node** | Milkdown commonmark already has `hardbreak` node for `\n\n` and trailing spaces; `<br>` is just alternate syntax for same concept |
| **HTML entities** | A) Custom entity nodes<br>B) Direct character insertion<br>C) Defer | **C) Defer to separate feature** | 80/20: Entities add complexity for marginal value; modern editors handle Unicode well; can revisit if user demand emerges |
| **Input rules** | A) Provide for all elements<br>B) Only where natural | **B) Only where natural** | `<br>` already has Shift+Enter; marks get toolbar buttons; no clear typing trigger for HTML-style syntax |

---

## Component Architecture

### Overview

```
src/plugins/
  html-elements/                    # NEW: Feature folder
    index.ts                        # Public exports + combined plugin
    CLAUDE.md                       # Feature-specific docs

    img/                            # Priority 1: Image with dimensions
      remarkHtmlImg.ts              # Remark plugin: <img> -> MDAST
      imgNodeExtension.ts           # Extend image node schema with width/height
      index.ts

    br/                             # Priority 1: Line break
      remarkHtmlBr.ts               # Remark plugin: <br> -> MDAST
      index.ts                      # Re-export; may use existing hardbreak

    marks/                          # Priority 2-3: Text formatting marks
      remarkHtmlMarks.ts            # Single remark plugin for all marks
      insertMark.ts                 # $mark: <ins>/<u> -> underline
      highlightMark.ts              # $mark: <mark> -> highlight
      kbdMark.ts                    # $mark: <kbd> -> keyboard
      subMark.ts                    # $mark: <sub> -> subscript
      supMark.ts                    # $mark: <sup> -> superscript
      index.ts

    shared/                         # Shared utilities
      htmlParseUtils.ts             # Regex-based HTML tag parsing
      htmlParseUtils.test.ts
```

### Design Rationale

1. **Feature folder per element category** - Groups related code; follows existing `wiki-link/` pattern

2. **Single remark plugin for marks** - All mark elements (`<ins>`, `<mark>`, `<kbd>`, `<sub>`, `<sup>`) share the same parsing logic; only the tag name differs. One plugin with a tag map avoids code duplication.

3. **Shared HTML parsing utilities** - Regex-based tag extraction (src, width, height, etc.) reusable across element types. NOT a full HTML parser - just targeted attribute extraction.

4. **Extension over duplication** - `imgNodeExtension` extends the existing commonmark image node rather than creating a parallel type. Same for hardbreak and `<br>`.

---

## Data Flow

### Parse Flow: Markdown with HTML -> ProseMirror

```
Markdown Source          MDAST (remark)           ProseMirror
─────────────────────────────────────────────────────────────
<img src="x" width="100">
      │
      ▼
[remarkHtmlImg]  ────────>  { type: 'image',
                              url: 'x',
                              width: '100' }
                                   │
                                   ▼
                            [imgNodeExtension.parseMarkdown]
                                   │
                                   ▼
                            PM Node { type: 'image',
                                      attrs: { src: 'x',
                                               width: 100 } }

<mark>text</mark>
      │
      ▼
[remarkHtmlMarks] ───────>  { type: 'highlight',
                              children: [{ type: 'text',
                                           value: 'text' }] }
                                   │
                                   ▼
                            [highlightMark.parseMarkdown]
                                   │
                                   ▼
                            PM Text with Mark { type: 'highlight' }
```

### Serialize Flow: ProseMirror -> Markdown with HTML

```
ProseMirror                 MDAST                    Markdown
─────────────────────────────────────────────────────────────
PM Node { type: 'image',
          attrs: { src: 'x',
                   width: 100 } }
      │
      ▼
[imgNodeExtension.toMarkdown]
      │
      ▼
Has width/height?
  YES ──────────────────>  { type: 'html',
                             value: '<img src="x" width="100" />' }
                                   │
                                   ▼
                             <img src="x" width="100" />

  NO ───────────────────>  { type: 'image',
                             url: 'x' }
                                   │
                                   ▼
                             ![](x)
```

**Key Insight**: Images serialize to HTML only when width/height are present. Plain images serialize to standard markdown syntax. This preserves markdown simplicity when HTML features are not used.

---

## Approach Recommendation

### Why "Surgical HTML Nodes" Over Alternatives

| Alternative | Why Not |
|-------------|---------|
| **Full HTML pipeline (rehype-raw)** | Heavy dependencies; complex integration; security requires sanitizer; overkill for targeted elements |
| **Remove filterHTMLPlugin** | No sanitization; security risk; HTML nodes don't map to PM schema automatically |
| **Pandoc-style attributes** | Non-standard markdown; learning curve; solves only image sizing, not marks |
| **Generic HTML block** | Read-only rendering; no inline editing; poor UX |

### Why Surgical Approach Works Here

1. **Known, finite set of elements** - We have a priority list, not "support all HTML"
2. **Follows existing patterns** - `wikiLinkNode`, `standardTransclusionNode` already use this approach
3. **Explicit security** - Only implemented elements work; no sanitizer needed
4. **Testable** - Each element is a focused plugin with unit tests
5. **Incremental** - Ship priority 1 first, add priority 2-3 later

---

## Phasing Strategy

### Phase 1: Image with Dimensions (Priority 1)

**Scope**: `<img src="..." width="..." height="..." alt="..." />`

**Components**:
- `remarkHtmlImg.ts` - Parse `<img>` tags in markdown to MDAST
- `imgNodeExtension.ts` - Extend image schema with width/height attrs
- `htmlParseUtils.ts` - Attribute extraction utility (reused in later phases)

**Acceptance**:
- `<img src="photo.jpg" width="300">` round-trips correctly
- Standard `![alt](photo.jpg)` still works (backward compatible)
- Visual rendering respects width/height

**Estimated Complexity**: Medium - requires careful integration with existing image node

### Phase 1b: Line Break (Priority 1)

**Scope**: `<br>` / `<br />`

**Components**:
- `remarkHtmlBr.ts` - Parse `<br>` to MDAST hardbreak
- May reuse existing hardbreak node with no schema changes

**Acceptance**:
- `line1<br>line2` renders as two lines
- Serializes back to `<br>` (not markdown hard break syntax)

**Estimated Complexity**: Low - likely just remark plugin + serialization tweak

### Phase 2: Text Formatting Marks (Priority 2)

**Scope**: `<ins>`, `<u>`, `<mark>`, `<kbd>`

**Components**:
- `remarkHtmlMarks.ts` - Single remark plugin with tag map
- `insertMark.ts`, `highlightMark.ts`, `kbdMark.ts` - PM mark schemas

**Acceptance**:
- `<mark>highlighted</mark>` renders with highlight styling
- Marks can be composed (e.g., `<mark><ins>both</ins></mark>`)
- Round-trip to HTML tags

**Estimated Complexity**: Medium - marks require careful handling but pattern is well-established

### Phase 3: Subscript/Superscript (Priority 3)

**Scope**: `<sub>`, `<sup>`

**Components**:
- Extend `remarkHtmlMarks.ts` to handle these tags
- `subMark.ts`, `supMark.ts` - PM mark schemas

**Acceptance**:
- `H<sub>2</sub>O` renders correctly
- `10<sup>3</sup>` renders correctly

**Estimated Complexity**: Low - follows Phase 2 pattern exactly

---

## Open Questions Resolved

### 1. Extend vs New Node for `<img>`?

**Decision**: Extend existing `image` node

**Rationale**:
- Single image concept in the editor (not confusing "two types of images")
- Markdown `![](url)` and HTML `<img>` are semantically the same
- Commonmark preset's image node is the foundation; we add optional attrs
- Serialization logic decides output format based on presence of width/height

### 2. Mark vs Node for text formatting?

**Decision**: Marks for all text formatting elements

**Rationale**:
- `<ins>`, `<mark>`, `<kbd>`, `<sub>`, `<sup>` all wrap text content
- ProseMirror marks are designed exactly for this (like bold, italic)
- Marks compose correctly (`<mark><ins>text</ins></mark>`)
- Marks allow partial selection and splitting during editing
- Atomic nodes would be wrong - they don't allow cursor inside

### 3. Which elements need input rules?

**Decision**: No new input rules initially

**Rationale**:
- `<br>` already has Shift+Enter (existing hardbreak behavior)
- Marks get toolbar/menu access (standard UX pattern)
- No intuitive typing trigger for HTML-style tags (`<mark>` is awkward to type)
- Can add shortcuts later if UX testing reveals demand
- KISS: avoid complexity without proven need

### 4. Should HTML entities be included?

**Decision**: Defer to separate feature

**Rationale**:
- 80/20: Entities solve a different problem than the core HTML elements
- Modern systems handle Unicode directly (`&nbsp;` -> actual non-breaking space)
- Adding entity support is orthogonal to element support
- Would require different parsing approach (entities can appear anywhere in text)
- Revisit if user demand emerges

---

## Additional Considerations

### Security

The surgical approach is inherently secure:
- Only implemented elements are parsed
- Only implemented attributes are extracted
- No raw HTML passthrough to DOM
- No sanitizer needed because there's nothing to sanitize

### Testing Strategy

Each phase should include:
1. **Unit tests** for remark plugin (MDAST output)
2. **Unit tests** for PM node/mark schema (round-trip)
3. **Integration tests** via Playwright (visual rendering)

### Backward Compatibility

- Existing markdown content continues to work unchanged
- New HTML elements are additive
- If HTML element is not recognized, it passes through as-is (existing behavior)

### Performance

- Regex-based parsing in remark plugins is fast
- No additional dependencies required
- Each element adds minimal overhead to parse/serialize cycle

---

## File Locations Summary

| Component | Path |
|-----------|------|
| Main entry | `src/plugins/html-elements/index.ts` |
| Image extension | `src/plugins/html-elements/img/imgNodeExtension.ts` |
| Image remark | `src/plugins/html-elements/img/remarkHtmlImg.ts` |
| BR remark | `src/plugins/html-elements/br/remarkHtmlBr.ts` |
| BR serialization | `src/plugins/html-elements/br/brSerializationOverride.ts` |
| Marks remark | `src/plugins/html-elements/marks/remarkHtmlMarks.ts` |
| Insert mark | `src/plugins/html-elements/marks/insertMark.ts` |
| Highlight mark | `src/plugins/html-elements/marks/highlightMark.ts` |
| Kbd mark | `src/plugins/html-elements/marks/kbdMark.ts` |
| Sub mark | `src/plugins/html-elements/marks/subMark.ts` |
| Sup mark | `src/plugins/html-elements/marks/supMark.ts` |
| Shared utils | `src/plugins/html-elements/shared/htmlParseUtils.ts` |
| Feature docs | `src/plugins/html-elements/CLAUDE.md` |

---

## Reviewer Feedback Addressed

This section addresses the conditions for approval raised in the architecture review.

### M1: Image Node Extension Mechanism

**Question**: How will the commonmark preset's `image` node be extended?

**Answer**: We will use **schema replacement** via `$nodeSchema('image', ...)`.

Milkdown's schema registration uses a **last-registered-wins** policy. When multiple schemas are registered with the same name, the last one loaded takes precedence. This is the standard Milkdown pattern for customizing preset nodes.

**Implementation approach**:

```typescript
// imgNodeExtension.ts
import { $nodeSchema } from '@milkdown/utils';

export const extendedImageSchema = $nodeSchema('image', (ctx) => ({
  inline: true,
  group: 'inline',
  selectable: true,
  draggable: true,
  marks: '',
  atom: true,
  defining: true,
  isolating: true,
  attrs: {
    src: { default: '', validate: 'string' },
    alt: { default: '', validate: 'string' },
    title: { default: '', validate: 'string' },
    // NEW: Optional dimension attributes
    width: { default: null, validate: 'number|null' },
    height: { default: null, validate: 'number|null' },
  },
  parseDOM: [
    {
      tag: 'img[src]',
      getAttrs: (dom) => {
        const el = dom as HTMLElement;
        return {
          src: el.getAttribute('src') || '',
          alt: el.getAttribute('alt') || '',
          title: el.getAttribute('title') || '',
          width: el.getAttribute('width') ? parseInt(el.getAttribute('width')!) : null,
          height: el.getAttribute('height') ? parseInt(el.getAttribute('height')!) : null,
        };
      },
    },
  ],
  toDOM: (node) => {
    const attrs: Record<string, string> = { src: node.attrs.src };
    if (node.attrs.alt) attrs.alt = node.attrs.alt;
    if (node.attrs.title) attrs.title = node.attrs.title;
    if (node.attrs.width) attrs.width = String(node.attrs.width);
    if (node.attrs.height) attrs.height = String(node.attrs.height);
    return ['img', attrs];
  },
  parseMarkdown: {
    match: ({ type }) => type === 'image',
    runner: (state, node, type) => {
      state.addNode(type, {
        src: node.url as string,
        alt: node.alt as string,
        title: node.title as string,
        width: node.width ?? null,  // Custom property from remarkHtmlImg
        height: node.height ?? null,
      });
    },
  },
  toMarkdown: {
    match: (node) => node.type.name === 'image',
    runner: (state, node) => {
      const { src, alt, title, width, height } = node.attrs;
      if (width || height) {
        // Serialize to HTML when dimensions present
        let html = `<img src="${src}"`;
        if (alt) html += ` alt="${alt}"`;
        if (title) html += ` title="${title}"`;
        if (width) html += ` width="${width}"`;
        if (height) html += ` height="${height}"`;
        html += ' />';
        state.addNode('html', undefined, undefined, { value: html });
      } else {
        // Serialize to standard markdown
        state.addNode('image', undefined, undefined, { url: src, alt, title });
      }
    },
  },
}));
```

**Plugin loading order**: The `extendedImageSchema` must be loaded **after** `commonmark` preset:

```typescript
Editor.make()
  .use(commonmark)       // Defines original 'image' schema
  .use(extendedImageSchema)  // Replaces with extended version
```

**Fallback strategy**: If schema replacement causes unexpected issues (unlikely given Milkdown's design), we have the fallback of creating a separate `htmlImg` node. However, based on Milkdown documentation and source code analysis, schema replacement is the intended customization pattern.

---

### M2: `<img>` Remark Plugin Transformation Path

**Question**: How will HTML `<img>` tags (which appear as `html` type MDAST nodes) converge with markdown images (which appear as `image` type MDAST nodes)?

**Answer**: The remark plugin transforms `html` type nodes containing `<img>` into `image` type nodes with extended properties.

**MDAST node types**:
- **Standard markdown `![alt](url)`** -> MDAST `{ type: 'image', url, alt, title }`
- **HTML `<img src="url" width="100">`** -> MDAST `{ type: 'html', value: '<img ...>' }`

**Transformation flow**:

```
Input: <img src="photo.jpg" width="300" alt="A photo">

Step 1: Remark parses HTML as 'html' type node
        { type: 'html', value: '<img src="photo.jpg" width="300" alt="A photo">' }

Step 2: remarkHtmlImg plugin intercepts 'html' nodes, extracts <img> tags
        if (node.type === 'html' && isImgTag(node.value)) {
          const attrs = parseImgAttributes(node.value);
          // Transform to 'image' type with extended properties
          return {
            type: 'image',
            url: attrs.src,
            alt: attrs.alt,
            title: attrs.title,
            width: attrs.width,   // Extended property
            height: attrs.height, // Extended property
          };
        }

Step 3: Both standard images and transformed HTML images are now 'image' type
        The parseMarkdown.match in imgNodeExtension catches BOTH:
        match: ({ type }) => type === 'image'

Step 4: parseMarkdown.runner reads extended properties if present
        width: node.width ?? null,
        height: node.height ?? null,
```

**Implementation of remarkHtmlImg.ts**:

```typescript
import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Html } from 'mdast';
import { parseImgTag } from '../shared/htmlParseUtils';

export const remarkHtmlImg = $remark('remarkHtmlImg', () => () => (tree: Root) => {
  visit(tree, 'html', (node: Html, index: number | undefined, parent) => {
    if (parent === undefined || index === undefined) return;

    const imgAttrs = parseImgTag(node.value);
    if (!imgAttrs) return; // Not an <img> tag

    // Replace html node with image node (extended with width/height)
    const imageNode = {
      type: 'image' as const,
      url: imgAttrs.src,
      alt: imgAttrs.alt ?? '',
      title: imgAttrs.title ?? '',
      width: imgAttrs.width,   // Custom extension
      height: imgAttrs.height, // Custom extension
    };

    parent.children.splice(index, 1, imageNode);
  });
});
```

**Key insight**: The convergence happens at the MDAST level, not the PM level. By the time the PM schema sees the node, both markdown `![](url)` and HTML `<img>` have been normalized to the same `image` MDAST type.

---

### M3: `<br>` Round-Trip Format

**Question**: Should `<br>` round-trip to `<br>` (HTML) or markdown hard break syntax?

**Answer**: `<br>` should round-trip to `<br>` (HTML preservation).

**Rationale**:
1. **User intent preservation**: If a user writes `<br>`, they chose HTML for a reason (explicitness, compatibility with other tools)
2. **Markdown hard breaks are ambiguous**: Trailing spaces (`  \n`) are invisible and often stripped by formatters; double newline creates a paragraph, not a line break
3. **Consistent behavior**: Other HTML elements (`<img>`, `<mark>`) round-trip to HTML, so `<br>` should too

**Current Milkdown behavior** (from source code analysis):
- `hardbreakSchema.parseDOM` already parses `<br>` tags (line 35: `{ tag: 'br' }`)
- `hardbreakSchema.toMarkdown` serializes to MDAST `break` type (line 60: `state.addNode('break')`)
- MDAST `break` type serializes to markdown hard break syntax (typically `\` or trailing spaces)

**Solution: Custom serialization override**

We need to override the `toMarkdown` behavior to output `<br>` instead of markdown syntax. Two approaches:

**Approach A: Track origin in node attribute** (Recommended)
```typescript
// Add 'isHtmlBr' attribute to hardbreak node
attrs: {
  isInline: { default: false },
  isHtmlBr: { default: false },  // NEW: Track if parsed from <br>
}

// toMarkdown checks attribute
toMarkdown: {
  match: (node) => node.type.name === 'hardbreak',
  runner: (state, node) => {
    if (node.attrs.isHtmlBr) {
      state.addNode('html', undefined, undefined, { value: '<br>' });
    } else if (node.attrs.isInline) {
      state.addNode('text', undefined, '\n');
    } else {
      state.addNode('break');
    }
  },
}
```

**Approach B: Always serialize to `<br>`**
Simpler but changes behavior for markdown-originated hard breaks.

**Recommended**: Approach A - preserves user intent while maintaining backward compatibility. Users who enter hard breaks via Shift+Enter continue to get markdown syntax; users who write `<br>` get HTML back.

**Implementation**:
1. `remarkHtmlBr.ts` transforms `html` nodes containing `<br>` to MDAST `break` nodes with `data: { isHtmlBr: true }`
2. `brSerializationOverride.ts` creates a replacement `hardbreakSchema` with the extended `toMarkdown` logic
3. Load order: `commonmark` -> `brSerializationOverride` (replaces hardbreak schema)

---

## Summary of Implementation Approach

| Concern | Resolution |
|---------|------------|
| **M1: Image extension** | Schema replacement via `$nodeSchema('image', ...)` loaded after commonmark |
| **M2: `<img>` transformation** | Remark plugin transforms `html` MDAST nodes to `image` MDAST nodes with extended properties |
| **M3: `<br>` round-trip** | Track origin via `isHtmlBr` attribute; serialize accordingly |

These clarifications are implementation details that do not change the overall architecture. The "surgical HTML nodes" approach remains correct and well-suited to the requirements.
