# Phase 1: ThemeProperties Refactoring & Migration - Implementation Plan

**Status:** READY FOR IMPLEMENTATION
**Complexity:** MEDIUM (mechanical refactoring with many files)
**Estimated File Changes:** ~27 files

---

## 1. Problem Understanding

### Goal
Refactor the flat `ThemeProperties` interface (40 properties) into logical nested sub-interfaces, then move it to `@thorg/core-data-only` to enable sharing between `thorg-presentation` and the future `thorg-react-flow` library.

### Key Constraints
- Must maintain type completeness (no property loss)
- Must update all 27+ files that reference `ThemeProperties`
- Target location: `libs/core-shared/thorg-core-data-only-ts/src/`
- Must preserve re-export from `thorg-presentation` for backward compatibility
- `@thorg/core-data-only` is DATA-ONLY: no functions, no logic

### Assumptions
- The nested interface structure from `react_flow_move-high-level.md` is the authoritative design
- No runtime behavior changes - this is a pure type refactoring
- All components will be updated in a single atomic change (no gradual migration)

---

## 2. High-Level Architecture

### Before
```
ThemeProperties (40 flat properties)
  └── theme.fontSizeSmall
  └── theme.edgeStrokeEmphasis
  └── ... (38 more)
```

### After
```
ThemeProperties (root)
  ├── core: CoreTheme
  │     ├── backgroundColor
  │     ├── textColor
  │     ├── textOpacity: TextOpacityTheme
  │     │     ├── secondary
  │     │     └── tertiary
  │     ├── highlightBackgroundColor
  │     ├── highlightTextColor
  │     └── borderColor
  ├── typography: TypographyTheme
  │     ├── fontFamily
  │     ├── fontSize: FontSizeTheme
  │     │     ├── small
  │     │     ├── medium
  │     │     └── large
  │     ├── fontWeight: FontWeightTheme
  │     │     ├── medium
  │     │     └── bold
  │     └── lineHeightBase
  ├── input: InputTheme
  │     ├── backgroundColor
  │     ├── textColor
  │     ├── placeholderColor
  │     ├── borderColor
  │     ├── listItemHoverBackgroundColor
  │     └── resultsListMaxHeight
  ├── spacing: SpacingTheme
  │     ├── small
  │     ├── medium
  │     ├── large
  │     └── xLarge
  ├── error: ErrorTheme
  │     ├── color
  │     └── borderColor
  ├── transitions: TransitionsTheme
  │     ├── durationShort
  │     └── timingFunctionDefault
  ├── borders: BordersTheme
  │     ├── widthDefault
  │     └── radiusDefault
  ├── minimap: MinimapTheme
  │     ├── background
  │     ├── slider: MinimapSliderTheme
  │     │     ├── background
  │     │     └── hoverBackground
  │     └── foregroundOpacity
  └── edge: EdgeTheme
        ├── stroke: EdgeStrokeTheme
        │     ├── default
        │     ├── emphasis
        │     └── faded
        ├── pattern: EdgePatternTheme
        │     ├── primary
        │     └── secondary
        └── decorationShadow
```

### Property Mapping (Old to New)

