# Architecture Review: Split ReactFlow into New Library

## Summary

**Status: APPROVED WITH CONDITIONS**

The architecture design is sound and aligns with the project's principles. The decision to create two libraries (`thorg-ui-shared-ts` for shared types and `thorg-react-flow` for ReactFlow components) is justified and follows DRY principles. However, there are minor clarifications needed before implementation.

---

## Strengths

### 1. Correct Dependency Direction
The design correctly identifies that Option A (minimal library with data-type dependencies) is the right choice. The dependency graph flows downward:
```
thorg-presentation -> thorg-react-flow -> thorg-ui-shared-ts
                                       -> @thorg/core-data-only
```
This prevents circular dependencies and maintains clean boundaries.

### 2. DRY Compliance
Creating `thorg-ui-shared-ts` to hold `ThemeProperties` is the right call. My analysis shows `ThemeProperties` is used in:
- 15+ components in `thorg-presentation` (QuickQueryView family, Dropdown, LayoutControl, ReactFlow components, resizable components)
- 1 command in `thorg-vscode` (`WriteVSCodeThemeDevSubCommand`)

Duplicating this interface (Option B) would violate DRY with a 51-line interface used across 16+ files.

### 3. Follows Existing Patterns
The proposed structure mirrors the existing `libs/ui/thorg-wysiwyg-editor-ts` pattern:
- Same directory location (`libs/ui/`)
- Same package naming convention (`thorg_thorg-*`)
- Same build integration approach (separate `npm install` tasks in `build.gradle.kts`)
- Same dependency on `@thorg/core-data-only` and shared types

### 4. Clean Component Extraction
The boundary for what moves vs stays is clear:
- **Moves**: All ReactFlow-specific code (container, edge styling, patterns)
- **Stays**: Generic UI controls (Dropdown, LayoutControl), application views

### 5. Backward Compatibility via Re-exports
The migration path preserves existing imports through re-exports in `thorg-presentation`, preventing breaking changes.

---

## Concerns

### MINOR: Missing `thorg-react-primitives` Build Integration

**Issue**: The design references adding `npmInstallUiShared` and `npmInstallReactFlow` tasks, but does not mention that `thorg-react-primitives` also exists in `libs/ui/` and currently has NO gradle task in the root `build.gradle.kts`.

**Impact**: Inconsistent build integration. The new libraries would be properly integrated while an existing library (`thorg-react-primitives`) remains outside the gradle build chain.

**Alternative**: Add `thorg-react-primitives` to the gradle build chain as part of this work, OR note it as out-of-scope but document the gap.

### MINOR: `thorg-ui-shared-ts` May Accumulate More Types

**Issue**: Currently, only `ThemeProperties` is planned for `thorg-ui-shared-ts`. The design should clarify whether this library is intended to hold other shared UI types in the future.

**Impact**: None immediate, but clarifying intent helps future developers understand the library's scope.

**Recommendation**: Add a brief note in the design stating: "This library is intended to hold UI-level type definitions shared across multiple UI libraries. Initially contains only ThemeProperties but may grow to include other cross-cutting UI types."

---

## Recommendations

### 1. Use Existing `thorg-react-primitives` Instead of `thorg-ui-shared-ts`

**Decision Point for Human Review**:

The existing `thorg-react-primitives` library is already at `libs/ui/thorg-react-primitives` and currently contains only simple React components (Button, icon components). It has no dependencies on thorg packages.

**Option A: Create new `thorg-ui-shared-ts`** (as proposed)
- Pros: Clear separation between "types" and "components"
- Cons: Adds yet another library; two libraries in `libs/ui/` with overlapping "shared primitives" concerns

**Option B: Put `ThemeProperties` in `thorg-react-primitives`**
- Pros: Fewer libraries to maintain; primitives already exist for sharing
- Cons: Mixes types with components; may cause confusion about library purpose

**My Recommendation**: Proceed with Option A (create `thorg-ui-shared-ts`). The separation between "pure types" and "components" is cleaner. A library containing only types can be safely depended on by any layer without pulling in React component code.

### 2. Clarify `LayoutControl` Callback Pattern

The design mentions:
> "Pass layout callback; keep controls in presentation."

This is the correct approach. `ReactFlowContainer` should accept an optional `renderLayoutControl?: (onLayoutChange: (layout: 'TB' | 'LR') => void) => React.ReactNode` prop, allowing `thorg-presentation` to inject the `LayoutControl` component. This keeps `thorg-react-flow` focused on graph rendering without UI chrome dependencies.

### 3. Verify React Version Alignment Strategy

The design mentions "Vite alias pattern (from wysiwyg-editor) handles this" for React version alignment. Ensure the vite.config.ts for `thorg-react-flow` includes the same `resolve.alias` configuration as `thorg-wysiwyg-editor-ts` to prevent React version mismatches at runtime.

---

## Decision Points for Human Review

### 1. Should `thorg-react-primitives` be integrated into gradle build chain now?

Currently `thorg-react-primitives` exists but has no `npmInstall` task in root `build.gradle.kts`. The wysiwyg-editor depends on it via `file:` reference.

- **Option A**: Add it now as part of this work (consistency)
- **Option B**: Leave as-is, address separately (smaller scope)

### 2. Confirm the intent is to NOT have separate Storybook for `thorg-react-flow`

The design recommends keeping stories in `thorg-presentation`. This is reasonable for now, but means developers need to work in the presentation layer to see ReactFlow component stories. Confirm this is acceptable.

---

## Approval Status

**APPROVED WITH CONDITIONS**

Conditions:
1. Clarify whether `thorg-react-primitives` will be added to gradle build chain (can be addressed separately)
2. Add brief documentation comment in `thorg-ui-shared-ts` about its intended scope

The architecture is well-reasoned, follows existing patterns, and correctly prioritizes DRY over implementation simplicity. The two-library approach (despite the overhead) is justified given the widespread usage of `ThemeProperties` and the clean separation of concerns it enables.

---

## Appendix: Verification Data

### ThemeProperties Usage Analysis
```
Files using ThemeProperties: 16+
- thorg-presentation/src/components/QuickQueryView/* (8 files)
- thorg-presentation/src/components/common/* (Dropdown, LayoutControl, resizable)
- thorg-presentation/src/components/ReactFlow/* (6 files)
- thorg-presentation/src/components/vsc/view/ThorgMainWebview/*
- thorg-presentation/src/styling/vscodeTheme.ts
- thorg-presentation/src/test-utils/storybook/mockThemes.ts
- src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts
```

### Existing Library Pattern Reference
```
libs/ui/thorg-wysiwyg-editor-ts/
  - package.json: "thorg_thorg-wysiwyg-editor-ts"
  - Dependencies: @thorg/core-data-only, thorg_thorg-react-primitives
  - Gradle: npmInstallEditorLib task with mustRunAfter(npmInstall)
```
