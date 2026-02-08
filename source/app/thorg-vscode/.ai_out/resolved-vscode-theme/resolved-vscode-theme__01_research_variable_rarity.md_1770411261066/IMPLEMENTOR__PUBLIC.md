# IMPLEMENTOR PUBLIC: Research VSCode Theme Variable Rarity

## Status: COMPLETE

## Summary

Researched the top 10 most popular VSCode themes and analyzed which color keys each theme defines. Cross-referenced against all 283 variables in the `ResolvedVSCodeTheme` interface.

## Key Deliverable

- **Primary report**: `doc/ralph/resolved-vscode-theme/research/variable-rarity-report.md`
- **Raw data (JSON)**: `.tmp/rarity_data.json`
- **Per-theme key files**: `.tmp/{theme_name}_color_keys.txt`

## Themes Analyzed (10 total)

| Theme | Repo | Keys |
|-------|------|------|
| GitHub Theme | primer/github-vscode-theme | 241 |
| One Dark Pro | Binaryify/OneDark-Pro | 143 |
| Dracula Official | dracula/visual-studio-code | 255 |
| Atom One Dark | akamud/vscode-theme-onedark | 74 |
| Night Owl | sdras/night-owl-vscode-theme | 206 |
| Tokyo Night | enkia/tokyo-night-vscode-theme | 353 |
| Catppuccin | catppuccin/vscode | 228 |
| Nord | arcticicestudio/nord-visual-studio-code | 303 |
| Monokai | microsoft/vscode (built-in) | 93 |
| Solarized Dark | microsoft/vscode (built-in) | 92 |

## Rarity Distribution (283 interface variables)

| Tier | Description | Count | % |
|------|-------------|-------|---|
| A | Almost Always (8+/10) | 84 | 29.7% |
| B | Common (5-7/10) | 94 | 33.2% |
| C | Uncommon (2-4/10) | 73 | 25.8% |
| D | Rare (0-1/10) | 32 | 11.3% |

## Key Findings

1. **~30% of variables are Tier A** (near-universal). These are safe to use directly without fallbacks.
2. **~33% are Tier B** (common). Most themes define them, but fallbacks are advisable.
3. **~26% are Tier C** (uncommon). Need computed defaults. Themes rely on VSCode built-in defaults for these.
4. **~11% are Tier D** (rare). Only Dracula defines most of these. Consider whether they're worth including.

## Well-Supported Categories (>70% Tier A)
- Editor Hover Widget, Title Bar, Badge, Scrollbar, Picker Group, Terminal

## Poorly-Supported Categories (>50% Tier D)
- Quick Input, Diff Editor (borders), Settings (input/checkbox/dropdown sub-keys), Inline Chat

## Notable Gap: `editorLineNumber.activeForeground`
Defined by 9/10 themes but NOT in our interface. This should be added.

## Other Notable Gaps (5+ themes)
- `editorInlayHint.foreground` (6/10)
- `editorInlayHint.background` (5/10)
- `tree.indentGuidesStroke` (5/10)

## Decisions Made

1. **GitHub Theme**: themes directory is gitignored (generated at build time). Extracted color keys from source JS (`src/theme.js`) via regex pattern matching. This captures the same keys that would appear in generated themes.
2. **Catppuccin**: themes are generated at build time. Used a pre-compiled version from `siriscmv/catppuccin-vscode-theme` fork.
3. **JSONC handling**: Multiple themes (Tokyo Night, Nord, Monokai, Solarized) use JSONC format with comments and trailing commas. Built a JSONC parser to handle this.

## Implications for Next Phase

The computation layer should:
- Use Tier A variables directly (they are nearly always available)
- Derive Tier B from related Tier A variables when absent
- Compute Tier C from base colors (editor.background, editor.foreground, foreground)
- Consider dropping most Tier D variables or always using computed defaults
- Add `editorLineNumber.activeForeground` to the interface (HIGH priority gap)
