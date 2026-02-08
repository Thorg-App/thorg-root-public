# Plan Reviewer: Private State

## Review Status: COMPLETE

## Key Files Analyzed

| File | Path | Purpose |
|------|------|---------|
| Plan | `.ai_out/mermaid-cursor-exit/mermaid-cursor-navigation/PLANNER__PUBLIC.md` | The plan under review |
| MermaidDiagramView.tsx | `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Main component to modify |
| mermaidNavigationPlugin.ts | `src/internal/plugins/mermaid/mermaidNavigationPlugin.ts` | Existing entry navigation plugin |
| mermaidDiagramView.ts | `src/internal/plugins/mermaid/mermaidDiagramView.ts` | $view registration with stopEvent |
| tableNavigationPlugin.ts | `src/internal/plugins/table-navigation/tableNavigationPlugin.ts` | Precedent for Selection.near() pattern |
| MermaidDiagramView.test.tsx | `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx` | Existing tests (node env, pure logic) |
| mermaidNavigationPlugin.test.ts | `src/internal/plugins/mermaid/mermaidNavigationPlugin.test.ts` | Existing nav plugin tests |
| mermaid/CLAUDE.md | `src/internal/plugins/mermaid/CLAUDE.md` | Plugin documentation |

## Key Technical Findings

1. **NodeViewContext interface** (from `@prosemirror-adapter/react`):
   - `view: EditorView` -- available
   - `getPos: () => number | undefined` -- returns undefined if node removed
   - `setAttrs: (attrs: Attrs) => void` -- already used
   - `node: Node` -- already used

2. **Selection.near() precedent** in `tableNavigationPlugin.ts` lines 123-131:
   ```typescript
   const targetPos = dir === 1
     ? table.pos + tableNode.nodeSize  // After table
     : table.pos;                       // Before table
   const $target = state.doc.resolve(targetPos);
   const sel = Selection.near($target, dir);
   const tr = state.tr.setSelection(sel);
   view.dispatch(tr.scrollIntoView());
   ```
   This is EXACTLY the pattern the plan proposes. Proven to work in this codebase.

3. **stopEvent configuration** in `mermaidDiagramView.ts` line 42-43:
   ```typescript
   stopEvent: (event: Event) =>
     event instanceof KeyboardEvent || event instanceof MouseEvent,
   ```
   Confirms ALL keyboard/mouse events inside the component are blocked from ProseMirror.

4. **handleBlur race condition**: Current `handleBlur` (line 274-282) calls `saveCode()`. When exit navigation calls `view.focus()`, the textarea blurs, triggering `handleBlur` and a second `saveCode()`. This is a real concern but won't cause data loss -- just an unnecessary extra render.

5. **Existing test pattern**: Tests use `@vitest-environment node` and test extracted pure logic. The plan follows this pattern correctly.

## Verdict Rationale

APPROVED WITH MINOR REVISIONS because:
- The overall approach is correct and follows existing patterns
- Two concrete issues (DRY with saveCode, blur race condition) are easily fixable during implementation
- No architectural problems
- Edge cases are well-considered
- The 80/20 principle is respected (trailing newline edge case is acceptable)
