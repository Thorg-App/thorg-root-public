# Implementation Plan: Mermaid Auto-Expand Edit Area

## Problem Understanding

### Goal
When entering mermaid edit mode, the textarea should auto-expand to show all code without internal scrolling. Upon returning to diagram mode, the container should shrink back to the diagram's natural SVG height.

### Key Requirements
1. **Auto-expand on edit**: Textarea height accommodates all mermaid code (no scrollbar within textarea)
2. **Natural height on exit**: Diagram mode uses the SVG's natural rendered height
3. **Minimum height floor**: Prevent collapsed state for small/empty code blocks

### Constraints
- Pure CSS solution preferred (KISS principle)
- Must work with existing React state flow
- No breaking changes to component interface
- Playwright E2E tests required for verification

---

## High-Level Architecture

### Current State
```
.mermaidDiagramCodeEditor { min-height: 200px; }
.mermaidDiagramTextarea   { min-height: 180px; resize: vertical; }
```
- Fixed minimum heights regardless of content
- User can manually resize with `resize: vertical`
- Long code requires scrolling within textarea

### Target State
```
Diagram Mode: Container height = SVG natural height (no change needed)
Code Mode:    Textarea height = max(180px, content height)
```

### Approach: CSS Field-Sizing

**Solution**: Use CSS `field-sizing: content` (Chrome 123+, Jan 2024)
- Modern browsers auto-size textarea to content
- Set `min-height` as floor (180px)
- No JavaScript needed for VSCode (Chromium-based)

**Browser Coverage**: VSCode webview uses Chromium, making CSS-only sufficient for primary use case.

---

## Implementation Phases

### Phase 1: CSS Auto-Sizing

**Goal**: Implement textarea auto-expansion using modern CSS

**Components Affected**: `mermaidDiagram.css`

**Key Steps**:
1. Add `field-sizing: content` to `.mermaidDiagramTextarea`
2. Keep `min-height: 180px` as floor
3. Remove `resize: vertical` (redundant with auto-sizing)

**CSS Change**:
```css
.mermaidDiagramTextarea {
  /* ... existing styles ... */

  /* Auto-expand to fit content (Chrome 123+) */
  field-sizing: content;

  /* Minimum height floor */
  min-height: 180px;

  /* Remove resize: vertical - auto-sizing handles this */
}
```

**Dependencies**: None

**Verification**:
- Open mermaid edit mode with long code - textarea should expand
- Open mermaid edit mode with short code - should not collapse below 180px

---

### Phase 2: JavaScript Fallback -- DEFERRED

**Status**: DEFERRED - Implement only if Safari/Firefox support becomes a requirement.

**Rationale**:
- VSCode webview uses Chromium, which supports `field-sizing: content`
- ~85% global browser support as of Jan 2026
- Adding JS fallback now violates KISS without clear need

**Future Implementation** (if needed):
- Use `useEffect` to measure `scrollHeight` and set height
- Feature-detect `field-sizing` support to skip JS when CSS works
- Trigger recalculation on `editableCode` change

---

### Phase 3: Playwright E2E Tests

**Goal**: Add automated tests for height behavior with deterministic assertions

**Components Affected**: `e2e/mermaid-interactions.spec.ts`, `e2e/helpers/editor-helpers.ts`

**Test Cases**:

| Test ID | Scenario | Assertion |
|---------|----------|-----------|
| M-AE1 | Long code expands edit area | `scrollHeight === clientHeight` (no internal scrollbar) AND `height > 400px` |
| M-AE2 | After exit, diagram shows natural height | Container height approximately equals SVG bounding box height |
| M-AE3 | Small code uses minimum height | `textarea.height >= 180px` |
| M-AE4 | Typing adds lines expands textarea | Height increases when adding newlines |
| M-AE5 | Deleting lines shrinks textarea | Height decreases (but not below 180px) |

**Key Steps**:
1. Add helper functions for height measurement
2. Add test data: long mermaid code constant (15+ lines)
3. Create tests in `e2e/mermaid-interactions.spec.ts` under new `describe` block

**New Test Block** (in existing `mermaid-interactions.spec.ts`):
```typescript
test.describe('Mermaid Auto-Expand', () => {
  test('M-AE1: GIVEN long mermaid code WHEN entering edit mode THEN textarea expands without scrollbar', async ({ page }) => {
    // Arrange: Insert long mermaid block
    // Act: Enter edit mode
    // Assert: scrollHeight === clientHeight AND height > 400px
  });

  test('M-AE2: GIVEN expanded edit mode WHEN exiting THEN container matches SVG height', async ({ page }) => {
    // Assert: container height ~= SVG bounding box height
  });

  test('M-AE3: GIVEN small mermaid code WHEN entering edit mode THEN minimum height preserved', async ({ page }) => {
    // Assert: textarea.height >= 180
  });
});
```

