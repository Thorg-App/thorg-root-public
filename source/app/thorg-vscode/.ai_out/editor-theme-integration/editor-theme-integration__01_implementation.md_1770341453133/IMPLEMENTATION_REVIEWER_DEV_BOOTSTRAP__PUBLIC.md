# Review: DevBootstrapApp useEditorThemeVariables Wiring

## Summary

The change adds 3 lines (2 imports + 1 hook call) to `DevBootstrapApp.tsx` to wire up the `useEditorThemeVariables` hook with `mockDarkTheme.editor`. This ensures the dev bootstrap app applies editor theme CSS variables during local development, matching what the production VSCode webview would do.

**Verdict: LGTM.** This is a clean, minimal, correct wiring change.

## Verification

| Check | Result |
|-------|--------|
| `sanity_check.sh` | PASS |
| `compile.sh` | PASS |
| `npm run test` (full suite) | PASS |
| `useEditorThemeVariables.test.ts` (11 tests) | PASS |
| No tests removed | Confirmed |

## Analysis

### Import correctness

- `mockDarkTheme` is imported from `'thorg_thorg-ui-test-tools'` -- correct. This matches the established pattern used by other test/dev files (e.g., `BaseEdgeStyleProviderL0.test.ts`, `ComposedStyleProviderL1.test.ts`). The package is listed in `devDependencies` of `thorg-wysiwyg-editor-ts/package.json` (line 54), which is appropriate since `DevBootstrapApp` lives under `src/internal/dev/` and is not exported as part of the library's public API.

- `useEditorThemeVariables` is imported from `'../../hooks/useEditorThemeVariables'` -- correct. This is an internal relative import within the same library, which is the right approach for intra-library usage (as opposed to importing from the library name).

### Hook placement

The hook is called at line 199, after the `useState` calls and before the `useMemo`/`useCallback` calls. This follows React hook rules (called unconditionally at the top level of the component, before any conditional returns). Placement is correct.

### Minimal change

The diff is exactly what's needed -- two imports and one hook call with an explanatory comment. No unnecessary modifications.

### Architecture compliance

`DevBootstrapApp` is a dev-only component in `src/internal/dev/`. Using `mockDarkTheme` (a test fixture) here is appropriate -- this is exactly where mock data belongs. The production path will receive real theme data from the VSCode webview layer, maintaining the architecture boundary documented in the `thorg-wysiwyg-editor-ts/CLAUDE.md`.

## CRITICAL Issues

None.

## IMPORTANT Issues

None.

## Suggestions

None. The change is minimal and correct.
