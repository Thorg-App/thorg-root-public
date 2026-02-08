# Research Review: Preventing Bracket Escaping in Milkdown

## Overall Assessment: **APPROVE**

The research is thorough, accurate, and actionable. The recommended approach aligns with PARETO/KISS principles.

---

## Strengths

1. **Accurate technical analysis**: The serialization pipeline is correctly identified. Verified that `remarkStringifyOptionsCtx` exists in `@milkdown/core` and works as described.

2. **Source code verification**: The researcher correctly identified the escape patterns in `mdast-util-to-markdown/lib/unsafe.js` (lines 77-88 for parens, 121-129 for brackets).

3. **Practical recommendation**: Approach A (custom text handler) follows the exact pattern Milkdown already uses in `remark-handlers.ts`, making it idiomatic and low-risk.

4. **Good comparison table**: All four approaches are clearly articulated with honest trade-offs.

---

## Critical Issues

None. The research is sufficient to proceed.

---

## Suggestions (Non-blocking)

**[SUGGESTION]** Minor code sketch refinement
- Issue: The implementation sketch shows `editor.config(...)` pattern, but the existing codebase uses `Editor.make().config((ctx) => {...})` inside `useEditor()` hook.
- Impact: Minor - the pattern is correct, just different invocation style.
- Recommendation: Update sketch to show integration with existing `ThorgMarkdownEditor.tsx` pattern for clarity:

```typescript
// In ThorgMarkdownEditor.tsx, within the existing .config() block:
.config((ctx) => {
  // ... existing config ...
  ctx.update(remarkStringifyOptionsCtx, (prev) => ({
    ...prev,
    handlers: {
      ...prev.handlers,
      text: (node, parent, state, info) => {
        const escaped = state.safe(node.value, { ...info, encode: [] });
        return escaped
          .replace(/\\\[/g, '[')
          .replace(/\\\]/g, ']')
          .replace(/\\\(/g, '(')
          .replace(/\\\)/g, ')');
      },
    },
  }));
})
```

---

## Questions / Clarifications

1. **"Intentional escapes" caveat**: The research correctly flags this as an edge case. In practice, for a WYSIWYG editor where users type in rendered view (not raw markdown), intentionally typing `\[` is extremely rare. This caveat is documented but should not block implementation.

2. **Other node contexts**: The caveat mentions "if brackets appear in other contexts, additional handlers may be needed." This is accurate but not a concern for the immediate use case (wiki-links `[[]]` and empty links `[]()`), which are text nodes.

---

## Missing Perspectives

None significant. The research explored:
- The root cause (remark-stringify unsafe patterns)
- The customization API (remarkStringifyOptionsCtx)
- Four reasonable approaches with trade-offs
- Verified against source code

The only alternative not deeply explored is using the `encode` option to convert brackets to HTML entities instead of escaping, but this would create `&#91;` which is arguably worse than `\[`.

---

## Verdict: **APPROVE**

The research correctly identifies `remarkStringifyOptionsCtx` with a custom `text` handler as the simplest, most idiomatic solution. This approach:

- Follows existing Milkdown patterns (they already customize the `text` handler)
- Requires minimal code changes (~10 lines)
- Is easily reversible
- Solves the immediate problem (80/20 principle)

Proceed to implementation.
