# Phase 02: Migration & Cleanup

## Objective
Migrate all components from `theme` prop + inline styles to CSS variable consumption, remove old theme code, and wire up `PreSetThemes.Craft` as the active theme via the centralized hook.

## Prerequisites
- Phase 01 complete: `useApplyThemeVariables` hook and `PreSetThemes.Craft` exist in `thorg-react-primitives`

## Scope

### In Scope
- **Remove old theme code:**
  - `useEditorThemeVariables` from `thorg-wysiwyg-editor-ts/src/hooks/`
  - `useEditorThemeVariables.test.ts`
  - `createVSCodeTheme()` from `thorg-presentation/src/styling/vscodeTheme.ts`
  - `useVSCodeTheme` from `webview/thorg/hook/useVSCodeTheme.ts`
  - `theme.types.ts` re-exports from `thorg-presentation/src/styling/` (if only re-exporting theme types now available via `@thorg/core-data-only`)

- **Wire up centralized hook:**
  - Update `webview/thorg/index.tsx` to call `useApplyThemeVariables(PreSetThemes.Craft)` instead of `useVSCodeTheme()`
  - Update editor `DevBootstrapApp.tsx` to use `useApplyThemeVariables(PreSetThemes.Craft)` instead of `useEditorThemeVariables(mockTheme.editor)`

- **Migrate components from inline styles → CSS vars:**
  - `webview/thorg/index.tsx` (App component) — `theme.typography.fontFamily`, `theme.core.textColor`
  - `ThorgMainWebview.tsx` — `theme.core.backgroundColor`, `theme.core.borderColor`, `theme.core.textColor`, `theme.typography.fontFamily`, `theme.error.color`
  - `ThorgResizable.tsx` (Group) — remove ad-hoc CSS var injection (`useEffect` setting 4 vars)
  - `ReactFlowPoc.tsx` — `theme.core.backgroundColor`, `theme.core.textColor`, `theme.typography.fontFamily`
  - `ReactFlowContainer.tsx` — `getNodeStyle()` using `theme.input.*`, `theme.typography.*`

- **Remove `theme` prop from migrated components:**
  - Update component interfaces (e.g., `ThorgMainWebview.types.ts`) to remove `theme: ThemeProperties`
  - Remove `theme` prop passing throughout the component tree

- **Update or remove `editor-variables.css`:**
  - The centralized hook now sets all editor CSS vars at runtime. Evaluate whether `editor-variables.css` defaults are still needed (they may serve as documentation or fallback). If the hook always runs before components render, the CSS defaults are redundant and can be removed.

- **Update tests:**
  - Tests that used `useEditorThemeVariables` should use `useApplyThemeVariables` instead
  - Tests that relied on `theme` prop should be updated to work with CSS vars
  - Ensure mock themes in `thorg-ui-test-tools` remain usable (they provide `ThemeProperties` objects that can be passed to the centralized hook in test setups)

### Out of Scope
- Changing `ThemeProperties` interface
- Adding new design themes
- User-facing theme selection

## Implementation Guidance

### Migration Pattern for Components

**Before (inline styles via prop):**
```tsx
// Component receives theme prop
const MyComponent = ({ theme }: { theme: ThemeProperties }) => (
  <div style={{ backgroundColor: theme.core.backgroundColor, color: theme.core.textColor }}>
    ...
  </div>
);
```

**After (CSS variables):**
```tsx
// Component uses CSS class — no theme prop needed
const MyComponent = () => (
  <div className={styles.container}>
    ...
  </div>
);
```
```css
/* Component CSS module */
.container {
  background-color: var(--thorg-core-bg);
  color: var(--thorg-core-text-color);
}
```

For components that need CSS vars in JS style objects (e.g., React Flow nodes):
```typescript
const nodeStyle = {
  backgroundColor: 'var(--thorg-input-bg)',
  color: 'var(--thorg-input-text-color)',
  border: '1px solid var(--thorg-input-border-color)',
};
```

### Webview Entry Point Update

