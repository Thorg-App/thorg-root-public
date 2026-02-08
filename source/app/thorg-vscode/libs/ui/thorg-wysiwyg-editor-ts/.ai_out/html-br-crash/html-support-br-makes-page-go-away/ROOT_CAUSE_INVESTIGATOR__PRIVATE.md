# ROOT_CAUSE_INVESTIGATOR - Private Notes

## Investigation Summary

- Read reproduction report from REPRODUCER
- Found commit `7af2387` with the fix pattern for `<img>`
- Confirmed `remarkHtmlBr.ts` has the same vulnerability
- The fix is a near-copy-paste from the `<img>` fix

## Key Files Examined

1. `.ai_out/html-br-crash/html-support-br-makes-page-go-away/REPRODUCER__PUBLIC.md` - Reproduction report
2. `src/plugins/html-elements/img/remarkHtmlImg.ts` - Contains the fix pattern (lines 61-72)
3. `src/plugins/html-elements/br/remarkHtmlBr.ts` - The file that needs the fix (lines 71-72)
4. `src/plugins/html-elements/br/extendedHardbreakSchema.ts` - Confirms `inline: true` for hardbreak

## Technical Details

The `break` MDAST node type maps to ProseMirror's `hardbreak` node, which has:
- `inline: true`
- `group: 'inline'`

This means it cannot be a direct child of `doc`, which only accepts block-level content.

## Confidence Level

**HIGH** - This is the exact same bug class that was fixed before. The fix pattern is proven.
