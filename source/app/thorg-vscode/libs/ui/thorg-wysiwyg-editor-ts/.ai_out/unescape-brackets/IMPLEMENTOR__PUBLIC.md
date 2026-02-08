# Implementor Public: Bracket Unescaping

## Summary

Implemented bracket unescaping in ThorgMarkdownEditor to prevent remark-stringify from escaping `[`, `]`, `(`, `)` characters in text nodes.

## Changes Made

### 1. ThorgMarkdownEditor.tsx

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx`

Added import for `remarkStringifyOptionsCtx` and configured a custom text handler that:
1. Calls `state.safe()` to get the standard escaped output
2. Post-processes to unescape brackets: `\[` -> `[`, `\]` -> `]`, `\(` -> `(`, `\)` -> `)`

```typescript
// Added import
import { Editor, rootCtx, defaultValueCtx, remarkStringifyOptionsCtx } from '@milkdown/core';

// In .config() block, after listener setup:
ctx.update(remarkStringifyOptionsCtx, (prev) => ({
  ...prev,
  handlers: {
    ...prev.handlers,
    text: (node, _parent, state, info) => {
      const escaped = state.safe(node.value, { ...info, encode: [] });
      return escaped
        .replace(/\\\[/g, '[')
        .replace(/\\\]/g, ']')
        .replace(/\\\(/g, '(')
        .replace(/\\\)/g, ')');
    },
  },
}));
```

### 2. Integration Tests

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/test/usecase/bracket-escaping.test.tsx`

Created 3 BDD-style integration tests:
- Wiki-link syntax `[[...]]` preservation
- Empty link syntax `[]()` preservation
- Mixed bracket content handling

## Test Results

All 23 tests pass (including 3 new bracket-escaping tests).

## Visual Confirmation

Confirmed via Playwright that typing `[[wiki-link]]` in the WYSIWYG editor results in `[[wiki-link]]` in the markdown output (not `\[\[wiki-link\]\]`).

## Acceptance Criteria Status

| Criteria | Status |
|----------|--------|
| `[]()` typed in editor -> `[]()` in output | PASS |
| `[[]]` typed in editor -> `[[]]` in output | PASS |
| Existing tests still pass | PASS |
| New focused tests validate behavior | PASS |

## Caveats (from Research)

- May unescape intentionally escaped brackets (edge case, acceptable per PARETO)
- Does NOT parse wiki-links as a proper node type (if needed, a remark plugin approach would be better)
- Works only for text nodes
