# VSCode Theme Variable Rarity Report

Research date: 2026-02-06

## 1. Theme Summary

| # | Theme | GitHub Repo | Installs | Color Keys |
|---|-------|-------------|----------|------------|
| 1 | GitHub Theme | `primer/github-vscode-theme` | ~18M | 241 |
| 2 | One Dark Pro | `Binaryify/OneDark-Pro` | ~12M | 143 |
| 3 | Dracula Official | `dracula/visual-studio-code` | ~10M | 255 |
| 4 | Atom One Dark | `akamud/vscode-theme-onedark` | ~7M | 74 |
| 5 | Night Owl | `sdras/night-owl-vscode-theme` | ~2M | 206 |
| 6 | Tokyo Night | `enkia/tokyo-night-vscode-theme` | ~2M | 353 |
| 7 | Catppuccin | `catppuccin/vscode` | ~3M | 228 |
| 8 | Nord | `arcticicestudio/nord-visual-studio-code` | ~2M | 303 |
| 9 | Monokai | `microsoft/vscode (built-in)` | built-in | 93 |
| 10 | Solarized Dark | `microsoft/vscode (built-in)` | built-in | 92 |

**Note on GitHub Theme**: Themes are generated from source code (`src/theme.js`), so color keys were extracted via regex from the source. The actual generated themes may have slightly different keys based on the color palette used.

## 2. Summary Statistics

Total interface variables analyzed: 283

| Tier | Description | Count | % |
|------|-------------|-------|---|
| **A** | Almost Always (8+/10) | 84 | 29.7% |
| **B** | Common (5-7/10) | 94 | 33.2% |
| **C** | Uncommon (2-4/10) | 73 | 25.8% |
| **D** | Rare (0-1/10) | 32 | 11.3% |

## 3. Variable Rarity Table

Legend: Y = theme defines this variable, - = not defined


### Base

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Base | `foreground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Base | `errorForeground` | 6/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | Y |
| Base | `disabledForeground` | 1/10 | **D** | - | - | - | - | - | Y | - | - | - | - |
| Base | `focusBorder` | 9/10 | **A** | - | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Base | `contrastActiveBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Base | `contrastBorder` | 2/10 | **C** | - | - | Y | - | Y | - | - | - | - | - |
| Base | `selection.background` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Base | `widget.shadow` | 6/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | - |

### Editor

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor | `editor.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor | `editor.foreground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor | `editor.selectionBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor | `editor.selectionForeground` | 1/10 | **D** | Y | - | - | - | - | - | - | - | - | - |
| Editor | `editor.selectionHighlightBackground` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Editor | `editor.inactiveSelectionBackground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Editor | `editor.findMatchBackground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor | `editor.findMatchHighlightBackground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Editor | `editor.findRangeHighlightBackground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor | `editor.hoverHighlightBackground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor | `editor.lineHighlightBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor | `editor.lineHighlightBorder` | 4/10 | **C** | Y | - | Y | - | Y | - | - | Y | - | - |
| Editor | `editor.rangeHighlightBackground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor | `editor.foldBackground` | 3/10 | **C** | Y | - | Y | - | - | Y | - | - | - | - |
| Editor | `editor.wordHighlightBackground` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Editor | `editor.wordHighlightStrongBackground` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Editor | `editor.snippetTabstopHighlightBackground` | 2/10 | **C** | - | - | Y | - | - | - | Y | - | - | - |
| Editor | `editor.snippetTabstopHighlightBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Editor | `editor.snippetFinalTabstopHighlightBackground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Editor | `editor.snippetFinalTabstopHighlightBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |

### Editor Sub: Cursor/Lines/Brackets

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Sub: Cursor/Lines/Brackets | `editorCursor.foreground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Sub: Cursor/Lines/Brackets | `editorLineNumber.foreground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Editor Sub: Cursor/Lines/Brackets | `editorWhitespace.foreground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Sub: Cursor/Lines/Brackets | `editorIndentGuide.background` | 8/10 | **A** | Y | - | Y | Y | Y | - | Y | Y | Y | Y |
| Editor Sub: Cursor/Lines/Brackets | `editorIndentGuide.activeBackground` | 8/10 | **A** | Y | - | Y | Y | Y | - | Y | Y | Y | Y |
| Editor Sub: Cursor/Lines/Brackets | `editorRuler.foreground` | 7/10 | **B** | - | Y | Y | Y | Y | Y | Y | Y | - | - |
| Editor Sub: Cursor/Lines/Brackets | `editorCodeLens.foreground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Cursor/Lines/Brackets | `editorLink.activeForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Cursor/Lines/Brackets | `editorBracketMatch.background` | 6/10 | **B** | Y | Y | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Cursor/Lines/Brackets | `editorBracketMatch.border` | 6/10 | **B** | Y | Y | Y | - | - | Y | Y | Y | - | - |

