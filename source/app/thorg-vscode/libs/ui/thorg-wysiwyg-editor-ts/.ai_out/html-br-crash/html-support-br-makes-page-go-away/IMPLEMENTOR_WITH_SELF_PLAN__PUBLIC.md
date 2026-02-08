# Implementation Summary: Fix Root-Level `<br/>` Crash

## What Was Done

Fixed the crash that occurred when `<br/>` was the only content in the markdown document. The issue was that `<br/>` (rendered as ProseMirror's `hardbreak` node) is an inline node, and the `doc` node schema only accepts block-level children.

## Solution

Applied the same fix pattern used for `<img>` in commit `7af2387`: when a `<br/>` tag is at the root level (parent is `root`), wrap it in a paragraph node.

## Files Modified

| File | Change |
|------|--------|
| `src/plugins/html-elements/br/remarkHtmlBr.ts` | Added conditional wrapping: root-level breaks are wrapped in paragraph |
| `src/plugins/html-elements/br/remarkHtmlBr.test.ts` | Updated test helper and tests to verify root-level wrapping |

## Code Change

**Before (lines 71-72):**
```typescript
// Replace html node with break node
parent.children.splice(index, 1, breakNode as unknown as Html);
```

**After:**
```typescript
// If the parent is root, wrap break in a paragraph (breaks are inline nodes)
// HTML blocks at root level need to become block-level content
if (parent.type === 'root') {
  const paragraphNode = {
    type: 'paragraph' as const,
    children: [breakNode],
  };
  parent.children.splice(index, 1, paragraphNode as unknown as Html);
} else {
  // Replace html node with break node (inline context)
  parent.children.splice(index, 1, breakNode as unknown as Html);
}
```

## Tests

- **Unit tests**: 574 tests pass (all existing + updated tests for root-level case)
- **Playwright verification**:
  - Single `<br/>` at root: No crash
  - Multiple `<br/><br/><br/>` at root: No crash
  - Inline `line1<br/>line2`: Works correctly (no change in behavior)

## Notes

- The fix follows the established pattern from the `<img>` fix (commit `7af2387`)
- No architectural changes were needed
- Serialization behavior: A root-level `<br/>` will serialize back with an implicit paragraph wrapper, which is semantically correct
