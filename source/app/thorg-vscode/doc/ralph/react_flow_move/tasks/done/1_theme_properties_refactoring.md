# Phase 1: ThemeProperties Refactoring & Migration

**Parent:** [react_flow_move-high-level.md](../../react_flow_move-high-level.md)

## Goal

Refactor `ThemeProperties` from flat structure to logical groupings, then move to `@thorg/core-data-only`.

## Context

The current `ThemeProperties` interface has ~52 flat properties. Before moving it to `core-data-only`, we refactor it into logical sub-interfaces for better discoverability, SRP compliance, and extensibility.

## Sub-tasks

### 1.1 Refactor ThemeProperties Structure

Create nested sub-interfaces in `thorg-presentation`:

```typescript
export interface ThemeProperties {
  core: CoreTheme;
  typography: TypographyTheme;
  input: InputTheme;
  spacing: SpacingTheme;
  error: ErrorTheme;
  transitions: TransitionsTheme;
  borders: BordersTheme;
  minimap: MinimapTheme;
  edge: EdgeTheme;
}
```

See parent document for full interface definitions.

### 1.2 Update All Usages in thorg-presentation

Update access patterns throughout the codebase:

```typescript
// Before → After
theme.fontSizeSmall        → theme.typography.fontSize.small
theme.fontWeightBold       → theme.typography.fontWeight.bold
theme.textOpacitySecondary → theme.core.textOpacity.secondary
theme.edgeStrokeEmphasis   → theme.edge.stroke.emphasis
theme.edgePatternPrimary   → theme.edge.pattern.primary
theme.minimapSliderBackground → theme.minimap.slider.background
```

### 1.3 Move ThemeProperties to @thorg/core-data-only

1. Create theme types file in `thorg-core-data-only-ts`
2. Export from package index
3. Update `thorg-presentation` imports to use `@thorg/core-data-only`

### 1.4 Add Re-export for Backward Compatibility

```typescript
// thorg-presentation/src/styling/theme.types.ts
export { ThemeProperties } from '@thorg/core-data-only';
```

## Testing

- [ ] Unit tests for new sub-interfaces (ensure type completeness)
- [ ] Verify existing theme consumers compile without errors
- [ ] Run `thorg-presentation` tests: `npm run test:presentation`
- [ ] Visual spot-check: components still render with correct styling

## Exit Criteria

- [ ] All theme usages updated to new nested access patterns
- [ ] `ThemeProperties` lives in `@thorg/core-data-only`
- [ ] All tests pass
- [ ] No compile errors in `./compile.sh`

## Files Likely Affected

- `thorg-presentation/src/styling/theme.types.ts`
- `thorg-presentation/src/styling/themeBuilder.ts` (or similar)
- `thorg-core-data-only-ts/src/` (new theme types file)
- All components using `ThemeProperties` (~16+ files)

## Risks

| Risk | Mitigation |
|------|------------|
| Many files to update | Mechanical change; use find-and-replace systematically |
| Breaking CSS variable mappings | Verify theme builder creates same CSS variables |
