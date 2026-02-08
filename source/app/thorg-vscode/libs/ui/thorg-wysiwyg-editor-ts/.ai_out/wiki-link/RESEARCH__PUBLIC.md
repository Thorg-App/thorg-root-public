# Wiki Link Research

## Summary

- **Custom inline nodes in Milkdown** require three layers: remark plugin (markdown AST parsing), node schema (ProseMirror definition), and optionally input rules (live typing) and NodeViews (custom rendering)
- **Autocomplete/dropdown** can be implemented using Milkdown's `@milkdown/plugin-slash` with customizable triggers (supports `[[` via `trigger` option), or via ProseMirror libraries like `prosemirror-autocomplete` or `prosemirror-suggest`
- **Existing remark wiki-link plugins** (`@portaljs/remark-wiki-link`, `micromark-extension-wiki-link`) handle `[[link]]`, `[[link|alias]]`, and `![[embed]]` syntax - these can be adapted or used directly via `$remark`
- **Async data fetching for NodeViews** follows a placeholder pattern: render initial placeholder synchronously, fetch async data, then update DOM when data arrives
- **Transclusion** is best implemented as a block-level atomic node with either static content rendering or embedded read-only editor for nested content

## Research Questions

1. How to create custom inline nodes (wiki links) in Milkdown 7?
2. How to implement autocomplete triggered by `[[`?
3. How to handle async note title/metadata resolution?
4. How to implement transclusion with embedded content?
5. What existing implementations exist (Obsidian-style, etc.)?

---

## Findings

### 1. Milkdown Custom Node Architecture

Creating a wiki link node in Milkdown requires implementing multiple layers that work together:

**Layer 1: Remark Plugin (`$remark`)**
Parses markdown text into MDAST nodes. Uses `unist-util-visit` to find text nodes containing `[[...]]` patterns and transforms them into custom node types.

```typescript
import { $remark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';

export const remarkWikiLink = $remark('remarkWikiLink', () => () => (tree) => {
  visit(tree, 'text', (node, index, parent) => {
    if (!parent || index === undefined) return;
    const regex = /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g;
    // Split text nodes around wiki link matches
    // Create { type: 'wikiLink', target: '...', alias: '...' } nodes
  });
});
```

**Layer 2: Node Schema (`$node`)**
Defines the ProseMirror node with parseMarkdown/toMarkdown handlers for bidirectional conversion.

```typescript
import { $node } from '@milkdown/utils';

export const wikiLinkNode = $node('wikiLink', () => ({
  group: 'inline',
  inline: true,
  atom: true,  // Cursor cannot enter; treated as single unit
  attrs: {
    target: { default: '' },
    alias: { default: null }
  },
  parseDOM: [{
    tag: 'span[data-wiki-link]',
    getAttrs: (dom) => ({
      target: dom.getAttribute('data-target'),
      alias: dom.getAttribute('data-alias')
    })
  }],
  toDOM: (node) => ['span', {
    'data-wiki-link': '',
    'data-target': node.attrs.target,
    'data-alias': node.attrs.alias,
    class: 'wiki-link'
  }, node.attrs.alias || `[[${node.attrs.target}]]`],
  parseMarkdown: {
    match: (node) => node.type === 'wikiLink',
    runner: (state, node, type) => {
      state.addNode(type, { target: node.target, alias: node.alias });
    }
  },
  toMarkdown: {
    match: (node) => node.type.name === 'wikiLink',
    runner: (state, node) => {
      const { target, alias } = node.attrs;
      const text = alias ? `[[${target}|${alias}]]` : `[[${target}]]`;
      state.addNode('text', undefined, undefined, { value: text });
    }
  }
}));
```

**Layer 3: Input Rule (`$inputRule`) - Optional**
Creates nodes as user types the pattern:

```typescript
import { $inputRule } from '@milkdown/utils';
import { InputRule } from '@milkdown/prose/inputrules';

export const wikiLinkInputRule = $inputRule((ctx) =>
  new InputRule(/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/, (state, match, start, end) => {
    const [, target, alias] = match;
    const node = wikiLinkNode.type(ctx).create({ target, alias: alias || null });
    return state.tr.replaceWith(start, end, node);
  })
);
```

**Layer 4: NodeView (`$view`) - For Custom React Rendering**
For interactive elements like clickable links or showing resolved titles:

```typescript
import { $view } from '@milkdown/utils';
import { useNodeViewFactory } from '@prosemirror-adapter/react';

// React component for wiki link
const WikiLinkComponent: React.FC = () => {
  const { node } = useNodeViewContext();
  const { target, alias } = node.attrs;

  return (
    <span
      className="wiki-link"
      onClick={() => onNavigate(target)}
      contentEditable={false}
    >
      {alias || target}
    </span>
  );
};

// In editor setup
const nodeViewFactory = useNodeViewFactory();
$view(wikiLinkNode, () => nodeViewFactory({
  component: WikiLinkComponent,
  as: 'span',
}));
```