### Editor Sub: Bracket Highlight

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground1` | 6/10 | **B** | Y | Y | Y | - | - | Y | - | Y | - | Y |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground2` | 6/10 | **B** | Y | Y | Y | - | - | Y | - | Y | - | Y |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground3` | 6/10 | **B** | Y | Y | Y | - | - | Y | - | Y | - | Y |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground4` | 4/10 | **C** | Y | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground5` | 4/10 | **C** | Y | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.foreground6` | 4/10 | **C** | Y | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Bracket Highlight | `editorBracketHighlight.unexpectedBracket.foreground` | 4/10 | **C** | Y | - | Y | - | - | Y | - | Y | - | - |

### Editor Sub: Gutter

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Sub: Gutter | `editorGutter.background` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor Sub: Gutter | `editorGutter.addedBackground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Gutter | `editorGutter.modifiedBackground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Gutter | `editorGutter.deletedBackground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |

### Editor Sub: Overview Ruler

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Sub: Overview Ruler | `editorOverviewRuler.border` | 5/10 | **B** | Y | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.addedForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.modifiedForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.deletedForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.errorForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.warningForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.infoForeground` | 3/10 | **C** | - | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.findMatchForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.selectionHighlightForeground` | 3/10 | **C** | - | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.wordHighlightForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.wordHighlightStrongForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.rangeHighlightForeground` | 3/10 | **C** | - | - | Y | - | - | Y | - | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.currentContentForeground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor Sub: Overview Ruler | `editorOverviewRuler.incomingContentForeground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |

### Editor Sub: Errors/Warnings

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Sub: Errors/Warnings | `editorError.foreground` | 6/10 | **B** | - | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Errors/Warnings | `editorError.border` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor Sub: Errors/Warnings | `editorWarning.foreground` | 6/10 | **B** | - | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor Sub: Errors/Warnings | `editorWarning.border` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor Sub: Errors/Warnings | `editorInfo.foreground` | 1/10 | **D** | - | - | - | - | - | Y | - | - | - | - |
| Editor Sub: Errors/Warnings | `editorInfo.border` | 0/10 | **D** | - | - | - | - | - | - | - | - | - | - |

### Editor Widget

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Widget | `editorWidget.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Widget | `editorWidget.border` | 5/10 | **B** | - | - | - | Y | Y | Y | Y | Y | - | - |

### Editor Suggest Widget

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Suggest Widget | `editorSuggestWidget.background` | 8/10 | **A** | - | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Editor Suggest Widget | `editorSuggestWidget.border` | 8/10 | **A** | - | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Editor Suggest Widget | `editorSuggestWidget.foreground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Editor Suggest Widget | `editorSuggestWidget.highlightForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor Suggest Widget | `editorSuggestWidget.selectedBackground` | 7/10 | **B** | - | Y | Y | Y | Y | Y | Y | Y | - | - |

### Editor Hover Widget

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Hover Widget | `editorHoverWidget.background` | 9/10 | **A** | - | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Hover Widget | `editorHoverWidget.border` | 8/10 | **A** | - | Y | Y | Y | Y | Y | Y | Y | Y | - |

