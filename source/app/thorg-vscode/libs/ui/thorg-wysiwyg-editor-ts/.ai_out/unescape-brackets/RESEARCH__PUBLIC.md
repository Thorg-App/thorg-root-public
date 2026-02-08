# Research: Preventing Bracket Escaping in Milkdown Markdown Serialization

## Summary

- **Escaping occurs in `remark-stringify`** (via `mdast-util-to-markdown`), not in Milkdown itself
- The `unsafe` array in `mdast-util-to-markdown/lib/unsafe.js` defines patterns for characters that trigger escaping (including `[`, `]`, `(`, `)`)
- Milkdown exposes `remarkStringifyOptionsCtx` which accepts remark-stringify `Options` including `handlers` and `unsafe` overrides
- **Custom text handler** is the simplest approach: override the `text` handler to post-process and unescape brackets
- Modifying `unsafe` patterns is more surgical but complex; custom handler is more robust for this use case

## Research Questions

1. WHERE does the escaping happen in the Milkdown serialization pipeline?
2. WHAT is the idiomatic way to customize serialization in Milkdown?
3. WHAT are the available approaches with trade-offs?
4. WHICH approach is simplest and most robust (PARETO principle)?

## Findings

### 1. Serialization Pipeline Architecture

```
ProseMirror Document
       │
       ▼
SerializerState.run() ─── @milkdown/transformer
       │
       ▼
remark AST (mdast)
       │
       ▼
remark.stringify() ─── remark-stringify
       │                      │
       ▼                      ▼
mdast-util-to-markdown  ←── unsafe patterns
       │                      │
       ▼                      ▼
state.safe() ─────────── escaping logic
       │
       ▼
Markdown string (with escapes)
```

**Key file locations:**
- `/node_modules/@milkdown/core/src/internal-plugin/serializer.ts` - Creates serializer
- `/node_modules/@milkdown/transformer/src/serializer/state.ts` - SerializerState.toString()
- `/node_modules/@milkdown/core/src/__internal__/remark-handlers.ts` - Milkdown's custom handlers
- `/node_modules/mdast-util-to-markdown/lib/unsafe.js` - Default escape patterns
- `/node_modules/mdast-util-to-markdown/lib/util/safe.js` - Actual escaping logic

### 2. Where Escaping Happens

The `unsafe.js` file defines patterns that trigger escaping. Relevant entries for brackets:

```javascript
// Lines 121-129 in mdast-util-to-markdown/lib/unsafe.js
{atBreak: true, character: '['},
{character: '[', inConstruct: 'phrasing', notInConstruct: fullPhrasingSpans},
{character: '[', inConstruct: ['label', 'reference']},
{character: ']', inConstruct: ['label', 'reference']},
// Also for parentheses:
{character: '(', inConstruct: 'destinationRaw'},
{before: '\\]', character: '(', inConstruct: 'phrasing', notInConstruct: fullPhrasingSpans},
```

The `safe()` function in `safe.js` then uses these patterns to determine which characters to escape with backslash.

### 3. Milkdown's Customization Points

Milkdown provides `remarkStringifyOptionsCtx` (in `@milkdown/core`):

```typescript
// From @milkdown/core/src/internal-plugin/atoms.ts
export const remarkStringifyOptionsCtx = createSlice(
  {
    handlers: remarkHandlers,
    encode: [],
  } as Options,
  'remarkStringifyOptions'
)
```