**Key Node Schema Flags:**
| Flag | Purpose |
|------|---------|
| `group: 'inline'` | Inline element (inside paragraph) |
| `inline: true` | Required for inline nodes |
| `atom: true` | No cursor inside, single unit |
| `isolating: true` | Boundary for selection (useful for transclusion blocks) |

### 2. Autocomplete Implementation Approaches

There are three main approaches for implementing `[[` triggered autocomplete:

**Approach A: Milkdown's SlashProvider (Recommended)**

The `@milkdown/plugin-slash` can be configured with custom triggers including `[[`:

```typescript
import { slashFactory, SlashProvider } from '@milkdown/plugin-slash';

const wikiLinkSlash = slashFactory('wikiLink');

// Configure trigger
ctx.set(wikiLinkSlash.key, {
  trigger: '[[',  // Can be string or string[]
  shouldShow: (view) => {
    const content = provider.getContent(view);
    return content?.includes('[[') ?? false;
  }
});

// SlashProvider handles positioning
const provider = new SlashProvider({
  content: menuElement,
  trigger: '[[',
  debounce: 200,
});
```

**Approach B: prosemirror-autocomplete**

A general-purpose autocomplete library that supports bracket triggers:

```typescript
import autocomplete from 'prosemirror-autocomplete';

const options = {
  triggers: [{
    name: 'wikilink',
    trigger: '[[',
    cancelOnFirstSpace: false,
  }],
  onOpen: ({ view, range, filter }) => showDropdown(filter),
  onFilter: ({ filter }) => updateDropdown(filter),
  onEnter: ({ view }) => selectItem(view),
  onClose: () => hideDropdown(),
};

// Add to EditorState plugins
plugins: [...autocomplete(options)]
```

**Approach C: prosemirror-suggest**

From the Remirror project, provides fine-grained control:

```typescript
import { suggest, Suggester } from 'prosemirror-suggest';

const wikiLinkSuggester: Suggester = {
  char: '[[',
  name: 'wiki-link',
  onChange: (params) => updateSuggestions(params.queryText.full),
  onExit: () => closeSuggestions(),
};
```

### 3. Async Data Fetching Pattern for NodeViews

For showing resolved note titles (fetched from server), use the placeholder pattern:

```typescript
const WikiLinkView: React.FC = () => {
  const { node, setAttrs } = useNodeViewContext();
  const [title, setTitle] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    // Interface provided by consumer
    noteResolver.getTitle(node.attrs.target)
      .then(resolvedTitle => {
        if (!cancelled) {
          setTitle(resolvedTitle);
          setLoading(false);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setTitle(null); // Show as broken link
          setLoading(false);
        }
      });

    return () => { cancelled = true; };
  }, [node.attrs.target]);

  if (loading) {
    return <span className="wiki-link loading">[[{node.attrs.target}]]</span>;
  }

  const displayText = node.attrs.alias || title || node.attrs.target;
  const isBroken = title === null;

  return (
    <span
      className={`wiki-link ${isBroken ? 'broken' : ''}`}
      onClick={() => isBroken ? onCreate(node.attrs.target) : onNavigate(node.attrs.target)}
    >
      {displayText}
    </span>
  );
};
```

**Key considerations:**
- **Caching**: Consumer's responsibility per requirements; interface can be `Promise<string | null>`
- **Loading state**: Show raw link text with loading indicator
- **Broken links**: Show with "create note" affordance (different styling/click handler)
- **~30ms latency**: Acceptable for individual links; consider batching for large documents

### 4. Transclusion Implementation

Transclusion (`![[note]]`) embeds content from another note. Two main approaches:

**Approach A: Static Content Rendering (Simpler)**

Fetch and render transcluded content as read-only HTML/markdown:

```typescript
export const transclusionNode = $node('transclusion', () => ({
  group: 'block',
  atom: true,
  isolating: true,
  attrs: { target: { default: '' } },
  toDOM: (node) => ['div', {
    class: 'transclusion',
    'data-target': node.attrs.target
  }],
  // ... parseMarkdown/toMarkdown
}));

// NodeView renders fetched content
const TransclusionView: React.FC = () => {
  const { node } = useNodeViewContext();
  const [content, setContent] = useState<string | null>(null);

  useEffect(() => {
    contentResolver.getContent(node.attrs.target)
      .then(setContent);
  }, [node.attrs.target]);

  return (
    <div className="transclusion">
      <div className="transclusion-header">
        Transcluded from: {node.attrs.target}
      </div>
      <div className="transclusion-content">
        {content ? <MarkdownRenderer content={content} /> : 'Loading...'}
      </div>
    </div>
  );
};
```

