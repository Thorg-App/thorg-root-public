# Implementation Notes (Internal)

## Implementation State

- [x] CSS overrides added to standardTransclusion.css
- [x] Cell padding override added to editorContent.css
- [x] Unit tests pass (69/69)
- [x] IMPLEMENTOR__PUBLIC.md written

## Pre-existing Issues Encountered

1. **DevBootstrapApp.test.tsx failures**: React version conflict
   - Error: "A React Element from an older version of React was rendered"
   - Not related to CSS changes
   - All 6 failing tests are in the dev bootstrap test file

2. **Build TypeScript errors**: Test fixture issues
   - `renderEditorHelper.tsx` missing `expect` import
   - Pre-existing issue, not related to this task

3. **ESLint errors**: 7 pre-existing errors in other files
   - Unused variables in e2e tests
   - React refresh warnings in MermaidDiagramView

## DOM Structure Verified

- Transclusions are inline nodes (`group: 'inline', inline: true`)
- Rendered as `<span class="standardTransclusion">` with `display: block` via CSS
- Inside table cells, likely wrapped in `<p>` tag by ProseMirror
- Used descendant selector to handle both cases

## CSS Specificity Notes

The existing table cell padding uses `!important`:
```css
.ProseMirror td,
.milkdown-theme-nord.prose :where(td):nth-child(odd),
.milkdown-theme-nord.prose :where(td):nth-child(even) {
  padding: ... !important;
}
```

Therefore our override also needs `!important` to take effect.

## Files Modified

1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/standardTransclusion.css`
   - Lines 241-263: Added table cell context section

2. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`
   - Lines 110-122: Added transclusion cell padding override

## Future Considerations

- Visual testing recommended (Playwright screenshot comparison)
- May need adjustment if DOM structure changes
- Browser support: `:has()` requires modern browsers (2023+)