| Old Property | New Path |
|--------------|----------|
| `backgroundColor` | `core.backgroundColor` |
| `textColor` | `core.textColor` |
| `highlightBackgroundColor` | `core.highlightBackgroundColor` |
| `highlightTextColor` | `core.highlightTextColor` |
| `borderColor` | `core.borderColor` |
| `textOpacitySecondary` | `core.textOpacity.secondary` |
| `textOpacityTertiary` | `core.textOpacity.tertiary` |
| `fontFamily` | `typography.fontFamily` |
| `fontSizeSmall` | `typography.fontSize.small` |
| `fontSizeMedium` | `typography.fontSize.medium` |
| `fontSizeLarge` | `typography.fontSize.large` |
| `fontWeightMedium` | `typography.fontWeight.medium` |
| `fontWeightBold` | `typography.fontWeight.bold` |
| `lineHeightBase` | `typography.lineHeightBase` |
| `inputBackgroundColor` | `input.backgroundColor` |
| `inputTextColor` | `input.textColor` |
| `inputPlaceholderColor` | `input.placeholderColor` |
| `inputBorderColor` | `input.borderColor` |
| `listItemHoverBackgroundColor` | `input.listItemHoverBackgroundColor` |
| `resultsListMaxHeight` | `input.resultsListMaxHeight` |
| `spacingSmall` | `spacing.small` |
| `spacingMedium` | `spacing.medium` |
| `spacingLarge` | `spacing.large` |
| `spacingXLarge` | `spacing.xLarge` |
| `errorColor` | `error.color` |
| `errorBorderColor` | `error.borderColor` |
| `transitionDurationShort` | `transitions.durationShort` |
| `transitionTimingFunctionDefault` | `transitions.timingFunctionDefault` |
| `borderWidthDefault` | `borders.widthDefault` |
| `borderRadiusDefault` | `borders.radiusDefault` |
| `minimapBackground` | `minimap.background` |
| `minimapSliderBackground` | `minimap.slider.background` |
| `minimapSliderHoverBackground` | `minimap.slider.hoverBackground` |
| `minimapForegroundOpacity` | `minimap.foregroundOpacity` |
| `edgeStrokeDefault` | `edge.stroke.default` |
| `edgeStrokeEmphasis` | `edge.stroke.emphasis` |
| `edgeStrokeFaded` | `edge.stroke.faded` |
| `edgeDecorationShadow` | `edge.decorationShadow` |
| `edgePatternPrimary` | `edge.pattern.primary` |
| `edgePatternSecondary` | `edge.pattern.secondary` |

---

## 3. Implementation Phases

### Phase 1.1: Create New Type Definitions in core-data-only

**Goal:** Add all nested interfaces to `@thorg/core-data-only`.

**Files to Create:**
- `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`
- `libs/core-shared/thorg-core-data-only-ts/src/theme/index.ts`

**Steps:**
1. Create `src/theme/` directory in `thorg-core-data-only-ts`
2. Create `ThemeProperties.ts` with all nested interfaces (from high-level plan)
3. Create `index.ts` barrel export
4. Update `src/index.ts` to export from `./theme`

**Note:** No `flattenTheme()` function here - this library is DATA-ONLY.

**Verification:**
- Run `npm run compile:core-data-only` (or relevant compile command)
- Verify TypeScript compiles without errors

---

### Phase 1.2: Update Theme Builders

**Goal:** Update `createVSCodeTheme()` and mock themes to construct the new nested structure.

**Files to Modify:**
1. `thorg-presentation/src/styling/vscodeTheme.ts`
2. `thorg-presentation/src/test-utils/storybook/mockThemes.ts`

**Steps:**

For `vscodeTheme.ts`:
1. Update import to use `@thorg/core-data-only`
2. Refactor `createVSCodeTheme()` to return nested structure:

```typescript
export const createVSCodeTheme = (): ThemeProperties => ({
  core: {
    backgroundColor: 'var(--vscode-editor-background)',
    textColor: 'var(--vscode-foreground)',
    textOpacity: {
      secondary: '0.8',
      tertiary: '0.6',
    },
    highlightBackgroundColor: 'var(--vscode-list-hoverBackground)',
    highlightTextColor: 'var(--vscode-list-hoverForeground)',
    borderColor: 'var(--vscode-panel-border)',
  },
  typography: {
    fontFamily: 'var(--vscode-font-family)',
    fontSize: {
      small: '11px',
      medium: '13px',
      large: '15px',
    },
    fontWeight: {
      medium: '500',
      bold: '600',
    },
    lineHeightBase: '1.4',
  },
  // ... continue for all groups
});
```

For `mockThemes.ts`:
1. Update import to use `@thorg/core-data-only`
2. Refactor `mockLightTheme` and `mockDarkTheme` to nested structure

**Note:** Once `mockThemes.ts` is updated, test files using these mocks will work automatically.

**Verification:**
- TypeScript compiles without errors
- Run any existing theme-related tests

---

### Phase 1.3: Update All Component Usages

**Goal:** Update all files that access `theme.xxx` properties to use new nested paths.

**Files to Modify (27 files):**

