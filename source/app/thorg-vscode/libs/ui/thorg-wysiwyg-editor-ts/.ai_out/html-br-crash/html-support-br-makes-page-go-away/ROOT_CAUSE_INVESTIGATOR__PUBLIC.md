# Root Cause Analysis: `<br/>` Causes Page Crash

## Summary

The crash when markdown content is only `<br/>` is the **exact same class of bug** that was fixed for `<img>` in commit `7af2387`. The fix approach is identical: wrap root-level inline nodes in a paragraph during MDAST transformation.

## Root Cause Confirmed

### The Error

```
MilkdownError: [Description]: "Cannot create node for doc".
[Content]: ["hardbreak"].
```

### Why It Happens

1. When `<br/>` is the only content, the MDAST tree looks like:
   ```
   root
     └── html (value: "<br/>")
   ```

2. `remarkHtmlBr` transforms this to:
   ```
   root
     └── break (type: "break", data: { isHtmlBr: true })
   ```

3. ProseMirror's `doc` node schema (from commonmark) only allows **block nodes** as direct children. The `hardbreak` node is defined as `inline: true, group: 'inline'`.

4. When the parser tries to build the document, it cannot create a `doc` node with a `hardbreak` as its direct child, resulting in the crash.

## Previous Fix Pattern (commit 7af2387)

The `<img>` crash was fixed by checking if the parent is `root` and wrapping the inline node in a paragraph:

**File:** `src/plugins/html-elements/img/remarkHtmlImg.ts`

```typescript
// If the parent is root, wrap image in a paragraph (images are inline nodes)
// HTML blocks at root level need to become block-level content
if (parent.type === 'root') {
  const paragraphNode = {
    type: 'paragraph' as const,
    children: [imageNode],
  };
  parent.children.splice(index, 1, paragraphNode as unknown as Html);
} else {
  // Replace html node with image node (inline context)
  parent.children.splice(index, 1, imageNode as unknown as Html);
}
```

## Proposed Fix

Apply the **same pattern** to `src/plugins/html-elements/br/remarkHtmlBr.ts`:

```typescript
// Lines 71-72 currently:
// Replace html node with break node
parent.children.splice(index, 1, breakNode as unknown as Html);

// Should become:
// If the parent is root, wrap break in a paragraph (breaks are inline nodes)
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

## Files to Modify

| File | Change |
|------|--------|
| `src/plugins/html-elements/br/remarkHtmlBr.ts` | Wrap root-level `break` nodes in paragraph |

## Test Cases to Add

The fix should be verified with these test scenarios:

1. **Single `<br/>` at root** - should not crash, renders as paragraph with break
2. **Multiple `<br/><br/>` at root** - should not crash
3. **`<br/>` inside paragraph** - should continue working (no change)
4. **`line1<br/>line2`** - should continue working (no change)

## Complexity Assessment

**Complexity: LOW**

- Single file change
- Copy-paste pattern from existing fix
- Clear test cases
- No architectural impact

## Recommendation

Proceed with implementation. The fix is straightforward, follows an established pattern, and addresses a real user-facing crash.
