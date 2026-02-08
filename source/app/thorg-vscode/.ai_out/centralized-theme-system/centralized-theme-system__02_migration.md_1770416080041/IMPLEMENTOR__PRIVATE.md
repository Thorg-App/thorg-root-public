# Implementor Private State -- Phase 02 (Complete)

## Completed
- Sub-phase 2.1: mockThemes.ts fixed with `satisfies ThemeProperties`
- Sub-phase 2.2: useEditorThemeVariables deleted, DevBootstrapApp uses centralized hook
- Sub-phase 2.3: thorg-react-flow migrated from theme prop to CSS vars
- Sub-phase 2.4: thorg-presentation migrated, vscodeTheme.ts and theme.types.ts deleted
- Sub-phase 2.5: webview entry point uses centralized hook, useVSCodeTheme deleted
- Sub-phase 2.6: WriteVSCodeThemeDevSubCommand and utils deleted
- Sub-phase 2.7: Final verification passed (compile + tests + orphan search)

## Infrastructure Created (Phase A)
- `libs/ui/thorg-react-primitives/tsconfig.lib.json` was created to support project references.
  Excludes `main.tsx` and `App.tsx` (dev-only files).
  This produces `dist/` output that can be consumed by other `tsc --build` projects.

## Infrastructure Fixed (Phase B)
- `libs/ui/thorg-react-primitives/package.json` exports field updated to point to `dist/`
  instead of `src/` for webpack compatibility. Added `main` and `types` fields.

## Key Architecture After Migration

### Theme flow
```
webview/thorg/index.tsx
  -> useApplyThemeVariables(PreSetThemes.Craft)  // imported from @thorg/presentation
  -> sets ALL 126+ CSS vars on :root
  -> components use var(--thorg-*) -- no theme prop

DevBootstrapApp.tsx
  -> useApplyThemeVariables(PreSetThemes.Craft)  // imported from thorg_thorg-react-primitives
  -> same centralized hook
```

### Re-export chain
```
thorg-react-primitives
  -> exports useApplyThemeVariables, PreSetThemes

thorg-presentation/src/index.ts
  -> re-exports useApplyThemeVariables, PreSetThemes from thorg_thorg-react-primitives
  -> (so webview can import from @thorg/presentation)

webview/thorg/index.tsx
  -> imports useApplyThemeVariables, PreSetThemes from @thorg/presentation
```

### CSS Variable Mapping (ThorgResizable)
Old (ad-hoc) -> New (centralized)
- `--thorg-border-color` -> `--thorg-core-border-color`
- `--thorg-accent-color` -> `--thorg-core-highlight-bg`
- `--thorg-accent-color-active` -> `--thorg-input-border-color`
- `--thorg-text-color` -> `--thorg-core-text-color`

### Storybook Stories
- ThorgMainWebview stories use a `WithCraftTheme` decorator that applies CSS vars
- ReactFlowPoc and ReactFlowContainer stories had `theme` removed from args in Phase A

### QuickQuery/QuickSearch Components
- These still use `theme: ThemeProperties` prop (out of scope for this migration)
- Their import path was updated from `../styling/theme.types` to `@thorg/core-data-only`
- They use `import type` for clean type-only imports

### Pre-existing console.warn/console.log
- `ReactFlowContainer.tsx` has `console.warn` for malformed nodes/edges (marked with TODO)
- `DevBootstrapApp.tsx` has `console.log` for wiki link navigation (dev-only)
- `ThorgMainWebview.tsx` has various `console.log`/`console.error` for SSE and graph data
- These are tracked separately and not addressed in this migration

### Anchor Points Removed
- `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` (vscodeTheme.ts -- entire file deleted)
- `anchor_point.TkOZxPTdaljypz7vvyy1nQrC` (WriteVSCodeThemeDevSubCommand.ts -- entire file deleted)