**thorg-presentation components:**
| File | Properties Used |
|------|-----------------|
| `components/common/Dropdown/Dropdown.tsx` | input.*, typography.*, spacing.*, borders.*, transitions.* |
| `components/common/LayoutControl/LayoutControl.tsx` | input.textColor |
| `components/common/resizable/ThorgResizable.tsx` | core.borderColor, core.highlightBackgroundColor, input.borderColor, core.textColor |
| `components/common/resizable/ThorgResizable.types.ts` | (type import only) |
| `components/QuickQueryView/QuickQueryNoteDescription/QuickQueryNoteDescription.tsx` | core.textColor, typography.*, core.textOpacity.secondary |
| `components/QuickQueryView/QuickQueryNoteName/QuickQueryNoteName.tsx` | core.textColor, typography.* |
| `components/QuickQueryView/QuickQueryNoteNameWithVault/QuickQueryNoteNameWithVault.tsx` | spacing.*, core.textOpacity.tertiary, typography.fontSize.small, core.textColor, typography.fontFamily |
| `components/QuickQueryView/QuickQueryNoteTitle/QuickQueryNoteTitle.tsx` | core.textColor, typography.*, spacing.small |
| `components/QuickQueryView/QuickQueryNoteVault/QuickQueryNoteVault.tsx` | core.textColor, typography.*, core.textOpacity.secondary |
| `components/QuickQueryView/QuickQueryResultRow/QuickQueryResultRow.tsx` | core.*, input.listItemHoverBackgroundColor, spacing.*, borders.*, transitions.* |
| `components/QuickQueryView/QuickQueryResultsList/QuickQueryResultsList.tsx` | core.*, borders.*, input.resultsListMaxHeight, spacing.*, typography.fontFamily |
| `components/QuickQueryView/QuickQueryTextInput/QuickQueryTextInput.tsx` | input.*, borders.*, typography.*, spacing.* |
| `components/QuickQueryView/QuickQueryView/QuickQueryView.tsx` | core.*, spacing.*, error.*, borders.* |
| `components/QuickSearchView/QuickSearchView.tsx` | (type import only) |
| `components/ReactFlow/container/ReactFlowContainer.tsx` | input.*, typography.*, minimap.*, core.textColor |
| `components/ReactFlow/container/edge/EdgeStyleProvider.ts` | (type import only) |
| `components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.ts` | edge.stroke.* |
| `components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.ts` | edge.stroke.faded |
| `components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.test.ts` | edge.stroke.* |
| `components/ReactFlow/container/edge/patterns/EdgePatterns.tsx` | (type import only) |
| `components/ReactFlow/container/edge/patterns/EmbedHierarchyPattern.tsx` | edge.stroke.* |
| `components/ReactFlow/poc/ReactFlowPoc.tsx` | core.backgroundColor, core.textColor, typography.fontFamily |
| `components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx` | core.*, typography.fontFamily, error.color |
| `components/vsc/view/ThorgMainWebview/ThorgMainWebview.types.ts` | (type import only) |

**Test files:**
| File | Properties Used |
|------|-----------------|
| `components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.test.ts` | Uses `mockDarkTheme` - will work after Phase 1.2 |

**thorg-vscode files:**
| File | Properties Used |
|------|-----------------|
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` | Iterates all properties dynamically - needs `flattenTheme()` helper inlined |

**Steps for each component file:**
1. Update import to use `@thorg/core-data-only` (or keep using re-export from `@thorg/presentation`)
2. Update all property accesses using the mapping table

**Example transformation:**
```typescript
// Before
backgroundColor: theme.backgroundColor,
color: theme.textColor,
fontFamily: theme.fontFamily,
padding: theme.spacingXLarge,

// After
backgroundColor: theme.core.backgroundColor,
color: theme.core.textColor,
fontFamily: theme.typography.fontFamily,
padding: theme.spacing.xLarge,
```

**Special Case: WriteVSCodeThemeDevSubCommand.ts**

This file dynamically iterates over theme properties using `Object.entries(theme)`. This pattern needs adjustment for nested structure.

**Solution:** Inline a `flattenTheme()` helper function directly in this file. This follows KISS - it's the only consumer, and the function is ~10 lines.

```typescript
// WriteVSCodeThemeDevSubCommand.ts

/** Flattens nested theme properties into a flat Record for iteration. */
function flattenTheme(theme: ThemeProperties): Record<string, string> {
  const result: Record<string, string> = {};

  function flatten(obj: object, prefix = ''): void {
    for (const [key, value] of Object.entries(obj)) {
      const newKey = prefix ? `${prefix}.${key}` : key;
      if (typeof value === 'object' && value !== null) {
        flatten(value, newKey);
      } else {
        result[newKey] = value as string;
      }
    }
  }

  flatten(theme);
  return result;
}

