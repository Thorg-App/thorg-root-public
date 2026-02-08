# Implementation Review - Internal Notes

## Review Session

- Reviewed files:
  - `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/br/remarkHtmlBr.ts`
  - `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/br/remarkHtmlBr.test.ts`
  - `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/img/remarkHtmlImg.ts` (reference)
  - `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/htmlElements.integration.test.tsx`

## Observations Not Included in Public Review

### Test Helper Duplication

The test file has a `transformHtmlBrNodes` helper that duplicates the transformation logic. This is a common pattern but could be improved by:
1. Extracting the core logic to a pure function that both the plugin and test use
2. Or testing the actual plugin integration (which the integration tests already do)

I did not flag this because:
- It's a pre-existing pattern (was there before this fix)
- The integration tests provide real plugin coverage
- Changing the test architecture is out of scope for this fix

### Type Casting

The `as unknown as Html` cast on line 78 is a necessary evil due to MDAST type constraints. The same pattern exists in `remarkHtmlImg.ts`. This is acceptable.

### Potential Future Improvement: Shared Helper

If more inline HTML elements need this root-level wrapping (e.g., `<span>`, `<a>`), consider extracting a shared helper:

```typescript
function wrapInlineNodeAtRoot(parent, index, inlineNode) {
  if (parent.type === 'root') {
    const paragraphNode = { type: 'paragraph', children: [inlineNode] };
    parent.children.splice(index, 1, paragraphNode);
  } else {
    parent.children.splice(index, 1, inlineNode);
  }
}
```

But for now, with only two cases (img and br), the duplication is acceptable (2 occurrences is not worth abstracting per 80/20).

## Decision

APPROVED - no blocking issues.
