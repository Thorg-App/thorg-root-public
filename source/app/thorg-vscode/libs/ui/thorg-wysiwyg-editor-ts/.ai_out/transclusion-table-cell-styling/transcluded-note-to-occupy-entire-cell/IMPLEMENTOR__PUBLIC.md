# Implementation Summary: Transclusion Table Cell Styling

## Changes Made

### 1. `src/internal/plugins/standard-transclusion/standardTransclusion.css`

Added table cell context overrides:

```css
/* When transclusion is inside a table cell, remove card styling */
.ProseMirror td .standardTransclusion,
.milkdown-theme-nord td .standardTransclusion {
  border-radius: 0;
  box-shadow: none;
  margin: 0;
  padding: 8px 10px;
}

/* Nested transclusions within table cells - tighter spacing */
.ProseMirror td .standardTransclusionContent .standardTransclusion,
.milkdown-theme-nord td .standardTransclusionContent .standardTransclusion {
  margin: 4px 0;
  padding: 6px 8px;
}
```

### 2. `src/internal/styling/editorContent.css`

Added cell styling when containing transclusion:

```css
/* Remove default cell padding so transclusion fills cell */
.ProseMirror td:has(.standardTransclusion),
.milkdown-theme-nord td:has(.standardTransclusion),
.milkdown-theme-nord.prose td:has(.standardTransclusion),
.milkdown-theme-nord.prose :where(td):nth-child(odd):has(.standardTransclusion),
.milkdown-theme-nord.prose :where(td):nth-child(even):has(.standardTransclusion) {
  padding: 0 !important;
}
```

## Design Decisions

1. **Used descendant selector `td .standardTransclusion`** instead of `td > p > .standardTransclusion`:
   - More robust against DOM structure changes
   - Works whether transclusion is direct child or wrapped in `<p>` tag
   - Transclusions are inline nodes rendered as block via CSS, so ProseMirror may wrap them in paragraph tags

2. **Preserved `!important` on cell padding override**:
   - Required to override existing `td` padding rules that use `!important`
   - Higher specificity alone was insufficient due to existing rules
   - Matching the existing pattern in editorContent.css for table cell overrides

3. **Included multiple selectors for Nord theme compatibility**:
   - `.ProseMirror td` for base ProseMirror
   - `.milkdown-theme-nord td` for theme-specific styles
   - `.milkdown-theme-nord.prose :where(td):nth-child(*)` for nth-child overrides in the theme

4. **Kept transclusion padding at 8px/10px**:
   - Provides breathing room for content
   - Not zero to avoid content touching cell border
   - Matches the reduced padding used for nested transclusions

## Testing

- All 69 transclusion unit tests pass
- Pre-existing test failures in DevBootstrapApp.test.tsx (React version conflict, unrelated to CSS changes)

## Visual Behavior

When a transclusion is placed inside a table cell:
- Card border-radius removed (0)
- Box-shadow removed (none)
- Margin removed (0)
- Cell padding removed (transclusion fills cell)
- Background tint preserved
- Header with source pill preserved
- Transclusion's internal padding provides spacing

When transclusion is outside a table:
- Original card styling unchanged (no regression)