// Usage in the command:
Object.entries(flattenTheme(theme)).filter(([key, value]) => this.isColorValue(key, value))
```

---

### Phase 1.4: Update Re-exports and Imports

**Goal:** Set up proper re-exports for backward compatibility.

**Files to Modify:**

1. `thorg-presentation/src/styling/theme.types.ts`
   - Remove interface definitions
   - Re-export from `@thorg/core-data-only`:
     ```typescript
     export type {
       ThemeProperties,
       CoreTheme,
       TypographyTheme,
       // ... all sub-interfaces
     } from '@thorg/core-data-only';
     ```

2. `thorg-presentation/src/index.ts`
   - Verify re-export of theme types still works

3. `thorg-presentation/package.json`
   - Add direct dependency on `@thorg/core-data-only`: `"@thorg/core-data-only": "*"`

**Verification:**
- Consumers importing from `@thorg/presentation` still get `ThemeProperties`
- No breaking changes for existing imports
- Verify `@thorg/core-data-only` is available in build order (it compiles before `thorg-presentation` via `@thorg/core-shared` dependency chain)

---

### Phase 1.5: Final Verification

**Goal:** Ensure everything compiles and tests pass.

**Steps:**
1. Run `./compile.sh` - must succeed
2. Run `npm run test` - must pass
3. Run `npm run test:vscode` - must pass
4. Visual spot-check: Start extension, verify components render correctly
   - Test with BOTH light and dark themes

---

## 4. Technical Considerations

### Error Handling
- This is a type-only refactoring; no runtime error handling changes needed
- TypeScript compiler will catch any missed property updates

### Performance
- No performance impact - identical runtime behavior
- Nested object access has negligible overhead

### Security
- No security implications - pure type refactoring

---

## 5. Testing Strategy

### Unit Tests
- Existing tests for `BaseEdgeStyleProviderL0` and `ComposedStyleProviderL1` should pass after `mockThemes.ts` is updated (Phase 1.2)
- No explicit type completeness test needed - TypeScript compiler is the safety net

### Integration Tests
- Run full test suite after each phase
- `./compile.sh` is the primary integration gate

### Visual Testing
- After completion, manually verify with BOTH light and dark themes:
  - QuickQuery view renders correctly
  - ReactFlow graph renders with proper edge styling
  - Dropdown component styles correctly
  - Minimap shows proper colors

---

## 6. Files Summary

### Files to Create (2)
| File | Purpose |
|------|---------|
| `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts` | New nested interface definitions |
| `libs/core-shared/thorg-core-data-only-ts/src/theme/index.ts` | Barrel export |

### Files to Modify (27+)
See Phase 1.3 for complete list.

### Dependency Updates (1)
| File | Change |
|------|--------|
| `thorg-presentation/package.json` | Add `"@thorg/core-data-only": "*"` |

---

## 7. Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Missing property in migration | LOW | HIGH | TypeScript compiler catches this |
| Incorrect property mapping | LOW | MEDIUM | Code review + visual testing |
| WriteVSCodeThemeDevSubCommand breaks | MEDIUM | LOW | Inline flattenTheme helper |
| Test failures | LOW | MEDIUM | mockThemes.ts update handles this |
| Build pipeline issues | LOW | MEDIUM | Run `./compile.sh` early and often |

---

## 8. Open Questions

None - all design decisions are captured and feedback has been addressed.

---

## 9. Execution Order

1. Create theme types in `@thorg/core-data-only` (Phase 1.1)
2. Update package.json dependency (Phase 1.4 - partial)
3. Update theme builders: `vscodeTheme.ts` and `mockThemes.ts` FIRST (Phase 1.2)
4. Update all component usages (Phase 1.3) - TypeScript errors will guide this
5. Update re-exports (Phase 1.4 - complete)
6. Final verification (Phase 1.5)

**Commit Strategy:**
- Single atomic commit after full verification (Phase 1.5)

---

## 10. Definition of Done

- [ ] All new interfaces exist in `@thorg/core-data-only`
- [ ] All 27+ files updated to use nested property access
- [ ] `flattenTheme()` inlined in `WriteVSCodeThemeDevSubCommand.ts`
- [ ] `thorg-presentation` re-exports `ThemeProperties` for backward compatibility
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes
- [ ] `npm run test:vscode` passes
- [ ] Visual verification: components render correctly (light AND dark themes)
