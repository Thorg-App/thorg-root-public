# Transclusion Table Cell Styling - Private Notes

## Research Notes

### DOM Structure Analysis

Examined `tableNavigationPlugin.ts` which documents:
```
GFM table structure: table > table_row > table_cell > paragraph > text
```

This means transclusions inside table cells will have DOM path:
```
td > p > .standardTransclusion
```

Important: The `<p>` wrapper exists because ProseMirror wraps inline content in paragraphs within block containers.

### Current Transclusion CSS

Key properties creating the "card" appearance:
```css
.standardTransclusion {
  border-radius: 8px;           /* Rounded corners */
  padding: 12px 14px;           /* Internal spacing */
  box-shadow: 0 0 0 1px ..., 0 4px 16px -4px ...;  /* Border + drop shadow */
  margin: var(--thorg-editor-spacing-md) 0;       /* External spacing */
  background: color-mix(...);   /* Subtle tint - KEEP THIS */
}
```

### Nesting Already Handled

Existing CSS handles nested transclusions:
```css
.standardTransclusionContent .standardTransclusion {
  margin: var(--thorg-editor-spacing-xs) 0;
  padding: 8px 10px;
}
```

This pattern can be extended for table context.

### Alternative Approaches Considered

1. **React Context to detect table ancestry**
   - Would require wrapping table cells in context provider
   - Adds complexity to GFM plugin
   - Overkill for visual-only change
   - REJECTED: Violates 80/20, adds runtime overhead

2. **DOM query in component (useEffect + closest('td'))**
   - Runs on every render
   - Requires state for conditional classes
   - More complex than CSS solution
   - REJECTED: Over-engineering

3. **CSS `@container` queries**
   - Could detect container size
   - But doesn't directly detect "is inside td"
   - Less semantic than descendant selectors
   - REJECTED: Doesn't fit use case well

4. **CSS descendant selectors**
   - Simple, declarative
   - Zero runtime cost
   - Widely supported
   - CHOSEN

## Edge Cases to Watch

### 1. Transclusion with multi-note tabs in table
The tab bar might look cramped. The current plan keeps it as-is. Monitor during testing.

### 2. Very long note titles
Source pill might overflow cell width. Consider `text-overflow: ellipsis` if this becomes an issue.

### 3. Transclusion loading state in table
Shows "Loading..." centered. Should be fine but verify visually.

### 4. Table with transclusion in header row (th)
Plan targets `td`. If we want header rows too, add `th` selector:
```css
.ProseMirror td .standardTransclusion,
.ProseMirror th .standardTransclusion { ... }
```

## Questions for Human (if needed)

None currently - proceeding with recommended approach.

## Follow-up Items

- After implementation, consider if this pattern should be documented in CLAUDE.md for future similar styling tasks
- Monitor for user feedback on header appearance in table context
