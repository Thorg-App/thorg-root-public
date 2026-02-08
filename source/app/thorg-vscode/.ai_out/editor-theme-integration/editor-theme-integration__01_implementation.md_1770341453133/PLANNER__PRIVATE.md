# Planner Private State

## Files Read

1. `doc/theme/spec-editor-theme-integration.md` -- Original spec (27 CSS var mapping table + proposed interfaces)
2. `doc/ralph/editor-theme-integration/editor-theme-integration-high-level.md` -- High-level plan (approved)
3. `doc/ralph/editor-theme-integration/tasks/todo/01_implementation.md` -- Implementation task with ALL 45 CSS variable mappings
4. `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts` -- Current interface (227 lines, 9 sub-groups)
5. `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` -- Mock themes (157 lines, both light+dark)
6. `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` -- All 45 CSS vars with Nord values
7. `thorg-presentation/src/styling/vscodeTheme.ts` -- createVSCodeTheme() (93 lines)
8. `thorg-presentation/src/components/common/resizable/ThorgResizable.tsx` -- Pattern reference for hook
9. `libs/ui/thorg-wysiwyg-editor-ts/src/index.ts` -- Top barrel
10. `libs/ui/thorg-wysiwyg-editor-ts/src/external/index.ts` -- Public API barrel
11. `libs/ui/thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.tsx` -- Editor props (no theme prop)
12. `libs/core-shared/thorg-core-data-only-ts/src/theme/index.ts` -- Theme barrel
13. `libs/core-shared/thorg-core-data-only-ts/src/index.ts` -- Top-level barrel
14. `.storybook/preview.ts` -- No global theme decorator
15. `thorg-presentation/src/components/QuickQueryView/QuickQueryView/QuickQueryView.stories.tsx` -- Example story pattern
16. `libs/ui/thorg-ui-test-tools/src/index.ts` -- Exports mockLightTheme, mockDarkTheme
17. `libs/ui/thorg-wysiwyg-editor-ts/src/App.tsx` -- Dev entry point
18. `libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/index.ts` -- Dev bootstrap exports
19. `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/index.css` -- CSS import chain
20. `libs/ui/thorg-wysiwyg-editor-ts/src/test/fixtures/renderEditorHelper.tsx` -- Test pattern

## Key Observations

- The spec (doc 1) and implementation task (doc 3) have different CSS variable counts. The spec only covers colors (27 vars). The implementation task covers ALL 45 including sizing, spacing, typography. I followed the implementation task.
- `ThorgEditorProps` does NOT have a theme prop. The hook is designed to be called separately (not via props).
- The `src/hooks/` directory does not exist in the editor library.
- `editor-variables.css` is loaded through: `main.tsx -> index.css -> internal/styling/index.css -> editor-variables.css`
- Package names confirmed: `@thorg/core-data-only`, `thorg_thorg-wysiwyg-editor-ts`, `thorg_thorg-ui-test-tools`

## Decisions Made

1. **All 45 variables**: Went with the implementation task's complete list, not the spec's partial list
2. **No new stories**: Interpreted "Storybook wiring" as export readiness, not creating new stories
3. **DRY vs KISS for CSS var names**: Kept them as literal strings in the hook rather than a mapping constant
4. **Light theme colors**: Chose light equivalents that follow GitHub's light theme palette for reasonable defaults
5. **Hook placement**: `src/hooks/` (new directory) rather than `src/internal/` because it's exported as public API
