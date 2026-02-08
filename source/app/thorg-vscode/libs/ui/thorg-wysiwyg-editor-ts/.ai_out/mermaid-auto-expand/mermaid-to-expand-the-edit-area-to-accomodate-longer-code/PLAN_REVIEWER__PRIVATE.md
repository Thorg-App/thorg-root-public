# Plan Reviewer - Private Notes

## Review Session: 2026-01-28

### Files Examined

1. `PLANNER__PUBLIC.md` - The plan under review
2. `mermaidDiagram.css` - Current CSS (lines 137-167 relevant)
3. `MermaidDiagramView.tsx` - React component (no changes needed for CSS-only)
4. `editor-variables.css` - CSS variables (no mermaid-specific vars currently)
5. `editor-helpers.ts` - Existing E2E helpers (good patterns to follow)
6. `mermaid-interactions.spec.ts` - Existing mermaid E2E tests

### Key Technical Findings

1. **Current CSS state**:
   - `.mermaidDiagramTextarea` has `min-height: 180px` and `resize: vertical`
   - No `field-sizing` property currently
   - Container `.mermaidDiagramCodeEditor` has `min-height: 200px`

2. **Existing E2E patterns**:
   - Tests use `enterMermaidEditMode()` helper
   - Height/position checks use `evaluate()` for DOM access
   - No screenshot tests for mermaid currently (good - assertion-based)

3. **Browser support verification**:
   - VSCode webview = Chromium (Electron)
   - `field-sizing: content` - Chrome 123+ (March 2024)
   - VSCode 1.87+ uses Electron 28 (Chromium 120) - need to verify exact version
   - **Risk**: If VSCode uses Chromium < 123, CSS-only won't work
   - **Mitigation**: Easy to add JS fallback later if needed

### Decision Rationale

1. **Approved with minor revisions** because:
   - Core approach is correct (CSS-first, KISS)
   - No architectural concerns
   - Changes are isolated to CSS + tests
   - Minor improvements can be done during implementation

2. **Screenshot tests rejected** because:
   - Height is a single numeric property - easy to assert
   - Screenshots are maintenance burden
   - Existing mermaid tests use assertion-based approach
   - Visual regression for height changes is low value

3. **Phase 2 deferred** because:
   - VSCode is the primary target
   - Safari support not required for this library
   - JS fallback adds complexity
   - Can be added later if needed

### Open Questions for Implementer

1. What VSCode version / Electron version does the extension target?
   - If Chromium < 123, JS fallback becomes required

2. Should the container height also auto-size, or just the textarea?
   - Current plan: textarea only
   - Reasonable starting point

### Next Steps

1. Implementer should verify Chromium version in target VSCode
2. Implement CSS change (Phase 1)
3. Add assertion-based E2E tests
4. Skip Phase 2 unless browser support issue discovered
