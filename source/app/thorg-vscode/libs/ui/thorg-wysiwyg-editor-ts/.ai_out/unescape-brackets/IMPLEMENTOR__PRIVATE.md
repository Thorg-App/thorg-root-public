# Implementor Private: Bracket Unescaping

## Implementation State

**Status**: COMPLETE

## Files Modified

1. `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx`
   - Added `remarkStringifyOptionsCtx` import
   - Added custom text handler in `.config()` block

2. `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/test/usecase/bracket-escaping.test.tsx`
   - Created new test file with 3 BDD tests

## Technical Notes

- The custom text handler follows the same pattern Milkdown uses internally in `@milkdown/core/src/__internal__/remark-handlers.ts`
- The handler calls `state.safe()` first, then applies string replacements
- Order of replacements doesn't matter since they're independent patterns

## Testing Notes

- Tests use `fireEvent.input` to trigger markdown serialization
- ProseMirror/Milkdown requires some time to process, hence `waitFor` with timeout
- The tests verify the markdown output does NOT contain escaped brackets (`\[`, `\]`, `\(`, `\)`)

## Potential Future Work

- If wiki-links need proper parsing (e.g., for link resolution), a remark plugin approach would be needed
- The current solution is intentionally simple per PARETO principle