### Editor Marker Navigation

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Marker Navigation | `editorMarkerNavigation.background` | 6/10 | **B** | - | Y | Y | - | Y | Y | Y | Y | - | - |
| Editor Marker Navigation | `editorMarkerNavigationError.background` | 4/10 | **C** | - | - | Y | - | Y | - | - | Y | - | Y |
| Editor Marker Navigation | `editorMarkerNavigationWarning.background` | 4/10 | **C** | - | - | Y | - | Y | - | - | Y | - | Y |

### Editor Group

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Editor Group | `editorGroup.background` | 5/10 | **B** | - | Y | Y | Y | - | - | Y | Y | - | - |
| Editor Group | `editorGroup.border` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Group | `editorGroup.dropBackground` | 6/10 | **B** | - | - | Y | - | Y | Y | - | Y | Y | Y |
| Editor Group | `editorGroupHeader.noTabsBackground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Editor Group | `editorGroupHeader.tabsBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Editor Group | `editorGroupHeader.tabsBorder` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |

### Text

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Text | `textLink.foreground` | 5/10 | **B** | Y | Y | - | - | - | Y | Y | Y | - | - |
| Text | `textLink.activeForeground` | 4/10 | **C** | Y | - | - | - | - | Y | Y | Y | - | - |
| Text | `textBlockQuote.background` | 5/10 | **B** | Y | Y | - | - | - | Y | Y | Y | - | - |
| Text | `textBlockQuote.border` | 3/10 | **C** | Y | Y | - | - | - | - | - | Y | - | - |
| Text | `textCodeBlock.background` | 4/10 | **C** | Y | - | - | - | Y | Y | - | Y | - | - |
| Text | `textPreformat.foreground` | 5/10 | **B** | Y | Y | - | - | - | Y | Y | Y | - | - |
| Text | `textPreformat.background` | 1/10 | **D** | Y | - | - | - | - | - | - | - | - | - |
| Text | `textSeparator.foreground` | 3/10 | **C** | Y | - | - | - | - | Y | - | Y | - | - |

### Input

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Input | `input.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Input | `input.foreground` | 8/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | - | Y |
| Input | `input.border` | 7/10 | **B** | Y | - | Y | Y | Y | Y | Y | Y | - | - |
| Input | `input.placeholderForeground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | Y |
| Input | `inputOption.activeBorder` | 6/10 | **B** | - | - | Y | - | Y | - | Y | Y | Y | Y |
| Input | `inputValidation.errorBackground` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.errorBorder` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.errorForeground` | 2/10 | **C** | - | - | Y | - | - | Y | - | - | - | - |
| Input | `inputValidation.warningBackground` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.warningBorder` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.warningForeground` | 2/10 | **C** | - | - | Y | - | - | Y | - | - | - | - |
| Input | `inputValidation.infoBackground` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.infoBorder` | 7/10 | **B** | - | - | Y | - | Y | Y | Y | Y | Y | Y |
| Input | `inputValidation.infoForeground` | 2/10 | **C** | - | - | Y | - | - | Y | - | - | - | - |

### Button

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Button | `button.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Button | `button.foreground` | 7/10 | **B** | Y | - | Y | Y | Y | Y | Y | Y | - | - |
| Button | `button.border` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Button | `button.hoverBackground` | 7/10 | **B** | Y | - | Y | Y | Y | Y | Y | Y | - | - |
| Button | `button.secondaryBackground` | 6/10 | **B** | Y | Y | Y | - | - | Y | Y | Y | - | - |
| Button | `button.secondaryForeground` | 5/10 | **B** | Y | Y | Y | - | - | - | Y | Y | - | - |
| Button | `button.secondaryHoverBackground` | 4/10 | **C** | Y | - | Y | - | - | - | Y | Y | - | - |

### Dropdown

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Dropdown | `dropdown.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Dropdown | `dropdown.foreground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Dropdown | `dropdown.border` | 8/10 | **A** | Y | Y | Y | Y | Y | - | Y | Y | - | Y |