**Helper Functions to Add** (`editor-helpers.ts`):
```typescript
export async function getMermaidTextareaHeight(textarea: Locator): Promise<number>;
export async function getMermaidContainerHeight(mermaid: Locator): Promise<number>;
export async function isMermaidTextareaScrollable(textarea: Locator): Promise<boolean>;
```

**Test Data** - Long Mermaid Code (for M-AE1/M-AE2):
```
graph TD
    A[Start] --> B{Decision 1}
    B -->|Yes| C[Process 1]
    B -->|No| D[Process 2]
    C --> E{Decision 2}
    D --> E
    E -->|Option A| F[Result A]
    E -->|Option B| G[Result B]
    E -->|Option C| H[Result C]
    F --> I[Merge Point]
    G --> I
    H --> I
    I --> J{Final Check}
    J -->|Pass| K[Success]
    J -->|Fail| L[Retry]
    L --> B
    K --> M[End]
```

**Dependencies**: Phase 1

**Verification**: `npm run test:e2e` passes

---

## Technical Considerations

### CSS `field-sizing` Browser Support
- Chrome: 123+ (March 2024) -- VSCode webview
- Firefox: 133+ (planned)
- Safari: Not yet supported (as of Jan 2026)
- Edge: 123+ (follows Chromium)

**Conclusion**: CSS-only is sufficient for VSCode (Chromium-based).

### Performance
- CSS `field-sizing` is native and performant
- No performance concerns for this feature

### Edge Cases
1. **Empty code block**: Uses minimum height (180px)
2. **Very long code (1000+ lines)**: Still expands, browser handles gracefully
3. **Rapid typing**: CSS handles automatically

---

## Testing Strategy

### Unit Tests
No new unit tests needed - this is primarily CSS behavior.

### E2E Tests (Playwright)
See Phase 3 above. Key assertions:
- `scrollHeight === clientHeight` (no internal scrollbar)
- `height >= 180` (floor preserved)
- Container height matches SVG height after exit

**Note**: Assertion-based tests are preferred over screenshot tests for this feature because:
1. Height behavior is deterministic and measurable
2. Screenshot tests are brittle (font rendering, browser versions)
3. Numerical assertions are more maintainable long-term

### Manual Testing Checklist
1. [ ] Open long mermaid diagram edit mode - should see all code without scrolling within textarea
2. [ ] Exit edit mode - diagram height should match SVG content
3. [ ] Open small/empty mermaid edit mode - textarea should not collapse below 180px
4. [ ] Type new lines in edit mode - height should grow
5. [ ] Delete lines in edit mode - height should shrink (but not below minimum)

---

## File Changes Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `src/internal/plugins/mermaid/mermaidDiagram.css` | Modify | Add `field-sizing: content`, remove `resize: vertical` |
| `e2e/mermaid-interactions.spec.ts` | Modify | Add `Mermaid Auto-Expand` test block |
| `e2e/helpers/editor-helpers.ts` | Modify | Add height measurement helpers |

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| `field-sizing` not supported in target browser | Very Low (VSCode uses Chromium) | Low | Defer JS fallback to Phase 2 if needed |
| Visual regression on exit height | Low | Low | E2E assertions catch it |
| Breaking change to existing mermaid tests | Low | Medium | Run existing tests after CSS change |

---

## Open Questions -- RESOLVED

1. **Safari Support**: Is Safari browser support required for this library?
   - **Resolution**: No. VSCode webview uses Chromium. Phase 2 deferred.

2. **Maximum Height Cap**: Should there be a maximum height?
   - **Resolution**: No max for now (KISS). Revisit if users report issues.

3. **Animation on Resize**: Should height changes animate smoothly?
   - **Resolution**: No animation (KISS). Native behavior is acceptable.

---

## Acceptance Criteria

1. **AC-1**: Textarea auto-expands to show all mermaid code without internal scrollbar
2. **AC-2**: Minimum height of 180px is preserved for small/empty code
3. **AC-3**: Exiting edit mode returns container to SVG's natural height
4. **AC-4**: Playwright E2E tests verify all three behaviors pass
5. **AC-5**: No regression in existing mermaid interaction tests
