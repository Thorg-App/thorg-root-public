## thorg-wysiwyg-editor-ts

WYSIWYG Markdown editor built on Milkdown (ProseMirror-based).

### Architecture Principle: VSCode-Agnostic

**This library MUST remain VSCode-agnostic.**

- NO imports from `vscode` module
- NO direct use of `--vscode-*` CSS variables
- Theming is consumed via `ThemeProperties` from `@thorg/core-data-only`

The centralized `useApplyThemeVariables` hook (from `thorg-react-primitives`) sets all CSS variables
on `:root`, including editor-related variables consumed by this library.

This boundary enables:
- Storybook testing with mock themes
- Unit testing without VSCode runtime
- Potential reuse outside VSCode context

### Theming

CSS variables have fallback defaults in `src/internal/styling/editor-variables.css`.
At runtime, `useApplyThemeVariables` overrides all of these with the active theme values.

**Variable naming convention** (two namespaces):
- `--thorg-editor-*` -- base editor, headings, links, state, spacing, typography
- `--thorg-transclusion-*` and `--thorg-table-*` -- per-side borders, source pill, terminal marks, table layout

Theme types (`ThemeProperties` in `@thorg/core-data-only`) include per-side `BorderEdge` for tables
and transclusions, `TransclusionSourcePillTheme`, and `TransclusionTerminalMarksTheme`.
Layout defaults live in `EditorThemeDefaults.ts`.

### Key Directories

| Directory | Purpose |
|-----------|---------|
| `src/internal/styling/` | CSS variables and base editor styles |
| `src/internal/plugins/` | Milkdown plugins (wiki-links, transclusion, tables, mermaid) |
| `src/api/` | Public API surface |

### Testing

- **Unit**: Vitest. Test files are collocated with source files.
- **E2E**: Playwright. Tests in `e2e/` verify visual styling per theme (e.g., `craft-table-design.spec.ts`, `craft-transclusion-design.spec.ts`).
