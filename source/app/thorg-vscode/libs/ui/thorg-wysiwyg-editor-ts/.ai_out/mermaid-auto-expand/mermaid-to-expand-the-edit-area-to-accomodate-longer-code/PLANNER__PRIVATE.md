# PLANNER Private Notes: Mermaid Auto-Expand

## Revision History

### Revision 2 (Current) - Post Review

**Reviewer Feedback Summary:**
- APPROVED WITH MINOR REVISIONS
- Required: Replace screenshot tests with assertion-based tests
- Required: Mark Phase 2 as DEFERRED explicitly
- Optional: Remove `resize: vertical`, consolidate test file, skip CSS variable

**Changes Made:**

| Feedback Item | Decision | Rationale |
|---------------|----------|-----------|
| Replace screenshot tests (M-AE4/M-AE5) | **ACCEPTED** | User intent was "long-term testing" - assertion-based tests are more robust. Height is numerically measurable. Screenshots are brittle (font rendering, browser versions). |
| Mark Phase 2 as DEFERRED | **ACCEPTED** | VSCode uses Chromium - CSS-only is sufficient. Removed detailed JS implementation code to reduce cognitive load. |
| Remove `resize: vertical` | **ACCEPTED** | Redundant with `field-sizing: content`. Cleaner CSS. |
| Add tests to existing file | **ACCEPTED** | Reviewer suggested adding to `mermaid-interactions.spec.ts` under new describe block. Better discoverability. |
| Skip CSS variable | **ACCEPTED** | KISS principle. `min-height: 180px` is sufficient. Add variable later if theming need arises. |

**Note on User's Screenshot Request:**
User mentioned "Validate this with playwright screenshots" but the INTENT was "long term testing". Assertion-based tests better serve this intent:
- Deterministic (no flakiness from rendering differences)
- Faster (no image comparison)
- More maintainable (clear failure messages)
- Height behavior is perfectly measurable numerically

---

## Analysis Summary (from Revision 1)

### Files Read
1. `MermaidDiagramView.tsx` - React component with diagram/code toggle, state management
2. `mermaidDiagram.css` - Current CSS with fixed min-heights (200px container, 180px textarea)
3. `mermaid-interactions.spec.ts` - Existing E2E tests for entry/exit/newline behaviors
4. `editor-helpers.ts` - Playwright test helpers
5. `DevBootstrapApp.tsx` - Dev harness with sample markdown including various mermaid diagrams
6. `playwright.config.ts` - Chromium-only, port 5174
7. `editor-variables.css` - CSS variables for theming

### Key Observations

1. **Current Height Mechanism**:
   - Container: `min-height: 200px`
   - Textarea: `min-height: 180px` + `resize: vertical`
   - No auto-sizing - user must scroll or manually resize

2. **State Flow**:
   - `viewMode`: 'diagram' | 'code'
   - `editableCode`: string (local state in code mode)
   - `code` prop: comes from ProseMirror node attrs
   - Height is purely CSS-driven currently

3. **Existing Test Infrastructure**:
   - Robust helpers in `editor-helpers.ts`
   - Tests cover entry methods (toggle, double-click, arrow navigation)
   - Tests cover exit methods (toggle, Escape, Enter, blur, arrows)
   - No height-related tests yet

4. **Browser Context**:
   - Playwright config uses Chromium only
   - VSCode webview uses Chromium
   - `field-sizing: content` is supported in Chrome 123+
   - This means CSS-only solution is sufficient for primary use case

### Decision Rationale

**Why CSS `field-sizing: content` over JS?**
- KISS principle: Native CSS is simpler than JS height calculation
- Performance: No reflow from measuring scrollHeight
- Maintenance: No effect cleanup or dependency arrays
- Coverage: Chromium (VSCode target) supports it

**Why remove `resize: vertical`?** (Updated in Rev 2)
- Redundant with `field-sizing: content`
- Creates ambiguity about which mechanism controls height
- `field-sizing: content` is strictly better UX (auto-sizes)

**Why add tests to existing file?** (Updated in Rev 2)
- Follows reviewer suggestion
- Better discoverability (all mermaid tests in one file)
- Shared setup with existing tests

### Implementation Confidence

- **Phase 1 (CSS)**: High confidence - straightforward CSS change
- **Phase 2 (JS fallback)**: DEFERRED - not needed for VSCode
- **Phase 3 (Tests)**: High confidence - follows existing patterns

### Potential Complications

1. **Preview Pane Height**: In code mode, there's a preview pane (`.mermaidDiagramCodePreview`). Its height is currently unconstrained (`flex: 1`). May need adjustment if textarea expands very tall.
   - Mitigation: Monitor during implementation; likely fine as-is

2. **Container Min-Height Conflict**: `.mermaidDiagramCodeEditor` has `min-height: 200px`. If textarea grows beyond this, flexbox should handle it automatically.
   - No change needed unless issues arise

### Test Data Planning

The task provides a very long mermaid diagram. Key insight: inject dynamically in tests (cleaner, doesn't pollute dev experience).

Plan includes concrete test data (15+ line mermaid graph) for reproducibility.

### State for Next Session

If continuing this task:
1. CSS change is low risk - start there
2. Run existing mermaid tests to ensure no regression
3. Add new test block to `mermaid-interactions.spec.ts`
4. Assertion-based tests verify height behavior numerically

---

## File Paths Reference

| File | Path |
|------|------|
| Mermaid CSS | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/mermaidDiagram.css` |
| Mermaid View | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/MermaidDiagramView.tsx` |
| Mermaid E2E Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/mermaid-interactions.spec.ts` |
| E2E Helpers | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/helpers/editor-helpers.ts` |
