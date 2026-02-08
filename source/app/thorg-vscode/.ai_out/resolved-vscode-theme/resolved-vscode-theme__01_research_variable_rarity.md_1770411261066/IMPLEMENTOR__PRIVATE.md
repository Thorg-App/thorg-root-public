# IMPLEMENTOR PRIVATE: State for Next Iteration

## What Was Done

Phase 01 research completed. All 10 themes fetched and analyzed.

## Data Locations

- **Report**: `doc/ralph/resolved-vscode-theme/research/variable-rarity-report.md`
- **JSON rarity data**: `.tmp/rarity_data.json` (machine-readable, includes all variables with per-theme hits)
- **Per-theme color key files**: `.tmp/{theme_name}_color_keys.txt`
- **Fetch script**: `.tmp/fetch_themes_v2.py` (reusable if themes need re-fetching)
- **Report builder**: `.tmp/build_rarity_report.py` (reusable if report needs regenerating)

## Theme Data Sources

| Theme Key | Source |
|-----------|--------|
| github_theme | Extracted from `src/theme.js` via regex (themes are gitignored) |
| onedark_pro | `Binaryify/OneDark-Pro` master branch, `themes/OneDark-Pro.json` |
| dracula | Pre-existing data in `.tmp/dracula_all_color_keys_raw.txt` |
| atom_one_dark | `akamud/vscode-theme-onedark` master branch, `themes/OneDark.json` |
| night_owl | `sdras/night-owl-vscode-theme` main branch, `themes/Night Owl-color-theme.json` |
| tokyo_night | `enkia/tokyo-night-vscode-theme` master branch (JSONC format) |
| catppuccin | `siriscmv/catppuccin-vscode-theme` fork (pre-compiled mocha) |
| nord | `arcticicestudio/nord-visual-studio-code` develop branch (JSONC format) |
| monokai | `microsoft/vscode` main branch, built-in extension (JSONC format) |
| solarized_dark | `microsoft/vscode` main branch, built-in extension (JSONC format) |

## Caveats

1. GitHub Theme keys are from source code regex extraction, not generated theme files. The source uses template-like patterns so the actual generated theme may have slight differences in keys.
2. Catppuccin data is from a third-party fork that pre-compiled the generated theme. The official repo generates themes dynamically.
3. gh CLI was not authenticated, so all fetching was done via raw.githubusercontent.com curl.
4. The interface variable list was manually transcribed from the task spec. If ResolvedVSCodeTheme interface has changed, the variable list should be refreshed.

## Next Phase Considerations

- The `.tmp/rarity_data.json` file can be consumed directly by the computation layer design phase
- Format: `{ themes: [...], variables: [{category, variable, count, tier, hits: {theme_key: bool}}], gaps: [...], tier_counts: {...} }`
