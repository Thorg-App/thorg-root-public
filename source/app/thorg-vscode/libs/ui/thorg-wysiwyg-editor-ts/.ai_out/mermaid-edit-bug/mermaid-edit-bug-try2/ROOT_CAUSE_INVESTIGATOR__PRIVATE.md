# ROOT_CAUSE_INVESTIGATOR Private State

## Investigation Session: 2026-01-24

### Files Examined
1. `src/plugins/mermaid/mermaidDiagramView.ts` - NodeView registration
2. `src/plugins/mermaid/MermaidDiagramView.tsx` - React component
3. `src/plugins/wiki-link/wikiLinkView.ts` - For comparison
4. `src/plugins/standard-transclusion/standardTransclusionView.ts` - For comparison
5. `node_modules/@prosemirror-adapter/core/dist/index.d.ts` - API types
6. `.ai_out/mermaid-edit-bug/bug-fix-attempts.md` - Previous attempts

### Key Findings

1. **`stopEvent` is a valid option** for `@prosemirror-adapter/react` nodeViewFactory
   - Defined in `CoreNodeViewUserOptions<Component>` interface at line 55:
   ```typescript
   stopEvent?: (event: Event) => boolean;
   ```

2. **Current implementation lacks `stopEvent`**
   - `mermaidDiagramView.ts` only passes `component` and `as` options:
   ```typescript
   nodeViewFactory({
     component: MermaidDiagramView,
     as: 'div',
   })
   ```

3. **React event handlers are too late**
   - The `handleKeyDown` in `MermaidDiagramView.tsx` only handles Escape and Enter
   - Other keys are not stopped
   - React synthetic events run during bubbling phase, but ProseMirror captures events earlier

4. **Bug reproduced with Playwright**
   - Used `slowly: true` to type with real keyboard events
   - Confirmed the mermaid node is replaced with typed character
   - VSCode emulator shows corrupted markdown

### Root Cause Confirmed
The `stopEvent` callback was documented as the fix in `bug-fix-attempts.md` but was NEVER actually applied to the codebase.

### Solution
Add `stopEvent` to the nodeViewFactory options:
```typescript
nodeViewFactory({
  component: MermaidDiagramView,
  as: 'div',
  stopEvent: (event: Event) => event instanceof KeyboardEvent,
})
```