**Approach B: Embedded Editor (Complex)**

For editable transclusions, embed a nested Milkdown instance:

```typescript
const TransclusionEditor: React.FC = () => {
  const { node } = useNodeViewContext();
  const [markdown, setMarkdown] = useState('');

  return (
    <div className="transclusion">
      <ThorgMarkdownEditor
        inMarkdown={markdown}
        onUserEdit={(edit) => {
          // Propagate changes to transcluded note
          transclusionService.updateNote(node.attrs.target, edit.outMarkdown);
        }}
      />
    </div>
  );
};
```

**Recursive Transclusion Handling:**
- Track depth to prevent infinite loops
- Maximum depth (e.g., 3-5 levels)
- Visual indicator for truncated recursion

### 5. Existing Implementations Reference

**remark-wiki-link / @portaljs/remark-wiki-link**
- Parses `[[link]]`, `[[link|alias]]`, `[[link#heading]]`, `![[embed]]`
- Configurable alias divider (`|` default, can be `:`)
- Supports path resolution modes (raw, obsidian-short, obsidian-absolute)
- Creates MDAST nodes with `type: 'wikiLink'`

**micromark-extension-wiki-link**
- Lower-level tokenizer for wiki link syntax
- Provides `syntax()` and `html()` extensions
- Configurable `aliasDivider`, `permalinks`, `pageResolver`, `hrefTemplate`

**Milkdown zgrybus/milkdown-mentions-plugin**
- Implements `@mentions` with dropdown
- Uses decorator pattern with React components
- Transforms mentions into links
- Pattern: trigger detection -> queryText -> dropdown -> selection -> node creation

### 6. Alias Configuration Approach

For per-editor alias divider configuration (`[[note|alias]]` vs `[[alias|note]]`):

```typescript
interface WikiLinkConfig {
  aliasDivider: string;  // Default '|'
  aliasPosition: 'after' | 'before';  // Whether alias comes after or before target
}

// Pass via context
const wikiLinkConfigCtx = $ctx<WikiLinkConfig>({
  aliasDivider: '|',
  aliasPosition: 'after',
}, 'wikiLinkConfig');

// Use in remark plugin
const remarkWikiLink = $remark('remarkWikiLink', () => (ctx) => {
  const config = ctx.get(wikiLinkConfigCtx.key);
  return (tree) => {
    // Parse based on config.aliasPosition
  };
});
```

---

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: Full Milkdown Plugin** | Custom $remark + $node + $inputRule + $view | Full control; native integration; type-safe; follows project patterns | More code; requires understanding all layers | Medium | This project (recommended) |
| **B: Adapt existing remark plugin** | Use @portaljs/remark-wiki-link via $remark wrapper | Proven parsing; handles edge cases; less code | Less control; may need adaptation for Milkdown specifics; adds dependency | Low | Rapid prototyping |
| **C: micromark extension** | Use micromark-extension-wiki-link at lower level | Battle-tested tokenizer; handles escapes correctly | Requires micromark->remark->milkdown integration; lowest level | High | Complex syntax requirements |

### Autocomplete Approaches

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Milkdown SlashProvider** | Built-in `@milkdown/plugin-slash` | Native to Milkdown; handles positioning; debounce built-in | Less documentation for non-slash triggers | Low | This project (recommended) |
| **prosemirror-autocomplete** | Curvenote's autocomplete library | Well-documented; battle-tested; supports `[[` | External dependency; not Milkdown-specific | Medium | Feature-rich autocomplete |
| **prosemirror-suggest** | Remirror's suggestion primitives | Fine-grained control; extensive options | More setup; heavier dependency | Medium-High | Complex suggestion requirements |
| **Custom ProseMirror plugin** | Build from scratch using ProseMirror APIs | Total control; no dependencies | Significant effort; edge cases | High | Unusual requirements |

### Transclusion Approaches

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Static rendering** | Fetch and render as read-only HTML | Simple; performant; clear boundaries | Not editable in place | Low | Most use cases |
| **Embedded editor** | Nested Milkdown instance | Editable transclusion; full features | Complex state sync; performance concerns; recursion handling | High | Collaborative editing |
| **Collapsed preview** | Show summary with expand option | Minimal performance impact; clear UX | Extra click to see content | Low | Large documents |

---

## Sources and References

