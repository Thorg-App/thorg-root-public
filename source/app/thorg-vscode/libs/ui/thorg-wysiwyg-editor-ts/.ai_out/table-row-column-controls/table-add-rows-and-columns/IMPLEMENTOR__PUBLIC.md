# Table Row/Column Controls Implementation

## Status: COMPLETE

## Summary

Implemented hover-triggered visual controls for adding rows and columns to GFM tables in the Milkdown WYSIWYG editor.

## Features Implemented

- **Add Row Control**: Blue horizontal bar with "+" button at table bottom edge
- **Add Column Control**: Blue vertical bar with "+" button at table right edge
- **Hover Zone Detection**: Controls appear when hovering within 20px of table edges
- **Corner Detection**: Both controls visible simultaneously at bottom-right corner
- **Command Integration**: Uses Milkdown's `addRowAfterCommand` and `addColAfterCommand`

## Files Created

| File | Purpose |
|------|---------|
| `src/plugins/table-controls/index.ts` | Barrel export for plugin |
| `src/plugins/table-controls/hoverZoneDetection.ts` | Pure function for hover zone detection |
| `src/plugins/table-controls/hoverZoneDetection.test.ts` | 25 unit tests for hover zone detection |
| `src/plugins/table-controls/tableControlsPlugin.ts` | Main ProseMirror plugin |
| `src/plugins/table-controls/tableControls.css` | Styling for overlay controls |

## Files Modified

| File | Change |
|------|--------|
| `src/components/ThorgMarkdownEditor.tsx` | Added `.use(tableControlsPlugin)` |
| `src/styling/editor-variables.css` | Added CSS variables for table controls |

## Architecture

The plugin uses a ProseMirror plugin pattern with:

1. **Hover Zone Detection** (`hoverZoneDetection.ts`): Pure function that determines if mouse is near bottom edge, right edge, both, or neither based on configurable threshold (20px).

2. **DOM Overlay** (`tableControlsPlugin.ts`): Creates positioned overlay elements that follow table geometry. Uses `handleDOMEvents` for mouse tracking.

3. **Command Execution**: Sets cursor selection in appropriate table cell, then invokes Milkdown's built-in commands via `callCommand`.

## CSS Variables

```css
--thorg-table-control-color: #88c0d0;
--thorg-table-control-hover-color: #8fbcbb;
--thorg-table-control-size: 20px;
--thorg-table-control-btn-size: 24px;
```

## Testing

- 25 unit tests for hover zone detection (all passing)
- Visually verified with Playwright screenshots
- Build passes
- All 266 existing tests still pass

## Usage

The plugin is automatically included when using `ThorgMarkdownEditor`. No additional configuration required.

To add to a custom Milkdown editor:

```typescript
import { tableControlsPlugin } from '../plugins/table-controls';
import { gfm } from '@milkdown/preset-gfm';

Editor.make()
  .use(gfm)  // Required - provides table commands
  .use(tableControlsPlugin)
```