### List

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| List | `list.activeSelectionBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| List | `list.activeSelectionForeground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| List | `list.inactiveSelectionBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| List | `list.inactiveSelectionForeground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| List | `list.focusBackground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| List | `list.focusForeground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| List | `list.hoverBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| List | `list.hoverForeground` | 6/10 | **B** | Y | Y | Y | - | Y | Y | - | Y | - | - |
| List | `list.highlightForeground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| List | `list.dropBackground` | 6/10 | **B** | - | - | Y | - | Y | Y | - | Y | Y | Y |
| List | `list.errorForeground` | 4/10 | **C** | - | - | Y | - | - | Y | Y | Y | - | - |
| List | `list.warningForeground` | 4/10 | **C** | - | Y | Y | - | - | Y | - | Y | - | - |
| List | `listFilterWidget.background` | 3/10 | **C** | - | - | Y | - | - | Y | Y | - | - | - |
| List | `listFilterWidget.outline` | 3/10 | **C** | - | - | Y | - | - | Y | Y | - | - | - |
| List | `listFilterWidget.noMatchesOutline` | 3/10 | **C** | - | - | Y | - | - | Y | Y | - | - | - |

### Activity Bar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Activity Bar | `activityBar.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Activity Bar | `activityBar.foreground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Activity Bar | `activityBar.border` | 5/10 | **B** | Y | - | Y | - | Y | Y | Y | - | - | - |
| Activity Bar | `activityBar.activeBackground` | 2/10 | **C** | - | - | Y | - | - | - | - | Y | - | - |
| Activity Bar | `activityBar.activeBorder` | 4/10 | **C** | Y | - | Y | - | - | - | Y | Y | - | - |
| Activity Bar | `activityBar.inactiveForeground` | 4/10 | **C** | Y | - | Y | - | - | Y | Y | - | - | - |
| Activity Bar | `activityBar.dropBackground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Activity Bar | `activityBarBadge.background` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Activity Bar | `activityBarBadge.foreground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |

### Side Bar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Side Bar | `sideBar.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Side Bar | `sideBar.foreground` | 6/10 | **B** | Y | Y | Y | - | Y | Y | - | Y | - | - |
| Side Bar | `sideBar.border` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Side Bar | `sideBarTitle.foreground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | Y |
| Side Bar | `sideBarSectionHeader.background` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Side Bar | `sideBarSectionHeader.foreground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Side Bar | `sideBarSectionHeader.border` | 4/10 | **C** | Y | - | Y | - | - | Y | Y | - | - | - |

### Panel

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Panel | `panel.background` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Panel | `panel.border` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Panel | `panelTitle.activeForeground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | Y | - |
| Panel | `panelTitle.inactiveForeground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | Y | - |
| Panel | `panelTitle.activeBorder` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | Y | - |

### Status Bar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Status Bar | `statusBar.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Status Bar | `statusBar.foreground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | Y |
| Status Bar | `statusBar.border` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Status Bar | `statusBar.debuggingBackground` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Status Bar | `statusBar.debuggingForeground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Status Bar | `statusBar.noFolderBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Status Bar | `statusBar.noFolderForeground` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Status Bar | `statusBarItem.activeBackground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Status Bar | `statusBarItem.hoverBackground` | 7/10 | **B** | Y | - | Y | Y | Y | Y | Y | Y | - | - |
| Status Bar | `statusBarItem.prominentBackground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | Y |
| Status Bar | `statusBarItem.prominentHoverBackground` | 6/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | Y |
| Status Bar | `statusBarItem.remoteBackground` | 6/10 | **B** | Y | Y | Y | - | - | - | Y | - | Y | Y |
| Status Bar | `statusBarItem.remoteForeground` | 4/10 | **C** | Y | Y | Y | - | - | - | Y | - | - | - |

### Title Bar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Title Bar | `titleBar.activeBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Title Bar | `titleBar.activeForeground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Title Bar | `titleBar.inactiveBackground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Title Bar | `titleBar.inactiveForeground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |

### Tab

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Tab | `tab.activeBackground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | Y |
| Tab | `tab.activeForeground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | Y |
| Tab | `tab.activeBorder` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Tab | `tab.activeBorderTop` | 3/10 | **C** | Y | - | Y | - | - | - | - | Y | - | - |
| Tab | `tab.inactiveBackground` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Tab | `tab.inactiveForeground` | 8/10 | **A** | Y | - | Y | - | Y | Y | Y | Y | Y | Y |
| Tab | `tab.border` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Tab | `tab.unfocusedActiveBorder` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Tab | `tab.unfocusedActiveForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Tab | `tab.unfocusedInactiveForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |

