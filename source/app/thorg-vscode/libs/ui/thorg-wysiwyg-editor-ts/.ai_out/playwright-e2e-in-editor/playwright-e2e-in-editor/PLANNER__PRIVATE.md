# PLANNER Private State

## Session Context

### Files Analyzed
- `e2e/mermaid-paste.spec.ts` - Existing paste test (reference for patterns)
- `playwright.config.ts` - Config details (port 5174, chromium, clipboard permissions)
- `src/internal/plugins/mermaid/MermaidDiagramView.tsx` - Keyboard handling implementation
- `src/internal/plugins/mermaid/mermaidNavigationPlugin.ts` - ProseMirror plugin for arrow key navigation
- `src/internal/plugins/mermaid/mermaidDiagramView.ts` - View registration, `shouldStopEvent`
- `src/internal/plugins/wiki-link/WikiLinkView.tsx` - Wiki-link component
- `src/external/wiki-link-types.ts` - Type definitions
- `src/internal/dev/DevBootstrapApp.tsx` - Dev server content
- `src/test/usecase/mermaid-navigation.test.tsx` - Existing unit tests (shows DOM event pattern)

### Key Implementation Details Discovered

1. **Mermaid Entry via Navigation**:
   - `mermaidNavigationPlugin.ts` dispatches custom DOM event `MERMAID_ENTER_EDIT_EVENT`
   - Event detail contains `cursorPlacement: 'start' | 'end'`
   - Only triggers when cursor at visual boundary (`view.endOfTextblock('down'/'up')`)

2. **Mermaid Exit Handling**:
   - `MermaidDiagramView.tsx` handles `handleKeyDown`:
     - `Escape` -> saves and exits (no cursor repositioning)
     - `Enter` (no modifiers) -> saves, exits below
     - `Ctrl/Cmd+Enter` -> inserts newline
     - `Shift+Enter` -> browser default (newline)
     - `ArrowUp` on first line -> exits above
     - `ArrowDown` on last line -> exits below
   - `isExitingRef` prevents double-save on blur

3. **Wiki-Link States**:
   - CSS classes: `.wikiLink.loading`, `.wikiLink.resolved`, `.wikiLink.broken`, `.wikiLink.error`
   - Multi-vault shows `.wikiLinkMultiCount` superscript

4. **DevBootstrapApp Content**:
   - Has mermaid diagrams (flowchart, sequence, class, state, gantt, pie)
   - Has wiki-links: `[[welcome]]`, `[[getting-started]]`, `[[does-not-exist]]`, `[[features|the features page]]`
   - Has multi-vault: `[[shared-concept]]`
   - Has table with wiki-links inside

### Decisions Made During Planning

1. **No transclusion tests in this phase**: Complex rendering, less interaction-dependent. Unit tests exist.

2. **Helper extraction first**: DRY foundation reduces duplication and makes tests more readable.

3. **Keyboard navigation is highest priority**: This is the primary reason E2E tests are needed - jsdom cannot simulate ProseMirror keyboard handling correctly.

4. **Cross-platform keyboard modifiers**: Use Playwright's `Meta` which maps correctly regardless of OS.

### Potential Risks Identified

1. **Timing sensitivity**: Mermaid rendering is async (300ms debounce). Need proper waits.

2. **Focus management**: Tests must ensure correct element is focused before keyboard interactions.

3. **Cursor position verification**: Need to use `evaluate()` to read `selectionStart` from textarea.

### What I Would Do Differently

If I had more time, I would:
1. Add visual regression tests for mermaid diagram rendering (SVG output)
2. Add performance benchmarks for large documents
3. Add accessibility tests (keyboard-only navigation through entire document)

## Next Agent Handoff Notes

- Plan is comprehensive and follows Pareto - implementer can start with Phase 1-3 for 80% value
- All CSS selectors and event names documented from source code analysis
- DevBootstrapApp has all necessary test content - no setup changes needed
- Existing `mermaid-paste.spec.ts` provides pattern reference
