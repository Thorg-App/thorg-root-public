# Implementation Review: Smart Scroll Positioning When Exiting Mermaid Edit Mode

## Summary

The implementation successfully adds smart scroll positioning after exiting mermaid edit mode via keyboard navigation. The code is well-structured, follows the approved plan closely, and all tests pass (34 E2E tests, 701 unit tests, TypeScript type check).

**Overall Assessment: APPROVED**

---

## Verification Results

| Check | Status |
|-------|--------|
| E2E Tests | 34 passed (5 skipped - unrelated to this feature) |
| Unit Tests | 701 passed |
| TypeScript | No errors |
| Plan Adherence | High - matches approved architecture |

---

## APPROVED Items

### 1. Code Structure and SRP

The implementation correctly separates concerns:
- `mermaidScrollUtils.ts` - Pure utility functions (scroll calculation, container detection)
- `MermaidDiagramView.tsx` - Integration point only (single call in `moveProseMirrorCursor`)

This follows SRP: the utilities have one reason to change (scroll algorithm), the component has one integration point.

### 2. Algorithm Implementation

The dead zone algorithm is exactly as planned:
```typescript
const DEAD_ZONE_MIN = 0.35;
const DEAD_ZONE_MAX = 0.65;
const TARGET_RATIO = 0.50;
```

The calculation is straightforward and correct:
- Returns 0 when cursor is in dead zone
- Returns delta to center when outside dead zone

### 3. Exit Method Discrimination

| Exit Method | Calls `moveProseMirrorCursor` | Smart Scroll |
|-------------|------------------------------|--------------|
| ArrowDown on last line | Yes | Yes |
| ArrowUp on first line | Yes | Yes |
| Enter | Yes | Yes |
| Toggle button | No (calls `saveCode`) | No |
| Escape | No (calls `saveCode`) | No |
| Blur | No (calls `saveCode`) | No |

This correctly implements the plan's requirement that only keyboard navigation exits trigger scroll adjustment.

### 4. Test Coverage

All acceptance criteria are covered by E2E tests:

| Criteria | Test |
|----------|------|
| ArrowDown exit scrolls | M-SP1 |
| ArrowUp exit scrolls | M-SP2 |
| Dead zone prevents scroll | M-SP3 |
| Non-keyboard exit no scroll | M-SP4 |
| Enter exit scrolls | M-SP5 |

### 5. Documentation Update

`src/internal/plugins/mermaid/CLAUDE.md` is properly updated with:
- New file reference in Quick Reference table
- Key Decision #7 explaining the feature
- Test file reference in Testing section

---

## Deviation Assessment

### M-SP4: Changed from blur to toggle button

**Original Plan**: Test blur (click outside) does not trigger scroll.

**Actual Implementation**: Tests toggle button exit instead.

**Assessment: ACCEPTABLE**

The implementor's rationale is valid: clicking elsewhere in the editor causes ProseMirror to scroll to the click position (its default behavior), making the scroll position assertion unreliable. The toggle button exit is a cleaner test that still verifies the core requirement: non-keyboard exits do not trigger smart scroll.

The code path is the same - both toggle button and blur call `saveCode()` without calling `moveProseMirrorCursor()`, so the test still validates the correct behavior.

---

## CONCERNS (None Blocking)

### 1. Minor - Helper Code Duplication in E2E Tests

The three helper functions (`getCursorYRelativeToViewport`, `getViewportHeight`, `getScrollPosition`) contain duplicated scroll container detection logic. This is acceptable for test code but could be DRYed up by extracting a common `findScrollContainer` helper.

**Severity**: Low (test code only, duplicated logic is simple)

**Recommendation**: Consider extracting a shared helper in future if more scroll-related tests are added.

---

## SUGGESTIONS (Optional Improvements)

### 1. Consider Exporting Constants

The dead zone constants are duplicated in the test file:
```typescript
// In mermaidScrollUtils.ts
const DEAD_ZONE_MIN = 0.35;

// In e2e/mermaid-scroll-positioning.spec.ts (duplicated)
const DEAD_ZONE_MIN = 0.35;
```

This duplication is acceptable since:
- Test file explicitly documents expected values
- Constants are unlikely to change
- E2E tests run in browser, would need separate export anyway

If these constants do need to change, update both locations.

### 2. `waitForTimeout` Usage in Tests

The tests use `await page.waitForTimeout(50)` and `await page.waitForTimeout(100)` for scroll settling and animation. While acceptable for this use case (simple timing), future tests could use more robust approaches like polling for scroll position to stabilize.

---

## BLOCKING ISSUES

None.

---

## Files Reviewed

| File | Path |
|------|------|
| Scroll Utils | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/mermaidScrollUtils.ts` |
| Component Integration | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/MermaidDiagramView.tsx` (lines 283-312, 369-377) |
| E2E Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/mermaid-scroll-positioning.spec.ts` |
| Documentation | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/mermaid/CLAUDE.md` |
| Plan | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out/mermaid-scroll-positioning/mermaid-to-expand-the-edit-area-to-accomodate-longer-code/PLANNER__PUBLIC.md` |
| Implementation Report | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out/mermaid-scroll-positioning/mermaid-to-expand-the-edit-area-to-accomodate-longer-code/IMPLEMENTOR__PUBLIC.md` |

---

## Recommendation

**APPROVED** - The implementation is complete, well-tested, follows the approved plan, and adheres to project standards (DRY, SRP, KISS). The noted deviation (M-SP4 test method change) is acceptable. Ship it.
