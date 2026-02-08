# PLANNER Private State

## Status: PLAN COMPLETE

## Key Implementation Notes

### Critical: useNodeViewContext destructuring
Line 45 currently: `const { node, setAttrs } = useNodeViewContext();`
Must become: `const { node, setAttrs, view, getPos } = useNodeViewContext();`

### Critical: Import needed
Add `import { Selection } from '@milkdown/prose/state';` at top of MermaidDiagramView.tsx

### handleKeyDown rewrite order
The full handleKeyDown must handle in this order:
1. Escape -> saveCode() (unchanged)
2. Ctrl/Cmd + Enter -> insertNewlineAtCursor (unchanged)
3. Enter (no shift) -> saveAndExitToProseMirror('below') (CHANGED - was saveCode())
4. ArrowUp (no modifiers) on first line -> saveAndExitToProseMirror('above') (NEW)
5. ArrowDown (no modifiers) on last line -> saveAndExitToProseMirror('below') (NEW)
6. All other keys -> fall through to textarea default

### saveAndExitToProseMirror function signature
```
const saveAndExitToProseMirror = useCallback((direction: 'above' | 'below') => {
  setAttrs({ code: editableCode });
  setViewMode('diagram');
  void performRender(editableCode);

  const pos = getPos();
  if (pos === undefined) return;

  const resolvePos = direction === 'above' ? pos : pos + node.nodeSize;
  const bias = direction === 'above' ? -1 : 1;
  const $pos = view.state.doc.resolve(resolvePos);
  const selection = Selection.near($pos, bias);
  view.dispatch(view.state.tr.setSelection(selection));
  view.focus();
}, [editableCode, setAttrs, performRender, view, getPos, node]);
```

### Test file approach
The test file uses `@vitest-environment node` and tests logic functions extracted/simulated outside of React.
Follow the same pattern: define `isOnFirstLine` and `isOnLastLine` as pure functions, then test them with string+position inputs.

### Boundary detection detail
- `isOnFirstLine`: `value.lastIndexOf('\n', selectionStart - 1) === -1`
  - When selectionStart is 0: lastIndexOf('\n', -1) returns -1 -> true (correct)
  - When selectionStart is 5 on first line of "hello\nworld": lastIndexOf('\n', 4) returns -1 -> true (correct)
  - When selectionStart is 6 on second line: lastIndexOf('\n', 5) returns 5 -> false (correct)

- `isOnLastLine`: `value.indexOf('\n', selectionStart) === -1`
  - When selectionStart is 7 in "hello\nworld" (on 'o' of world): indexOf('\n', 7) returns -1 -> true (correct)
  - When selectionStart is 3 in "hello\nworld" (on 'l' of hello): indexOf('\n', 3) returns 5 -> false (correct)
  - When selectionStart is 5 in "hello\nworld" (on '\n'): indexOf('\n', 5) returns 5 -> false (correct, cursor is at end of first line, not on last line)
