# Milkdown Plugin Reference (LLM)

WYSIWYG markdown editor on ProseMirror + Remark.

**This project uses individual Milkdown packages** (not `@milkdown/kit`).

## Data Flow
`Markdown -> MDAST -> [parseMarkdown] -> ProseMirror -> DOM -> [toMarkdown] -> MDAST -> Markdown`

## Imports & Setup (Project Style)
```typescript
// Core
import { Editor, rootCtx, defaultValueCtx, editorViewCtx, schemaCtx, remarkStringifyOptionsCtx } from '@milkdown/core';

// Presets
import { commonmark } from '@milkdown/preset-commonmark';
import { gfm } from '@milkdown/preset-gfm';  // tables, strikethrough, task lists

// Theme
import { nord } from '@milkdown/theme-nord';
import '@milkdown/theme-nord/style.css';

// Utilities
import { replaceAll, getMarkdown, insert, $node, $mark, $remark, $inputRule, $view, $command, callCommand } from '@milkdown/utils';
import { InputRule } from '@milkdown/prose/inputrules';

// Listener plugin
import { listener, listenerCtx } from '@milkdown/plugin-listener';

// React integration
import { Milkdown, MilkdownProvider, useEditor, useInstance } from '@milkdown/react';
import { useNodeViewFactory, usePluginViewFactory } from '@prosemirror-adapter/react';
```

## React Integration Pattern
```typescript
function MilkdownEditorCore({ initialValue }: { initialValue: string }) {
  const [loading, getEditor] = useInstance();

  useEditor((root) =>
    Editor.make()
      .config((ctx) => {
        ctx.set(rootCtx, root);
        ctx.set(defaultValueCtx, initialValue);
      })
      .config(nord)
      .use(commonmark)
      .use(gfm)
      .use(listener)
  );

  // Access editor after loading
  useEffect(() => {
    if (loading) return;
    const editor = getEditor();
    // editor.action(getMarkdown()) - get content
    // editor.action(replaceAll(newMarkdown)) - replace content
  }, [loading, getEditor]);

  return <Milkdown />;
}

// Wrap with provider
function App() {
  return (
    <MilkdownProvider>
      <MilkdownEditorCore initialValue="# Hello" />
    </MilkdownProvider>
  );
}
```

## Listening for Changes
```typescript
import { listener, listenerCtx } from '@milkdown/plugin-listener';

Editor.make()
  .config((ctx) => {
    ctx.get(listenerCtx)
      .markdownUpdated((ctx, markdown, prevMarkdown) => { /* content changed */ })
      .focus((ctx) => { /* editor focused */ })
      .blur((ctx) => { /* editor blurred */ });
  })
  .use(listener)
```

## Content Manipulation (Macros)
```typescript
import { getMarkdown, replaceAll, insert } from '@milkdown/utils';

// Get markdown string
const markdown = editor.action(getMarkdown());

// Replace all content
editor.action(replaceAll('# New Content'));

// Insert at cursor (inline: false = block, true = inline)
editor.action(insert('**bold text**', true));
```

## Custom Syntax: Required Layers

### Complete Wiki-Link Example (Inline Node)
This project needs `[[wiki-links]]` - here's the full pattern.

**Note:** Remark examples use `unist-util-visit` - add as dependency: `npm install unist-util-visit`

```typescript
import { $remark, $node, $inputRule } from '@milkdown/utils';
import { InputRule } from '@milkdown/prose/inputrules';
import { visit } from 'unist-util-visit';  // npm install unist-util-visit

// 1. Remark Plugin - parse [[link]] in markdown to MDAST
export const remarkWikiLink = $remark('remarkWikiLink', () => () => (tree) => {
  visit(tree, 'text', (node, index, parent) => {
    if (!parent || index === undefined) return;
    const regex = /\[\[([^\]]+)\]\]/g;
    let match, lastIndex = 0;
    const children: unknown[] = [];

    while ((match = regex.exec(node.value)) !== null) {
      if (match.index > lastIndex) {
        children.push({ type: 'text', value: node.value.slice(lastIndex, match.index) });
      }
      children.push({ type: 'wikiLink', value: match[1] });  // MDAST type
      lastIndex = match.index + match[0].length;
    }
    if (lastIndex < node.value.length) {
      children.push({ type: 'text', value: node.value.slice(lastIndex) });
    }
    if (children.length) {
      parent.children.splice(index, 1, ...children);
    }
  });
});

// 2. Node Schema - ProseMirror node definition
export const wikiLinkNode = $node('wikiLink', () => ({
  group: 'inline',
  inline: true,
  atom: true,  // cursor can't enter
  attrs: { target: { default: '' } },
  parseDOM: [{
    tag: 'span[data-wiki-link]',
    getAttrs: (dom) => ({ target: (dom as HTMLElement).getAttribute('data-target') })
  }],
  toDOM: (node) => ['span', { 'data-wiki-link': '', 'data-target': node.attrs.target, class: 'wiki-link' }, `[[${node.attrs.target}]]`],
  parseMarkdown: {
    match: (node) => node.type === 'wikiLink',  // match MDAST type
    runner: (state, node, type) => {
      state.addNode(type, { target: node.value });
    }
  },
  toMarkdown: {
    match: (node) => node.type.name === 'wikiLink',  // match PM node name
    runner: (state, node) => {
      state.addNode('text', undefined, undefined, { value: `[[${node.attrs.target}]]` });
    }
  }
}));

// 3. Input Rule - live typing creates node
export const wikiLinkInputRule = $inputRule((ctx) =>
  new InputRule(/\[\[([^\]]+)\]\]$/, (state, match, start, end) => {
    const node = wikiLinkNode.type(ctx).create({ target: match[1] });
    return state.tr.replaceWith(start, end, node);
  })
);

// 4. Export combined plugin
export const wikiLinkPlugin = [remarkWikiLink, wikiLinkNode, wikiLinkInputRule].flat();
```

