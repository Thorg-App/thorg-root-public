# Planner Output: Editor Theme Integration (Phase 01)

## Summary

The detailed implementation plan is ready at `DETAILED_PLAN.md`. The plan covers all 5 deliverables from the high-level plan: EditorTheme interface, mock themes, VSCode mapping, CSS variable injection hook, and Storybook readiness.

## Codebase Analysis Findings

### What I Verified
1. **`ThemeProperties.ts`** (227 lines) -- Clean, well-organized with section dividers and TSDoc. The pattern is clear: each theme group gets its own exported interface, grouped under the root `ThemeProperties`. Adding `EditorTheme` follows the exact same pattern.

2. **`editor-variables.css`** (139 lines) -- Contains exactly 45 CSS variables, all defined on `:root`. These map 1:1 to the proposed `EditorTheme` interface properties.

3. **`mockThemes.ts`** (157 lines) -- Both `mockLightTheme` and `mockDarkTheme` implement `ThemeProperties`. Adding `editor` is straightforward -- TypeScript will enforce completeness.

4. **`vscodeTheme.ts`** (93 lines) -- `createVSCodeTheme()` returns a `ThemeProperties` object. Adding `editor` follows the same pattern. Only ~5 of the 45 properties have clear VSCode CSS variable equivalents; the rest need hardcoded defaults marked `// #todo`.

5. **Editor library barrel** -- `src/index.ts` re-exports from `src/external/index.ts`. The new hook must be exported through this chain.

6. **No existing editor stories** -- All Storybook stories are in `thorg-presentation/`. The `thorg-wysiwyg-editor-ts` has zero stories.

### Key Findings

- **No `src/hooks/` directory exists** in the editor library -- it needs to be created.
- The `ThorgResizable.tsx` pattern (lines 36-44) is the reference for the hook: `useEffect` + `document.documentElement.style.setProperty()`.
- The package name for `thorg-core-data-only-ts` is `@thorg/core-data-only` (used in imports).
- The package name for `thorg-wysiwyg-editor-ts` is `thorg_thorg-wysiwyg-editor-ts`.
- The package name for `thorg-ui-test-tools` is `thorg_thorg-ui-test-tools`.

## Flags for Human Review

### No Questions Blocking Implementation

All requirements are clear. The only noteworthy items:

1. **Storybook Wiring Scope**: There are no editor stories to wire. The plan interprets "Storybook wiring" as exporting the hook and making it available for future stories. Creating actual editor component stories would be a separate task.

2. **CSS Variable Name Duplication**: The 45 CSS variable name strings will exist in both `editor-variables.css` (definitions) and `useEditorThemeVariables.ts` (runtime overrides). This is intentional -- they serve different purposes (static defaults vs. runtime injection). A mapping constant could eliminate this, but adds complexity for marginal benefit.

3. **Light Theme Color Values**: The plan proposes specific light-theme colors. These are reasonable defaults but may need designer review for brand consistency.

## Implementation Estimate

- Step 1 (Interfaces): ~30 min -- mechanical, well-defined
- Step 2 (Mock themes): ~15 min -- values are specified
- Step 3 (VSCode mapping): ~15 min -- values are specified
- Step 4 (Hook): ~20 min -- straightforward pattern
- Step 5 (Export): ~5 min
- Step 6 (Verification): ~15 min

Total: ~1.5-2 hours for an experienced implementor.