### Milkdown Documentation
- [Milkdown Official Documentation](https://milkdown.dev/)
- [Milkdown Utils API](https://milkdown.dev/docs/api/utils)
- [Milkdown Example: Marker Plugin](https://milkdown.dev/docs/plugin/example-marker-plugin)
- [Milkdown Example: Slash Plugin](https://milkdown.dev/docs/plugin/example-slash-plugin)
- [Milkdown Plugin Slash API](https://milkdown.dev/docs/api/plugin-slash)
- [Milkdown GitHub Repository](https://github.com/Milkdown/milkdown)
- [Milkdown Examples Repository](https://github.com/Milkdown/examples)

### Autocomplete Libraries
- [prosemirror-autocomplete](https://www.npmjs.com/package/prosemirror-autocomplete) - Curvenote's autocomplete plugin
- [prosemirror-suggest](https://www.npmjs.com/package/prosemirror-suggest) - Remirror's suggestion primitives
- [prosemirror-suggestions](https://github.com/quartzy/prosemirror-suggestions) - Quartzy's suggestions plugin

### Wiki Link Parsers
- [@portaljs/remark-wiki-link](https://github.com/flowershow/remark-wiki-link) - Remark plugin for Obsidian-style wiki links
- [micromark-extension-wiki-link](https://github.com/landakram/micromark-extension-wiki-link) - Micromark tokenizer for wiki links
- [Milkdown Mentions Plugin](https://github.com/zgrybus/milkdown-mentions-plugin) - Reference for trigger-based node creation

### ProseMirror Resources
- [ProseMirror Guide](https://prosemirror.net/docs/guide/)
- [ProseMirror Reference](https://prosemirror.net/docs/ref/)
- [@prosemirror-adapter/react](https://www.npmjs.com/package/@prosemirror-adapter/react) - React NodeView adapter
- [Async NodeView Discussion](https://discuss.prosemirror.net/t/async-node-view-rendering/3201)

### Transclusion References
- [MultiMarkdown File Transclusion](https://fletcher.github.io/MultiMarkdown-5/transclusion.html)
- [Hercule - Document Transclusion](https://github.com/jamesramsay/hercule)
- [iA Writer Content Blocks](https://github.com/iainc/Markdown-Content-Blocks)

---

## Open Questions

1. **Alias divider configuration scope**: Should alias position (`[[target|alias]]` vs `[[alias|target]]`) be a global editor config or per-link metadata? Obsidian uses `|` with alias after target; some systems reverse this.

2. **Micromark vs pure remark**: The CLAUDE.md example shows a pure remark/unist-util-visit approach, but production wiki-link parsing may benefit from micromark's robust tokenizer. Need to evaluate if the simpler approach handles all edge cases (escaped brackets, nested syntax, etc.).

3. **Autocomplete data source interface**: What should the interface look like for the note search/autocomplete? Considerations:
   - Debouncing (client vs server responsibility?)
   - Maximum results
   - Fuzzy matching vs prefix matching
   - Metadata returned (title, path, tags, preview?)

4. **Transclusion update propagation**: If transcluded content changes (edited in source note), should the embedding document:
   - Auto-update on SSE push?
   - Show "stale" indicator?
   - Require manual refresh?

5. **Circular transclusion detection**: How to detect and handle `A transcludes B transcludes A`? Options:
   - Track visited set during render
   - Server-side validation on save
   - Max depth limit (simplest)

---

## Recommendation

### Recommended Architecture

For this project, I recommend **Approach A (Full Milkdown Plugin)** with **Milkdown SlashProvider for autocomplete**:

1. **Wiki Link Node**: Implement as custom inline atomic node following the `7_milkdown_doc.md` patterns already in CLAUDE.md
   - Use `$remark` for markdown parsing
   - Use `$node` for schema with `atom: true, inline: true`
   - Use `$inputRule` for live typing conversion
   - Use `$view` with React component for interactive rendering

2. **Autocomplete**: Use `@milkdown/plugin-slash` with `trigger: '[['`
   - Native to Milkdown ecosystem
   - Handles positioning and debouncing
   - Consumer provides note search via interface prop

3. **Transclusion**: Start with **static rendering approach**
   - Implement as block-level atomic node
   - Fetch and render content via consumer-provided interface
   - Add depth tracking for recursive protection
   - Can upgrade to embedded editor later if needed

4. **Async Resolution Interface**:
```typescript
interface WikiLinkResolver {
  /** Get note title from frontmatter. Returns null if note doesn't exist. */
  getTitle(target: string): Promise<string | null>;

  /** Search notes for autocomplete. */
  searchNotes(query: string): Promise<NoteSearchResult[]>;

  /** Get content for transclusion. Returns null if note doesn't exist. */
  getContent(target: string): Promise<string | null>;
}

interface NoteSearchResult {
  path: string;
  title: string;
  preview?: string;
}
```

### Rationale

- **Consistency**: Follows existing Milkdown patterns in the codebase
- **Control**: Full control over rendering, click handling, and styling
- **Performance**: No heavy external dependencies; ~30ms round trip is acceptable
- **Simplicity**: Static transclusion is sufficient for 80% of use cases (Pareto principle)
- **Extensibility**: Can add embedded editing later without architectural changes
