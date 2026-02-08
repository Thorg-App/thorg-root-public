# Bug Reproduction Report: `<br/>` Causes Page to Disappear

## Summary

When markdown content consists solely of `<br/>` (or any variant like `<br>` or `<br />`), the entire page disappears, including the raw editor. This is caused by a crash in Milkdown's parser when a `hardbreak` node appears at the document root level without being wrapped in a paragraph.

## Bug Status: REPRODUCED

## Exact Steps to Reproduce

1. Navigate to `http://localhost:5173`
2. Click on the VSCode Emulator (left panel) to activate it
3. Clear all content and type only `<br/>`
4. Press Enter

**Result:** The entire page becomes blank/white. Both editors disappear.

## Root Cause

The error from the console:

```
MilkdownError: [Description]: "Cannot create node for doc".
[Attributes]: null.
[Content]: ["hardbreak"].
```

**Analysis:**
- When `<br/>` is parsed, it creates a `hardbreak` node
- In ProseMirror/Milkdown, `hardbreak` is an inline node that must be inside a block container (like a paragraph)
- When `<br/>` is the ONLY content, there's no wrapping paragraph
- The parser fails because `doc` cannot have `hardbreak` as a direct child
- React Error Boundary catches this and unmounts the entire component tree

This is the same class of bug that was fixed for `<img>` in commit `7af2387 Fix root-level <img> crash by wrapping in paragraph`.

## Evidence

### Screenshot Before (content: `<br/>`)
![Before Enter](../../.playwright-mcp/03-before-enter-main-page.png)

### Screenshot After (page disappeared)
![After Enter - Page Gone](../../.playwright-mcp/05-page-disappeared.png)

### Console Errors
- Multiple `flushSync was called from inside a lifecycle method` warnings
- **Critical:** `MilkdownError: Cannot create node for doc` with `[Content]: ["hardbreak"]`

## Additional Observations

1. When `<br/>` is part of other content (e.g., `Hello<br/>World`), it works fine - the text wraps to multiple lines as expected
2. The bug only occurs when `<br/>` is the ONLY content (creates a root-level hardbreak)
3. The HTML Test Page also triggers this bug when content is replaced with just `<br/>`

## Fix Recommendation

Apply the same fix pattern as the `<img>` fix:
- In the `hardBreak` node's `parseMarkdown` handler, check if the parent is `doc`
- If so, wrap the `hardbreak` in a paragraph before adding it

## Related Commits

- `7af2387 Fix root-level <img> crash by wrapping in paragraph` - Similar fix for images
- `da28657 Implement Phase 1 HTML inline element support: <img> dimensions + <br>` - Where `<br>` support was added
