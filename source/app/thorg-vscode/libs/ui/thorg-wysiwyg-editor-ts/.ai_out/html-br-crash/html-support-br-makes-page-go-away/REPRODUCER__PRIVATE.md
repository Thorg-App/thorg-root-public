# REPRODUCER Internal Notes

## Reproduction Session Summary

- **Date:** 2026-01-24
- **Bug Status:** SUCCESSFULLY REPRODUCED

## Key Findings

1. **Bug trigger condition:** Content = `<br/>` ONLY (no other text/elements)
2. **Root cause:** `hardbreak` node cannot be direct child of `doc` node in ProseMirror schema
3. **Error:** `MilkdownError: Cannot create node for doc` with `[Content]: ["hardbreak"]`

## Playwright Session Details

### Steps Executed:
1. Started with dev server already running at `http://localhost:5173`
2. Navigated to main page
3. Clicked VSCode emulator to activate it
4. Set textarea value to `<br/>` via JavaScript evaluate
5. Pressed Enter key
6. Observed page disappear completely

### Screenshots Taken:
- `01-initial-html-test-page.png` - HTML test page initial state
- `02-after-enter-with-br-tag.png` - After entering `Test<br/>` (worked)
- `03-before-enter-main-page.png` - Before enter with `Hello<br/>World`
- `04-after-enter-main-page.png` - After enter (worked fine)
- `05-page-disappeared.png` - **BUG REPRODUCED** - blank page

## Similar Bug Pattern

This is IDENTICAL to the `<img>` root-level crash that was already fixed in commit `7af2387`.

The fix pattern should be:
1. Locate the `hardBreak` node definition
2. In `parseMarkdown.runner`, check if we're at doc root
3. If at root, wrap in paragraph first

## Files to Investigate for Fix

Based on project structure, likely locations:
- `src/components/` - editor component
- Look for `hardBreak` or `hardbreak` node definition
- Check how `<br>` HTML tag is parsed (rehype-remark or custom parser)

## Test Cases to Add After Fix

```typescript
describe('GIVEN <br/> at root level', () => {
  it('WHEN parsed THEN should be wrapped in paragraph', () => {
    // Content: <br/>
    // Expected: paragraph containing hardbreak
  });

  it('WHEN multiple <br/> at root THEN all wrapped in paragraph', () => {
    // Content: <br/><br/><br/>
    // Expected: paragraph containing multiple hardbreaks
  });
});
```