```typescript
// webview/thorg/index.tsx — BEFORE
const App = () => {
  const theme = useVSCodeTheme();
  return <ThorgMainWebview theme={theme} ... />;
};

// AFTER
import { useApplyThemeVariables, PreSetThemes } from 'thorg-react-primitives';

const App = () => {
  useApplyThemeVariables(PreSetThemes.Craft);
  return <ThorgMainWebview ... />;  // No theme prop
};
```

### Editor DevBootstrap Update

```typescript
// DevBootstrapApp.tsx — BEFORE
const theme = isDark ? mockDarkTheme : mockLightTheme;
useEditorThemeVariables(theme.editor);

// AFTER
import { useApplyThemeVariables, PreSetThemes } from 'thorg-react-primitives';
useApplyThemeVariables(PreSetThemes.Craft);
```

### Files Likely Involved

| File | Action |
|------|--------|
| `webview/thorg/index.tsx` | Replace `useVSCodeTheme` with `useApplyThemeVariables(PreSetThemes.Craft)`, remove inline styles |
| `webview/thorg/hook/useVSCodeTheme.ts` | **Delete** |
| `thorg-presentation/src/styling/vscodeTheme.ts` | **Delete** |
| `thorg-presentation/src/styling/theme.types.ts` | Evaluate: delete if only re-exporting types available from `@thorg/core-data-only` |
| `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx` | Migrate to CSS vars, remove `theme` prop |
| `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.types.ts` | Remove `theme` from props interface |
| `thorg-presentation/src/components/common/resizable/ThorgResizable.tsx` | Remove ad-hoc CSS var injection, remove `theme` prop |
| `libs/ui/thorg-react-flow/src/poc/ReactFlowPoc.tsx` | Migrate to CSS vars, remove `theme` prop |
| `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/ReactFlowContainer.tsx` | Migrate `getNodeStyle()` to CSS vars |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` | **Delete** |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` | **Delete** |
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` | Evaluate: remove defaults if redundant |
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx` | Use centralized hook + `PreSetThemes.Craft` |

### Dependency Considerations

- `thorg-presentation` may need `thorg-react-primitives` as a dependency (for the hook). Check if it already depends on it; if not, add it.
- `thorg-react-flow` may need `thorg-react-primitives` for CSS var usage in JS style objects. However, if it only uses `var(--thorg-*)` string literals in CSS or inline styles, no import is needed — CSS vars are global.
- `webview/` needs access to `thorg-react-primitives` for `useApplyThemeVariables` and `PreSetThemes`.

## Acceptance Criteria
- [ ] `useEditorThemeVariables` and its test file deleted from `thorg-wysiwyg-editor-ts`
- [ ] `vscodeTheme.ts` and `useVSCodeTheme.ts` deleted
- [ ] `webview/thorg/index.tsx` uses `useApplyThemeVariables(PreSetThemes.Craft)`
- [ ] Editor `DevBootstrapApp.tsx` uses `useApplyThemeVariables(PreSetThemes.Craft)`
- [ ] `ThorgMainWebview` uses CSS vars, `theme` prop removed from its interface
- [ ] `ThorgResizable.Group` no longer has ad-hoc CSS var injection
- [ ] `ReactFlowPoc` and `ReactFlowContainer` use CSS vars instead of inline theme styles
- [ ] No component imports or passes `theme: ThemeProperties` for styling purposes
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes
- [ ] Craft theme visually renders correctly (manual verification)

## Notes
- When removing `theme` prop from components, trace ALL call sites to remove prop passing. Use TypeScript compilation errors as a guide — removing the prop from the interface will flag all sites that still pass it.
- Some tests in `thorg-wysiwyg-editor-ts` may reference `useEditorThemeVariables`. These should be updated to use the centralized hook or simply verify CSS variables are present.
- The `mockDarkTheme` / `mockLightTheme` in `thorg-ui-test-tools` remain useful — test setups can call `useApplyThemeVariables(mockDarkTheme)` to inject theme CSS vars before rendering components under test.