### Menu

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Menu | `menu.background` | 2/10 | **C** | - | - | - | - | - | Y | - | - | Y | - |
| Menu | `menu.foreground` | 3/10 | **C** | - | Y | - | - | - | Y | - | - | Y | - |
| Menu | `menu.selectionBackground` | 1/10 | **D** | - | - | - | - | - | Y | - | - | - | - |
| Menu | `menu.selectionForeground` | 1/10 | **D** | - | - | - | - | - | Y | - | - | - | - |
| Menu | `menu.separatorBackground` | 3/10 | **C** | - | Y | Y | - | - | Y | - | - | - | - |

### Breadcrumb

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breadcrumb | `breadcrumb.foreground` | 4/10 | **C** | Y | - | Y | - | Y | Y | - | - | - | - |
| Breadcrumb | `breadcrumb.background` | 2/10 | **C** | - | - | Y | - | - | Y | - | - | - | - |
| Breadcrumb | `breadcrumb.focusForeground` | 4/10 | **C** | Y | - | Y | - | Y | Y | - | - | - | - |
| Breadcrumb | `breadcrumb.activeSelectionForeground` | 4/10 | **C** | Y | - | Y | - | Y | Y | - | - | - | - |
| Breadcrumb | `breadcrumbPicker.background` | 4/10 | **C** | Y | - | Y | - | Y | Y | - | - | - | - |

### Badge

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Badge | `badge.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Badge | `badge.foreground` | 8/10 | **A** | Y | - | Y | Y | Y | Y | Y | Y | Y | - |

### Scrollbar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Scrollbar | `scrollbar.shadow` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Scrollbar | `scrollbarSlider.background` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Scrollbar | `scrollbarSlider.hoverBackground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |
| Scrollbar | `scrollbarSlider.activeBackground` | 8/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | - | - |

### Progress Bar

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Progress Bar | `progressBar.background` | 7/10 | **B** | Y | - | Y | - | - | Y | Y | Y | Y | Y |

### Minimap

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Minimap | `minimap.background` | 2/10 | **C** | - | - | - | - | - | - | Y | Y | - | - |
| Minimap | `minimap.foregroundOpacity` | 0/10 | **D** | - | - | - | - | - | - | - | - | - | - |
| Minimap | `minimapSlider.background` | 2/10 | **C** | Y | - | - | - | - | - | - | Y | - | - |
| Minimap | `minimapSlider.hoverBackground` | 2/10 | **C** | Y | - | - | - | - | - | - | Y | - | - |
| Minimap | `minimapSlider.activeBackground` | 2/10 | **C** | Y | - | - | - | - | - | - | Y | - | - |

### Notification

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Notification | `notifications.background` | 4/10 | **C** | Y | - | - | - | Y | Y | - | Y | - | - |
| Notification | `notifications.foreground` | 3/10 | **C** | Y | - | - | - | Y | - | - | Y | - | - |
| Notification | `notifications.border` | 3/10 | **C** | Y | - | - | - | Y | - | - | Y | - | - |

### Quick Input

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Quick Input | `quickInput.background` | 1/10 | **D** | Y | - | - | - | - | - | - | - | - | - |
| Quick Input | `quickInput.foreground` | 1/10 | **D** | Y | - | - | - | - | - | - | - | - | - |
| Quick Input | `quickInputList.focusBackground` | 3/10 | **C** | - | - | - | - | - | - | - | Y | Y | Y |
| Quick Input | `quickInputList.focusForeground` | 1/10 | **D** | - | - | - | - | - | - | - | Y | - | - |

### Picker Group

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Picker Group | `pickerGroup.border` | 8/10 | **A** | Y | - | Y | Y | Y | Y | Y | Y | - | Y |
| Picker Group | `pickerGroup.foreground` | 8/10 | **A** | Y | - | Y | - | Y | Y | Y | Y | Y | Y |

