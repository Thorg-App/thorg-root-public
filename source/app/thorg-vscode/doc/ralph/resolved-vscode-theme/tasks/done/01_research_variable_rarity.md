# Phase 01: Research Variable Rarity

## Objective

Research and document which of the ~290 VSCode CSS variables are commonly vs rarely set by popular themes. This data informs the future computation/fallback layer by indicating which variables can be reliably expected and which need fallback chains.

## Prerequisites

- None (first phase)

## Scope

### In Scope

- Research the top 8-10 most popular VSCode themes (by install count)
- For each theme, determine which CSS variables from our `ResolvedVSCodeTheme` interface are defined
- Produce a structured rarity report: each variable annotated with a commonality tier
- Identify any additional commonly-set variables we may have missed

### Out of Scope

- Writing any TypeScript code
- Designing fallback chains (future task)
- Modifying any existing files

## Implementation Guidance

### Themes to Research

Prioritize by install count. Target at minimum:
1. GitHub Theme (~18M installs)
2. One Dark Pro (~12M installs)
3. Dracula Official (~10M installs)
4. Atom One Dark (~7M installs)
5. Night Owl (~2M installs)
6. Tokyo Night (popular)
7. Catppuccin (popular, known for comprehensiveness)
8. Nord (popular)
9. Monokai (built-in baseline)
10. Solarized (built-in baseline)

### Research Method

For each theme:
1. Find the theme's GitHub repo
2. Locate the `colors` section in the theme JSON file
3. Record which of our ~290 target variables are defined
4. Note the total color key count for that theme

### Output Format

Create a file at `doc/ralph/resolved-vscode-theme/research/variable-rarity-report.md` with:

1. **Theme summary table**: Theme name, install count, total color keys defined
2. **Variable rarity table**: Each variable from `ResolvedVSCodeTheme`, annotated with:
   - **Tier A (Almost Always)**: Set by 8+ of 10 themes (>80%)
   - **Tier B (Common)**: Set by 5-7 of 10 themes (50-80%)
   - **Tier C (Uncommon)**: Set by 2-4 of 10 themes (20-50%)
   - **Tier D (Rare)**: Set by 0-1 of 10 themes (<20%)
3. **Gaps found**: Any commonly-set variables we missed that should be added to `ResolvedVSCodeTheme`

### Variable List to Check

All variables from the `ResolvedVSCodeTheme` interface defined in the high-level spec, organized by category. The full interface definitions are in the high-level spec — reference `HIGH_LEVEL_PLAN_CONTENT` for the complete list.

Key categories to check:
- Base (foreground, focusBorder, etc.)
- Editor (background, foreground, selection, find, brackets, gutter, overviewRuler, widget, etc.)
- Text (link, blockQuote, codeBlock, preformat, separator)
- Input + validation (all error/warning/info states)
- List (selection, hover, focus, error, warning)
- Activity Bar, Side Bar, Panel, Status Bar, Title Bar, Tab
- Button, Dropdown, Badge, Scrollbar, Progress Bar
- Menu, Breadcrumb, Notification, Quick Input, Picker Group
- Terminal (ANSI colors)
- Diff Editor, Merge, Peek View
- Git Decoration, Settings, Debug, Extension Button
- Welcome Page, Walk Through, Inline Chat
- Font variables

## Acceptance Criteria

- [ ] Research covers at least 8 popular themes
- [ ] Every variable from `ResolvedVSCodeTheme` has a rarity tier (A/B/C/D)
- [ ] Report is saved to `doc/ralph/resolved-vscode-theme/research/variable-rarity-report.md`
- [ ] Any newly discovered commonly-set variables not in our interface are flagged
- [ ] Theme summary table with install counts and total color key counts

## Notes

- The Dracula theme's full variable list is already available at `.tmp/dracula_all_color_keys_raw.txt` for reference.
- VSCode's official theme color reference: https://code.visualstudio.com/api/references/theme-color
- The conversion from theme color key to CSS variable: `editor.background` -> `--vscode-editor-background` (replace `.` with `-`, prefix `vscode-`)
