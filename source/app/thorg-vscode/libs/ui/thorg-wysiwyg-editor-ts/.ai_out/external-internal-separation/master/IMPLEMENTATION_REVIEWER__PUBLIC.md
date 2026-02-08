# Review: External/Internal Directory Separation

## Summary

Structural refactoring that reorganizes `src/` into `src/external/` (public API) and `src/internal/` (implementation details). The refactoring is clean, well-executed, and introduces no behavioral changes. All 642 tests pass. TypeScript compiles with 0 errors.

## Overall Assessment: PASS

This is a clean structural refactoring. The external/internal boundary is clear and correct. No logic changes were introduced.

---

## PASS Items

### Correctness
- All 642 tests pass (39/39 suites)
- TypeScript compilation: 0 errors
- No stale imports referencing old paths (`src/components/`, `src/types/`, etc.)
- All old directories properly removed

### Barrel Files
- `src/external/index.ts` exports the complete public API: `ThorgMarkdownEditor`, `ThorgEditorProps`, `UserEdit`, plus all wiki-link types and `DEFAULT_WIKI_LINK_CONFIG`
- `src/index.ts` properly re-exports everything from `src/external/`
- Internal barrel files (`constants/index.ts`, `context/index.ts`) are well-structured

### No Logic Changes
- Confirmed: purely structural (file moves + import path updates). No behavioral modifications.

### Boundary Clarity
- **External** (`src/external/`): Main component + consumer-facing type contracts -- correct
- **Internal** (`src/internal/`): Plugins, contexts, constants, styling -- correct
- Internal modules correctly import types from `../../external/wiki-link-types` (types are the public contract)
- The main component in external correctly orchestrates internal pieces

### Package.json Exports
- `exports` field correctly points `"."` to `src/index.ts` with both `types` and `import` conditions
- Appropriate for a private library consumed within the monorepo

### CLAUDE.md Updates
- `0_project_overview.md`: Updated with new directory structure documentation
- `0_component_interface.md`: Path updated to `./src/external/ThorgMarkdownEditor.tsx`
- `2_ts_coding_standards.md`: Constants path updated to `src/internal/constants/`

### Stale File Handling
- Root `ThorgMarkdownEditorConstants.ts` properly removed
- Content moved to `src/internal/constants/MilkdownListenerConstants.ts` with descriptive name
- No file duplication

### DRY / SRP Compliance
- No duplication introduced
- Barrel files are single-purpose (re-export only)
- Separation is clean with no circular dependencies

---

## ISSUE Items

None.

---

## Suggestions (Non-blocking)

### 1. Dead code: empty ThorgMarkdownEditorConstants object

**File**: `src/internal/constants/MilkdownListenerConstants.ts` (line 14-16)

```typescript
export const ThorgMarkdownEditorConstants = {

}
```

This empty object is exported but never imported by any file. It appears to be a leftover from the original root constants file that was moved here. It should be removed for code hygiene (KISS: unused code is not good).

**Severity**: Minor / Non-blocking