### Terminal

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Terminal | `terminal.background` | 5/10 | **B** | - | Y | Y | - | - | Y | Y | Y | - | - |
| Terminal | `terminal.foreground` | 6/10 | **B** | Y | Y | Y | - | - | Y | Y | Y | - | - |
| Terminal | `terminal.ansiBlack` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiRed` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiGreen` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiYellow` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBlue` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiMagenta` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiCyan` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiWhite` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightBlack` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightRed` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightGreen` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightYellow` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightBlue` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightMagenta` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightCyan` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Terminal | `terminal.ansiBrightWhite` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |

### Diff Editor

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Diff Editor | `diffEditor.insertedTextBackground` | 9/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | - |
| Diff Editor | `diffEditor.insertedTextBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Diff Editor | `diffEditor.removedTextBackground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | Y | - |
| Diff Editor | `diffEditor.removedTextBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |

### Merge

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Merge | `merge.border` | 3/10 | **C** | - | - | Y | - | Y | - | - | Y | - | - |
| Merge | `merge.currentContentBackground` | 4/10 | **C** | - | - | Y | - | Y | Y | - | Y | - | - |
| Merge | `merge.currentHeaderBackground` | 4/10 | **C** | - | - | Y | - | Y | Y | - | Y | - | - |
| Merge | `merge.incomingContentBackground` | 4/10 | **C** | - | - | Y | - | Y | Y | - | Y | - | - |
| Merge | `merge.incomingHeaderBackground` | 4/10 | **C** | - | - | Y | - | Y | Y | - | Y | - | - |

### Peek View

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Peek View | `peekView.border` | 8/10 | **A** | - | - | Y | Y | Y | Y | Y | Y | Y | Y |
| Peek View | `peekViewEditor.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Peek View | `peekViewEditor.matchHighlightBackground` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Peek View | `peekViewEditorGutter.background` | 2/10 | **C** | - | - | Y | - | - | - | - | Y | - | - |
| Peek View | `peekViewResult.background` | 10/10 | **A** | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| Peek View | `peekViewResult.fileForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Peek View | `peekViewResult.lineForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Peek View | `peekViewResult.matchHighlightBackground` | 7/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | Y | - |
| Peek View | `peekViewResult.selectionBackground` | 7/10 | **B** | - | - | Y | Y | Y | Y | Y | Y | Y | - |
| Peek View | `peekViewResult.selectionForeground` | 4/10 | **C** | - | - | Y | - | Y | Y | - | Y | - | - |
| Peek View | `peekViewTitle.background` | 8/10 | **A** | - | - | Y | Y | Y | Y | Y | Y | Y | Y |
| Peek View | `peekViewTitleLabel.foreground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Peek View | `peekViewTitleDescription.foreground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |

