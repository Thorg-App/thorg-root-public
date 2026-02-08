# Research Review Private State

## Review Completed: 2026-01-17

## Verification Steps Performed

1. **Verified `remarkStringifyOptionsCtx` exists**:
   - Found in `@milkdown/core/src/internal-plugin/atoms.ts` (line 63)
   - Exported and accessible
   - Type is `SliceType<Options, "remarkStringifyOptions">`

2. **Verified escape patterns in unsafe.js**:
   - Lines 77-88: Parentheses escaping rules
   - Lines 121-123: Bracket escaping rules
   - Pattern matches research description

3. **Verified Milkdown's existing text handler**:
   - Found in `@milkdown/core/src/__internal__/remark-handlers.ts`
   - Uses `state.safe(value, { ...info, encode: [] })` pattern
   - Confirms the approach is idiomatic

4. **Verified existing codebase pattern**:
   - `ThorgMarkdownEditor.tsx` uses `Editor.make().config((ctx) => {...})`
   - Integration point is clear

## Decision Rationale

APPROVED because:
1. Technical claims verified against source code
2. Approach A is the simplest and follows existing patterns
3. No critical gaps or inaccuracies found
4. Edge case (intentional escapes) is documented but not blocking for WYSIWYG context

## Notes for Implementation

- Integration point: `ThorgMarkdownEditor.tsx` line 44 (`.config((ctx) => {...})`)
- Need to import `remarkStringifyOptionsCtx` from `@milkdown/core`
- Use `ctx.update()` not `ctx.set()` to merge with existing handlers
