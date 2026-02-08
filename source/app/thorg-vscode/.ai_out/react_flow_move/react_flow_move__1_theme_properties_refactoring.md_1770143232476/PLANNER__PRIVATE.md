# PLANNER Private Context - Phase 1: ThemeProperties Refactoring

## Research Findings

### Current State Analysis

**ThemeProperties Location:**
- `thorg-presentation/src/styling/theme.types.ts` - 40 flat properties (corrected from initial 52)

**Theme Builders:**
- `thorg-presentation/src/styling/vscodeTheme.ts` - `createVSCodeTheme()` function
- `thorg-presentation/src/test-utils/storybook/mockThemes.ts` - `mockLightTheme`, `mockDarkTheme`

**Target Location:**
- `libs/core-shared/thorg-core-data-only-ts/src/` - Package name: `@thorg/core-data-only`

### Dependency Chain
```
@thorg/presentation
  └── @thorg/core-shared
        └── @thorg/core-data-only  (target for ThemeProperties)
```

`@thorg/presentation` currently has transitive access to `@thorg/core-data-only` through `@thorg/core-shared`. For cleaner architecture, add direct dependency.

### Usage Analysis (from grep)

**High-frequency patterns:**
- `theme.backgroundColor` (6 files)
- `theme.textColor` (10+ files)
- `theme.fontFamily` (10+ files)
- `theme.fontSizeMedium` (5 files)
- `theme.spacingMedium` (6 files)
- `theme.inputBackgroundColor` (4 files)
- `theme.borderColor` (5 files)

**Edge-specific patterns (for future react-flow library):**
- `theme.edgeStrokeDefault` (2 files)
- `theme.edgeStrokeEmphasis` (5 files)
- `theme.edgeStrokeFaded` (2 files)

**Minimap patterns:**
- `theme.minimapBackground` (1 file)
- `theme.minimapSliderBackground` (2 files)

### Special Cases Identified

**WriteVSCodeThemeDevSubCommand.ts:**
This file iterates dynamically over theme properties:
```typescript
Object.entries(theme).forEach(([key, value]) => { ... })
```

This pattern breaks with nested structures. Solution: Inline `flattenTheme()` helper in this file.

### Files Not Needing Code Changes (Import Only)
- `QuickSearchView.tsx`
- `EdgeStyleProvider.ts`
- `EdgePatterns.tsx`
- `ThorgResizable.types.ts`
- `ThorgMainWebview.types.ts`

These only import the type, no property access patterns to update.

## Design Rationale

### Why Nested Interfaces?
1. **Discoverability**: IDE autocomplete shows `theme.edge.` to find edge-related properties
2. **SRP**: Each sub-interface has a single concern
3. **Extensibility**: Clear where to add new properties
4. **Future-proofing**: When `thorg-react-flow` library is created, it can depend on just the edge theme

### Why core-data-only vs. core-shared?
- `core-data-only` is explicitly for "interfaces, types, and data classes only"
- `ThemeProperties` is pure data - no logic
- Keeps dependency graph simpler
- CRITICAL: No functions allowed in this library (flattenTheme must go elsewhere)

### Why Inline flattenTheme() in WriteVSCodeThemeDevSubCommand?
- It's the only consumer
- Function is ~10 lines
- KISS: Don't share what doesn't need to be shared
- Respects `core-data-only` DATA-ONLY constraint

### Why Single Atomic Change?
- TypeScript compiler catches missed updates
- No intermediate broken states
- Easier to review as one coherent change

## Implementation Notes for IMPLEMENTER

### Order of Operations
1. Create types in `@thorg/core-data-only` FIRST
2. Add package.json dependency SECOND
3. Update theme builders THIRD (vscodeTheme.ts and mockThemes.ts)
4. Update all component usages FOURTH (TypeScript errors will guide this)
5. Update re-exports FIFTH
6. Verify LAST

### Common Pitfalls to Avoid
1. Don't forget to update `mockThemes.ts` - tests depend on it
2. Remember to inline `flattenTheme()` in `WriteVSCodeThemeDevSubCommand.ts`
3. Remember to update `thorg-core-data-only-ts/src/index.ts` to export theme types
4. Test with BOTH light and dark themes

### Verification Commands
```bash
./compile.sh                 # Must succeed
npm run test                 # Must pass
npm run test:vscode          # Must pass
```

## Questions Resolved

- Q: Should `@thorg/presentation` depend directly on `@thorg/core-data-only`?
- A: Yes, for cleaner architecture. Add `"@thorg/core-data-only": "*"` to package.json.

- Q: How to handle `WriteVSCodeThemeDevSubCommand.ts`?
- A: Inline `flattenTheme()` helper function directly in that file.

- Q: Where does `flattenTheme()` go?
- A: Inlined in `WriteVSCodeThemeDevSubCommand.ts` - NOT in `@thorg/core-data-only` (violates DATA-ONLY constraint).

## Commit Strategy Recommendation

Single commit with message:
```
Refactor ThemeProperties: flat structure to nested sub-interfaces

- Move ThemeProperties to @thorg/core-data-only
- Organize 40 properties into 9 logical groups
- Update all 27+ consumer files to use new nested paths
- Inline flattenTheme() in WriteVSCodeThemeDevSubCommand.ts
- Maintain backward compatibility via re-export

This enables sharing ThemeProperties between thorg-presentation
and future thorg-react-flow library.
```

---

## Iteration 1 Notes

### Feedback Received and Addressed

All feedback from PLAN_REVIEWER was evaluated and accepted:

1. **CRITICAL - flattenTheme() location**: Moved from library to inline in consumer. This was a legitimate constraint violation.

2. **Property count**: Corrected from 52 to 40. Cosmetic but accuracy matters.

3. **Test file handling**: Clarified that mockThemes.ts update handles test files automatically.

4. **Build order**: Verified and documented that build order is correct via existing dependency chain.

5. **Type completeness test**: Removed - compiler is the safety net.

6. **Commit strategy**: Explicitly single atomic commit.

7. **Visual testing**: Both light and dark themes required.

### Why All Feedback Was Accepted

The reviewer's feedback was well-reasoned and aligned with project principles:
- The `flattenTheme()` issue was a genuine constraint violation (DATA-ONLY library)
- Other suggestions improved clarity and reduced unnecessary work
- No feedback conflicted with KISS or PARETO principles

### Plan Status

Plan is now ready for implementation. All blockers resolved.
