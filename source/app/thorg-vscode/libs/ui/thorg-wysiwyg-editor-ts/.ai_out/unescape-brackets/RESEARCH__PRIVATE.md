# RESEARCH Private State: unescape-brackets

## Research Completed: 2026-01-17

## Key Files Examined

### Milkdown Core
- `/node_modules/@milkdown/core/src/internal-plugin/serializer.ts` - SerializerReady, serializerCtx
- `/node_modules/@milkdown/core/src/internal-plugin/init.ts` - Injects remarkStringifyOptionsCtx, configures remark
- `/node_modules/@milkdown/core/src/internal-plugin/atoms.ts` - remarkStringifyOptionsCtx definition
- `/node_modules/@milkdown/core/src/__internal__/remark-handlers.ts` - Custom handlers for text, strong, emphasis

### mdast-util-to-markdown
- `/node_modules/mdast-util-to-markdown/lib/unsafe.js` - Escape patterns (lines 121-129 for brackets)
- `/node_modules/mdast-util-to-markdown/lib/util/safe.js` - Actual escaping logic
- `/node_modules/mdast-util-to-markdown/lib/handle/text.js` - Default text handler

### remark-stringify
- `/node_modules/remark-stringify/lib/index.d.ts` - Options type definition

### Project Files
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx` - Current editor implementation
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/package.json` - Dependencies: @milkdown/core ^7.18.0

## API Pattern for Implementation

```typescript
// The ctx.update pattern from @milkdown/ctx/src/plugin/ctx.spec.ts
ctx.update(sliceType, (x) => x + 1)

// Applied to remarkStringifyOptionsCtx:
ctx.update(remarkStringifyOptionsCtx, (prev) => ({
  ...prev,
  handlers: {
    ...prev.handlers,
    text: customTextHandler,
  },
}));
```

## Escaping Logic Location

In `safe.js` line 115-124:
```javascript
if (
  /[!-/:-@[-`{-~]/.test(value.charAt(position)) &&
  (!config.encode || !config.encode.includes(value.charAt(position)))
) {
  // Character escape.
  result.push('\\')
}
```

This regex `[!-/:-@[-`{-~]` covers ASCII punctuation including `[`, `]`, `(`, `)`.

## Unsafe Patterns for Brackets

From `unsafe.js`:
```javascript
{atBreak: true, character: '['},  // Line 121 - [ at start of line
{character: '[', inConstruct: 'phrasing', notInConstruct: fullPhrasingSpans},  // Line 122
{character: '[', inConstruct: ['label', 'reference']},  // Line 123
{character: ']', inConstruct: ['label', 'reference']},  // Line 129

// Parens:
{character: '(', inConstruct: 'destinationRaw'},  // Line 77
{before: '\\]', character: '(', inConstruct: 'phrasing', notInConstruct: fullPhrasingSpans},  // Line 78-83
{character: ')', inConstruct: 'destinationRaw'},  // Line 88
```

## Implementation Notes

1. The `text` handler in Milkdown already overrides default behavior
2. Can merge custom handler with existing by spreading `prev.handlers`
3. Need to import `remarkStringifyOptionsCtx` from `@milkdown/core`
4. The handler receives `(node, parent, state, info)` - must call `state.safe()`

## Alternative Considered but Not Recommended

**Modifying unsafe array**: The `Options.unsafe` is additive, so you can't easily remove patterns. Would need to recreate entire unsafe array without bracket patterns - more complex and fragile.

## Testing Strategy

1. Create test case with `[[wiki-link]]` and `[]()`
2. Verify markdown output does NOT contain `\[`, `\]`, `\(`, `\)`
3. Verify roundtrip: parse escaped markdown back to editor, should display unescaped
