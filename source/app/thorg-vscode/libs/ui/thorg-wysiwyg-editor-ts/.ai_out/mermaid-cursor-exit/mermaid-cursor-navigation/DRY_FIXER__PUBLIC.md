# DRY Analysis: Keyboard Navigation to Exit Mermaid Diagram Edit Area

## Summary

Found and fixed **2 genuine DRY violations**. The newly added navigation functions (`isOnFirstLine`, `isOnLastLine`, `shouldExitOnArrowKey`, `moveProseMirrorCursor`, `saveAndExitToDirection`) are well-structured with no internal knowledge duplication.

## Violations Found and Fixed

### Fix 1: Duplicated Render State Display JSX (MermaidDiagramView.tsx)

**What**: The JSX for displaying render states (loading, rendered SVG, error message) was duplicated between diagram mode (lines 419-435) and code preview mode (lines 453-467). The only difference was the loading text: "Rendering diagram..." vs "Rendering...".

**Why this is knowledge duplication**: "How to visually represent a render result" is a single piece of knowledge. If the error icon, error CSS class, SVG rendering approach, or state-to-UI mapping changes, both locations would need to change together.

**Fix**: Extracted a `RenderStateDisplay` component with a `loadingText` prop to handle the only varying dimension. Both diagram mode and code preview mode now use the shared component.

**Pre-existing or new**: Pre-existing duplication, not introduced by this branch. Fixed as part of the DRY pass since the component is directly related to the changed code.

### Fix 2: Stale and Duplicated Blur Handler Tests (MermaidDiagramView.test.tsx)

**What**: Two separate test sections tested the blur handler logic:
1. **"Blur Event Handler"** (old, lines 396-420): `shouldSaveOnBlur(relatedTargetClass)` -- did NOT include the `isExiting` flag
2. **"Blur Handler with Exit Flag"** (new, lines 875-906): `shouldSaveOnBlur(isExiting, relatedTargetClass)` -- the complete current implementation

**Why this is knowledge duplication**: Both sections encode "when should blur trigger a save?" The old section was made stale by this branch's addition of the `isExiting` flag. Its 3 test cases are a strict subset of the new section's 5 test cases (the 3 old cases correspond to `isExiting=false` variants in the new section).

**Fix**: Removed the old "Blur Event Handler" section entirely. The new "Blur Handler with Exit Flag" section already covers all cases including the `isExiting=false` scenarios.

## Items Analyzed but NOT Changed

### KeyModifiers interface duplication in tests

The `KeyModifiers` interface is declared in two test `describe` blocks (lines 256, 355). These are scoped within separate test blocks and represent different testing contexts (save-on-keydown vs insert-newline). Fixing this would require hoisting to file scope, adding complexity for minimal gain. Not worth changing.

### MermaidViewMode type declarations in tests

The type `MermaidViewMode = 'diagram' | 'code'` appears in multiple test blocks. These are pre-existing, trivial type aliases within scoped test blocks. The real type is defined in production code but not exported. Not worth exporting just for test convenience.

### Newly added navigation code

The new functions (`isOnFirstLine`, `isOnLastLine`, `shouldExitOnArrowKey`) are well-composed: `shouldExitOnArrowKey` calls `isOnFirstLine`/`isOnLastLine` rather than duplicating boundary detection logic. `saveAndExitToDirection` composes `saveCode()` + `moveProseMirrorCursor()` without duplicating save logic. No DRY issues found in the new code.

## Test Results

- **All 688 tests pass** across 41 test files (3 redundant tests removed)
- **TypeScript compilation clean** (no errors)
- Test count reduced from 691 to 688 due to removing the 3 tests in the stale "Blur Event Handler" section

## Files Modified

| File | Change |
|------|--------|
| `src/internal/plugins/mermaid/MermaidDiagramView.tsx` | Extracted `RenderStateDisplay` component, replaced duplicated JSX |
| `src/internal/plugins/mermaid/MermaidDiagramView.test.tsx` | Removed stale "Blur Event Handler" test section |