### Git Decoration

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Git Decoration | `gitDecoration.modifiedResourceForeground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Git Decoration | `gitDecoration.deletedResourceForeground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Git Decoration | `gitDecoration.untrackedResourceForeground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |
| Git Decoration | `gitDecoration.ignoredResourceForeground` | 7/10 | **B** | Y | Y | Y | - | Y | Y | Y | Y | - | - |
| Git Decoration | `gitDecoration.conflictingResourceForeground` | 6/10 | **B** | Y | - | Y | - | Y | Y | Y | Y | - | - |

### Settings

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Settings | `settings.headerForeground` | 5/10 | **B** | Y | Y | Y | - | - | Y | Y | - | - | - |
| Settings | `settings.modifiedItemIndicator` | 3/10 | **C** | Y | - | Y | - | - | - | Y | - | - | - |
| Settings | `settings.inactiveSelectedItemBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.checkboxBackground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.checkboxForeground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.checkboxBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.dropdownBackground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.dropdownForeground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.dropdownBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.textInputBackground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.textInputForeground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.textInputBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.numberInputBackground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.numberInputForeground` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |
| Settings | `settings.numberInputBorder` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |

### Debug

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Debug | `debugToolBar.background` | 9/10 | **A** | Y | Y | Y | - | Y | Y | Y | Y | Y | Y |
| Debug | `debugExceptionWidget.background` | 6/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | Y |
| Debug | `debugExceptionWidget.border` | 6/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | Y |

### Extension Button

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Extension Button | `extensionButton.prominentBackground` | 6/10 | **B** | - | - | Y | Y | Y | Y | Y | Y | - | - |
| Extension Button | `extensionButton.prominentForeground` | 5/10 | **B** | - | - | Y | - | Y | Y | Y | Y | - | - |
| Extension Button | `extensionButton.prominentHoverBackground` | 6/10 | **B** | - | - | Y | Y | Y | Y | Y | Y | - | - |

### Welcome Page

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Welcome Page | `welcomePage.buttonBackground` | 5/10 | **B** | Y | - | Y | - | Y | - | Y | Y | - | - |
| Welcome Page | `welcomePage.buttonHoverBackground` | 5/10 | **B** | Y | Y | Y | - | Y | - | - | Y | - | - |

### Walk Through

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Walk Through | `walkThrough.embeddedEditorBackground` | 6/10 | **B** | - | Y | Y | - | Y | Y | Y | Y | - | - |

### Inline Chat

| Category | Variable | Count | Tier | GitHub | ODP | Dracula | AtomOD | NOwl | Tokyo | Catppn | Nord | Monokai | Solar |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Inline Chat | `inlineChat.regionHighlight` | 1/10 | **D** | - | - | Y | - | - | - | - | - | - | - |

## 4. Gaps Found

Variables defined by 3+ themes that are NOT in our `ResolvedVSCodeTheme` interface.
These are candidates for addition to the interface.

| Variable | Themes Defining It | Tier | Priority |
|----------|-------------------|------|----------|
| `editorLineNumber.activeForeground` | 9/10 | **A** | HIGH |
| `editorInlayHint.foreground` | 6/10 | **B** | MEDIUM |
| `editorInlayHint.background` | 5/10 | **B** | MEDIUM |
| `tree.indentGuidesStroke` | 5/10 | **B** | MEDIUM |
| `debugConsoleInputIcon.foreground` | 4/10 | **C** | LOW |
| `descriptionForeground` | 4/10 | **C** | LOW |
| `minimap.selectionHighlight` | 4/10 | **C** | LOW |
| `minimapGutter.addedBackground` | 4/10 | **C** | LOW |
| `minimapGutter.deletedBackground` | 4/10 | **C** | LOW |
| `minimapGutter.modifiedBackground` | 4/10 | **C** | LOW |
| `tab.lastPinnedBorder` | 4/10 | **C** | LOW |
| `titleBar.border` | 4/10 | **C** | LOW |
| `debugConsole.errorForeground` | 3/10 | **C** | LOW |
| `debugConsole.infoForeground` | 3/10 | **C** | LOW |
| `debugConsole.sourceForeground` | 3/10 | **C** | LOW |
| `debugConsole.warningForeground` | 3/10 | **C** | LOW |
| `debugIcon.breakpointForeground` | 3/10 | **C** | LOW |
| `dropdown.listBackground` | 3/10 | **C** | LOW |
| `editor.findMatchBorder` | 3/10 | **C** | LOW |
| `editor.focusedStackFrameHighlightBackground` | 3/10 | **C** | LOW |
| `editor.stackFrameHighlightBackground` | 3/10 | **C** | LOW |
| `editor.wordHighlightBorder` | 3/10 | **C** | LOW |
| `editor.wordHighlightStrongBorder` | 3/10 | **C** | LOW |
| `gitDecoration.submoduleResourceForeground` | 3/10 | **C** | LOW |
| `icon.foreground` | 3/10 | **C** | LOW |
| `inputOption.activeBackground` | 3/10 | **C** | LOW |
| `inputOption.activeForeground` | 3/10 | **C** | LOW |
| `keybindingLabel.foreground` | 3/10 | **C** | LOW |
| `list.invalidItemForeground` | 3/10 | **C** | LOW |
| `notificationCenterHeader.background` | 3/10 | **C** | LOW |
| `notificationLink.foreground` | 3/10 | **C** | LOW |
| `tab.hoverBackground` | 3/10 | **C** | LOW |
| `tab.unfocusedHoverBackground` | 3/10 | **C** | LOW |
| `terminal.selectionBackground` | 3/10 | **C** | LOW |

## 5. Tier Distribution by Category

| Category | Total Vars | Tier A | Tier B | Tier C | Tier D |
|----------|-----------|--------|--------|--------|--------|
| Base | 8 | 1 | 4 | 1 | 2 |
| Editor | 20 | 8 | 4 | 4 | 4 |
| Editor Sub: Cursor/Lines/Brackets | 10 | 5 | 5 | 0 | 0 |
| Editor Sub: Bracket Highlight | 7 | 0 | 3 | 4 | 0 |
| Editor Sub: Gutter | 4 | 0 | 3 | 1 | 0 |
| Editor Sub: Overview Ruler | 14 | 0 | 1 | 13 | 0 |
| Editor Sub: Errors/Warnings | 6 | 0 | 2 | 2 | 2 |
| Editor Widget | 2 | 1 | 1 | 0 | 0 |
| Editor Suggest Widget | 5 | 2 | 2 | 1 | 0 |
| Editor Hover Widget | 2 | 2 | 0 | 0 | 0 |
| Editor Marker Navigation | 3 | 0 | 1 | 2 | 0 |
| Editor Group | 6 | 2 | 4 | 0 | 0 |
| Text | 8 | 0 | 3 | 4 | 1 |
| Input | 14 | 2 | 9 | 3 | 0 |
| Button | 7 | 1 | 4 | 1 | 1 |
| Dropdown | 3 | 2 | 1 | 0 | 0 |
| List | 15 | 7 | 3 | 5 | 0 |
| Activity Bar | 9 | 4 | 1 | 4 | 0 |
| Side Bar | 7 | 2 | 4 | 1 | 0 |
| Panel | 5 | 1 | 4 | 0 | 0 |
| Status Bar | 13 | 5 | 6 | 2 | 0 |
| Title Bar | 4 | 4 | 0 | 0 | 0 |
| Tab | 10 | 5 | 4 | 1 | 0 |
| Menu | 5 | 0 | 0 | 3 | 2 |
| Breadcrumb | 5 | 0 | 0 | 5 | 0 |
| Badge | 2 | 2 | 0 | 0 | 0 |
| Scrollbar | 4 | 3 | 1 | 0 | 0 |
| Progress Bar | 1 | 0 | 1 | 0 | 0 |
| Minimap | 5 | 0 | 0 | 4 | 1 |
| Notification | 3 | 0 | 0 | 3 | 0 |
| Quick Input | 4 | 0 | 0 | 1 | 3 |
| Picker Group | 2 | 2 | 0 | 0 | 0 |
| Terminal | 18 | 16 | 2 | 0 | 0 |
| Diff Editor | 4 | 1 | 1 | 0 | 2 |
| Merge | 5 | 0 | 0 | 5 | 0 |
| Peek View | 13 | 5 | 6 | 2 | 0 |
| Git Decoration | 5 | 0 | 5 | 0 | 0 |
| Settings | 15 | 0 | 1 | 1 | 13 |
| Debug | 3 | 1 | 2 | 0 | 0 |
| Extension Button | 3 | 0 | 3 | 0 | 0 |
| Welcome Page | 2 | 0 | 2 | 0 | 0 |
| Walk Through | 1 | 0 | 1 | 0 | 0 |
| Inline Chat | 1 | 0 | 0 | 0 | 1 |

## 6. Recommendations for Default Value Strategy

Based on the rarity analysis:

- **Tier A variables** (defined by 8+ themes): These are safe to use directly. Almost all themes provide them.
- **Tier B variables** (defined by 5-7 themes): These need fallback values. Derive from related Tier A variables when possible.
- **Tier C variables** (defined by 2-4 themes): These definitely need computed defaults. Many themes omit them, relying on VSCode defaults.
- **Tier D variables** (defined by 0-1 themes): Consider whether these are worth including. If included, they must always have computed defaults.

### Key Observations

**Well-supported categories** (>70% Tier A):
- Editor Hover Widget
- Title Bar
- Badge
- Scrollbar
- Picker Group
- Terminal

**Poorly-supported categories** (>50% Tier D):
- Quick Input
- Diff Editor
- Settings
- Inline Chat
