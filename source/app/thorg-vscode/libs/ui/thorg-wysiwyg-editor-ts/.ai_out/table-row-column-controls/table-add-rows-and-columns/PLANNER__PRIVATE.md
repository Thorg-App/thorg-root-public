# PLANNER Private State

## Research Completed

### Codebase Analysis
- Reviewed existing plugin patterns in `src/plugins/wiki-link/` and `src/plugins/standard-transclusion/`
- Examined `wikiFeaturePlugins.ts` for plugin factory pattern
- Checked `ThorgMarkdownEditor.tsx` for editor integration
- Reviewed CSS variable system in `src/styling/editor-variables.css`

### Milkdown/GFM Table Analysis
- Tables are provided by `@milkdown/preset-gfm` (v7.18.0)
- Table commands available: `addRowAfterCommand`, `addColAfterCommand`, `addRowBeforeCommand`, `addColBeforeCommand`
- Schema: `tableSchema`, `tableRowSchema`, `tableCellSchema`, `tableHeaderSchema`

### Milkdown Components Analysis
- `@milkdown/components/table-block` exists but uses Vue internally
- Provides `tableBlock` plugin with full table controls
- NOT recommended due to Vue dependency and behavioral mismatch

### Current Table State
- Tables render correctly with GFM preset
- No existing controls for add/delete row/column
- Table cells are editable

## Approach Decision

**Chosen**: ProseMirror Plugin (Option D)

**Rationale**:
1. Doesn't interfere with table NodeView (avoids complexity)
2. Uses existing Milkdown commands
3. Vanilla DOM for simple "+" buttons (React overkill)
4. Clean separation of concerns

**Rejected**:
- Milkdown tableBlock - Vue dependency, wrong UX pattern
- Pure CSS - Cannot execute commands
- React NodeView wrapper - Table NodeView complexity
- Hybrid - Over-engineering

## Key Implementation Insights

### ProseMirror Plugin Structure
```typescript
import { $prose } from '@milkdown/utils';
import { Plugin, PluginKey } from '@milkdown/prose/state';

export const tableControlsPluginKey = new PluginKey('tableControls');

export const tableControlsPlugin = $prose((ctx) => {
  return new Plugin({
    key: tableControlsPluginKey,
    props: {
      handleDOMEvents: {
        mousemove: (view, event) => { /* ... */ },
        mouseleave: (view, event) => { /* ... */ },
      }
    },
    view: (editorView) => ({
      update: (view, prevState) => { /* ... */ },
      destroy: () => { /* cleanup */ },
    }),
  });
});
```

### Selection Manipulation Strategy (CRITICAL)

Commands like `addRowAfterCommand` work on current selection. The key insight from review feedback:

1. **Prevent focus loss**: Use `event.preventDefault()` on button click
2. **Set selection programmatically**: Create TextSelection inside the table
3. **Execute command**: Use Milkdown's `callCommand`
4. **No restoration needed**: Cursor staying in new cell is good UX

```typescript
function handleAddRowClick(view: EditorView, tablePos: number) {
  event.preventDefault();
  event.stopPropagation();

  // Find table and navigate to last row's first cell
  const $pos = view.state.doc.resolve(tablePos);
  const table = $pos.nodeAfter;
  if (!table || table.type.name !== 'table') return;

  // Find position in last row
  let lastRowStart = tablePos + 1;
  table.forEach((row, offset) => {
    lastRowStart = tablePos + 1 + offset;
  });

  const cellPos = lastRowStart + 1;

  // Set selection and execute command
  const tr = view.state.tr.setSelection(
    TextSelection.create(view.state.doc, cellPos + 1)
  );
  view.dispatch(tr);
  editor.action(callCommand(addRowAfterCommand.key));
}
```

### Overlay Positioning (Updated)
- Use `position: absolute` within `.milkdown` container (NOT `position: fixed`)
- Calculate offset from table's bounding rect relative to editor container
- Keeps positioning local and scroll-agnostic
- Avoids brittleness with scrollable containers/iframes

## Files to Create

1. `src/plugins/table-controls/index.ts`
2. `src/plugins/table-controls/tableControlsPlugin.ts`
3. `src/plugins/table-controls/tableControlsPlugin.test.ts`
4. `src/plugins/table-controls/hoverZoneDetection.ts`
5. `src/plugins/table-controls/hoverZoneDetection.test.ts`
6. `src/plugins/table-controls/tableControls.css`

## Files to Modify

1. `src/styling/editor-variables.css` - Add table control variables
2. `src/components/ThorgMarkdownEditor.tsx` - Import and use plugin
3. `src/styling/index.css` - Import table controls CSS (if not using CSS modules)

## Testing Approach

### Unit Tests
- `hoverZoneDetection.test.ts` - Pure function tests for zone detection (TDD approach)
- Mock DOMRect and mouse coordinates

### Integration Tests
- `tableControlsPlugin.test.ts` - Test plugin behavior with mocked editor
- May be challenging due to ProseMirror complexity

### Visual/E2E (Playwright)
- Best approach for verifying actual behavior
- Screenshots for visual appearance
- Click tests for command execution

## Resolved Questions

1. **Selection after add**: Cursor stays in new cell (natural UX)
2. **Threshold**: Fixed at 20px as JS constant
3. **Header row**: Control appears on any row hover
4. **Corner click**: Both controls visible, user clicks whichever they want
5. **Keyboard a11y**: Out of scope for v1

## Risk Assessment

| Risk | Status | Notes |
|------|--------|-------|
| Command requires selection | MITIGATED | Explicit selection manipulation in Phase 4 |
| Overlay positioning | MITIGATED | Changed to absolute positioning |
| Cell editing interference | LOW | Controls hidden when not near edge |
| Multiple tables | LOW | Single event handler, track current table |
| Memory leaks | MITIGATED | Explicit cleanup in destroy() |

## Feedback Response Summary

### Accepted
1. Selection manipulation strategy (CRITICAL - was blocker)
2. Added $prose plugin code sketch
3. Changed to absolute positioning
4. Explicit cleanup in destroy()
5. Skip transitions initially
6. TDD for hoverZoneDetection
7. Threshold as JS constant
8. Separate edge cases from polish

### Rejected
1. CSS-based hover zones - Introduces different complexity (Decorations), mousemove is more direct
2. Single button per edge - Doesn't match spec (bars required)

## Plan Status

**READY FOR IMPLEMENTATION**

The plan has been updated to address all critical feedback. Key improvements:
- Phase 4 now has concrete selection manipulation code
- Phase 1 has plugin structure sketch
- Phase 3 uses absolute positioning
- Cleanup is explicit throughout
- Phase 7 (edge cases) and Phase 8 (polish) are separated

## Next Steps for Implementer

1. Start with Phase 2: TDD the `hoverZoneDetection` pure function
2. Phase 1: Plugin foundation with mouse event logging
3. Phase 3: Overlay rendering (visual, easy to verify)
4. Phase 4: Command execution with selection handling
5. Phase 5-6: Styling and Integration
6. Phase 7: Edge cases
7. Phase 8: Polish (optional, post-MVP)

## References

- [Milkdown Table Block Docs](https://milkdown.dev/docs/api/component-table-block)
- [ProseMirror Plugin Guide](https://prosemirror.net/docs/guide/#state.plugins)
- [Milkdown $prose utility](https://milkdown.dev/docs/api/utils#prose)