### Tag Syntax Example (`#tag-name`)
```typescript
export const remarkTag = $remark('remarkTag', () => () => (tree) => {
  visit(tree, 'text', (node, index, parent) => {
    if (!parent || index === undefined) return;
    // Match #tag but not inside words (e.g., not "foo#bar")
    const regex = /(?:^|\s)(#[\w-]+)/g;
    // ... similar splitting logic as wiki-link
  });
});

export const tagNode = $node('tag', () => ({
  group: 'inline',
  inline: true,  // required for inline nodes
  atom: true,
  attrs: { name: { default: '' } },
  parseDOM: [{
    tag: 'span[data-tag]',
    getAttrs: (dom) => ({ name: (dom as HTMLElement).getAttribute('data-tag') })
  }],
  toDOM: (node) => ['span', { class: 'tag', 'data-tag': node.attrs.name }, `#${node.attrs.name}`],
  parseMarkdown: {
    match: (n) => n.type === 'tag',
    runner: (state, n, type) => state.addNode(type, { name: n.value })
  },
  toMarkdown: {
    match: (n) => n.type.name === 'tag',
    runner: (state, n) => state.addNode('text', undefined, undefined, { value: `#${n.attrs.name}` })
  }
}));
```

### Transclusion Example (`![[embedded-note]]`)
```typescript
// Similar to wiki-link but with `!` prefix and block-level rendering
export const remarkTransclusion = $remark('remarkTransclusion', () => () => (tree) => {
  visit(tree, 'text', (node, index, parent) => {
    const regex = /!\[\[([^\]]+)\]\]/g;
    // ... splitting logic
  });
});

export const transclusionNode = $node('transclusion', () => ({
  group: 'block',  // block-level, not inline
  atom: true,
  isolating: true,
  attrs: { target: { default: '' } },
  toDOM: (node) => ['div', { class: 'transclusion', 'data-target': node.attrs.target }, `![[${node.attrs.target}]]`],
  // parseMarkdown/toMarkdown similar to wiki-link
}));
```

## Mark Schema (Inline Formatting)
```typescript
import { $mark } from '@milkdown/utils';

export const highlightMark = $mark('highlight', () => ({
  parseDOM: [{ tag: 'mark' }],
  toDOM: () => ['mark', 0],  // 0 = "hole" for content
  parseMarkdown: {
    match: (n) => n.type === 'highlight',
    runner: (state, n, type) => {
      state.openMark(type);
      state.next(n.children);
      state.closeMark(type);
    }
  },
  toMarkdown: {
    match: (m) => m.type.name === 'highlight',
    runner: (state, mark) => state.withMark(mark, 'highlight')
  }
}));
```

## NodeView (Custom React Rendering)
```typescript
import { $view } from '@milkdown/utils';
import { useNodeViewFactory } from '@prosemirror-adapter/react';

// Vanilla JS version
export const wikiLinkView = $view(wikiLinkNode, () => (node, view, getPos) => {
  const dom = document.createElement('span');
  dom.className = 'wiki-link';
  dom.contentEditable = 'false';
  dom.textContent = `[[${node.attrs.target}]]`;
  dom.onclick = () => { /* handle click */ };
  return {
    dom,
    update: (n) => n.type === node.type ? (dom.textContent = `[[${n.attrs.target}]]`, true) : false,
  };
});

// React version - use with useNodeViewFactory from @prosemirror-adapter/react
```

## Commands
```typescript
import { $command, callCommand } from '@milkdown/utils';

// Create command
export const insertWikiLinkCommand = $command('insertWikiLink', (ctx) => (target: string) => {
  return (state, dispatch) => {
    const node = wikiLinkNode.type(ctx).create({ target });
    if (dispatch) dispatch(state.tr.replaceSelectionWith(node));
    return true;
  };
});

// Call command
editor.action(callCommand(insertWikiLinkCommand.key, 'some-note'));
```

## Node Flags Reference
| Flag | Effect |
|------|--------|
| `group: 'inline'` | Inline element (inside paragraph) |
| `group: 'block'` | Block element (paragraph-level) |
| `inline: true` | Must be true for inline nodes |
| `atom: true` | No cursor inside, single unit |
| `isolating: true` | Boundary for selection/deletion |
| `content: 'inline*'` | Can contain inline content |
| `marks: ''` | Disallow marks inside |

## State Methods Quick Reference
**parseMarkdown (MDAST -> PM):**
- `state.addNode(type, attrs)` - add leaf node
- `state.openNode(type, attrs)` / `state.closeNode()` - container nodes
- `state.openMark(type)` / `state.closeMark(type)` - marks
- `state.next(children)` - process child nodes

**toMarkdown (PM -> MDAST):**
- `state.addNode('text', undefined, undefined, { value: '...' })` - text output
- `state.openNode({type, ...})` / `state.closeNode()` - MDAST nodes
- `state.withMark(mark, 'type')` - apply mark with auto-close

## Troubleshooting
- **"Cannot handle unknown node"** -> `parseMarkdown.match` not returning true for MDAST type
- **Not serializing** -> Check `node.type.name` (PM) vs `node.type` (MDAST)
- **Input rule not firing** -> Regex must end with `$`; ensure schema loads before inputRules
- **Command not found** -> Plugin with command not loaded via `.use()`

## Links
[Milkdown](https://milkdown.dev) | [ProseMirror](https://prosemirror.net/docs/guide/) | [MDAST](https://github.com/syntax-tree/mdast) | [Examples](https://github.com/Milkdown/examples)