This accepts `remark-stringify` Options which include:
- `handlers` - Custom handlers for specific node types (text, emphasis, etc.)
- `unsafe` - Override escape patterns (additive, can't remove defaults easily)
- `encode` - Characters to encode as entities instead of escaping

### 4. Milkdown's Existing Custom Handlers

Milkdown already customizes the `text` handler in `@milkdown/core/src/__internal__/remark-handlers.ts`:

```typescript
export const remarkHandlers: Required<Options>['handlers'] = {
  text: (node, _, state, info) => {
    const value = node.value
    if (/^[^*_\\]*\s+$/.test(value)) {
      return value
    }
    return state.safe(value, { ...info, encode: [] })
  },
  // ... strong and emphasis handlers
}
```

This shows the pattern for customizing handlers via `remarkStringifyOptionsCtx`.

## Approaches Comparison Table

| Approach | Description | Complexity | Robustness | Trade-offs | Best For |
|----------|-------------|------------|------------|------------|----------|
| **A: Custom text handler (post-process)** | Override `text` handler to call `state.safe()` then unescape `\[`, `\]`, `\(`, `\)` | **Low** | **High** | Simple string replace; minimal code change; may unescape intentional escapes | General use, wiki-links `[[]]` and empty links `[]()` |
| **B: Modify unsafe patterns** | Provide custom `unsafe` array to remove bracket patterns | **Medium** | **Medium** | Additive by default; need to recreate entire pattern set; may break valid link escaping | Fine-grained control, when you need to preserve *some* bracket escaping |
| **C: remark plugin (AST transform)** | Create remark plugin to detect and mark bracket sequences for special handling | **High** | **High** | More code; proper handling of edge cases; integrates with remark ecosystem | Complex syntax like proper wiki-link support with parsing |
| **D: Fork remark-stringify** | Use enkidevs/remark-stringify fork with opt-out escaping | **Low** (integration) | **Medium** | External dependency; may diverge from upstream; version compatibility | If you need broad escape control across many characters |

## Sources

### Official Documentation
- [Milkdown - Plugin Driven WYSIWYG Markdown Editor](https://milkdown.dev/)
- [Milkdown Getting Started](https://milkdown.dev/docs/guide/getting-started)
- [Milkdown Core API](https://milkdown.dev/docs/api/core)

### Source Code (in node_modules)
- `@milkdown/core/src/internal-plugin/atoms.ts` - remarkStringifyOptionsCtx definition
- `@milkdown/core/src/__internal__/remark-handlers.ts` - Custom handler examples
- `mdast-util-to-markdown/lib/unsafe.js` - Default escape patterns
- `mdast-util-to-markdown/lib/util/safe.js` - Escaping implementation

### Related Discussions
- [remark-stringify formatting questions](https://github.com/orgs/remarkjs/discussions/1166)
- [Avoiding unnecessary escaping in links](https://github.com/orgs/remarkjs/discussions/885)
- [mdast-util-to-markdown GitHub](https://github.com/syntax-tree/mdast-util-to-markdown)
- [enkidevs remark-stringify fork](https://github.com/enkidevs/remark-stringify)

## Open Questions

1. **Should `[[wiki-link]]` be parsed as a custom node type?** - If yes, Approach C (remark plugin) becomes more appropriate for full wiki-link support
2. **What about intentional escapes?** - If user types `\[\]` intentionally, post-processing might incorrectly unescape it
3. **Version compatibility** - remark-stringify/mdast-util-to-markdown APIs may change; need to verify against installed versions

## Recommendation

**Approach A: Custom text handler with post-processing** is recommended.

### Rationale

1. **PARETO (80/20)**: Solves the immediate problem (`[]()` and `[[]]` appearing escaped) with minimal code
2. **KISS**: Simple string replacement in a handler override
3. **Low Risk**: Extends existing Milkdown pattern (they already override handlers)
4. **Reversible**: Easy to remove or modify without deep integration

### Implementation Sketch

```typescript
// In editor configuration
import { remarkStringifyOptionsCtx } from '@milkdown/core';

editor.config((ctx) => {
  ctx.update(remarkStringifyOptionsCtx, (prev) => ({
    ...prev,
    handlers: {
      ...prev.handlers,
      text: (node, parent, state, info) => {
        // First, call the safe function as normal
        const escaped = state.safe(node.value, { ...info, encode: [] });
        // Then unescape brackets
        return escaped
          .replace(/\\\[/g, '[')
          .replace(/\\\]/g, ']')
          .replace(/\\\(/g, '(')
          .replace(/\\\)/g, ')');
      },
    },
  }));
});
```

### Caveats

- May unescape intentionally escaped brackets (edge case)
- Does NOT parse wiki-links as a proper node type (if that's needed, Approach C is better)
- Works only for text nodes; if brackets appear in other contexts, additional handlers may be needed
