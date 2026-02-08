# Resolved VSCode Theme

## Problem Statement

The current `createVSCodeTheme()` returns `ThemeProperties` populated with CSS variable **strings** like `var(--vscode-editor-background)`. These strings are opaque in JS — we cannot compute derived colors from them, and on theme change, CSS-variable-based properties update automatically while hardcoded values don't, producing a broken half-and-half UI. We need to resolve CSS variables into actual color values at the webview layer.

## Goals

- Capture ~291 resolved VSCode CSS variable values into a typed `ResolvedVSCodeTheme` data structure
- Provide `VSCodeThemeResolver` to read values from `getComputedStyle` at webview startup
- Log the resolved theme as JSON to `Out` for validation
- Document which variables are commonly vs rarely set by popular themes (rarity research)

## Non-Goals (Out of Scope)

- Mapping `ResolvedVSCodeTheme` to `ThemeProperties` (separate future task)
- Derived color computations (lighten, darken, adjust alpha)
- Re-resolution on theme change (`onDidChangeActiveColorTheme` listener)
- Fallback chain logic (`color1 ?? color2 ?? color3`)
- Expanding `ThemeProperties` interface with new design properties

## Solution Overview

Create a `ResolvedVSCodeTheme` interface with ~291 optional properties organized by VSCode theme color categories. A `VSCodeThemeResolver` class with a static `resolveVSCodeTheme()` method reads all CSS variables via `getComputedStyle(document.documentElement)` at webview startup. The resolved data is logged to `Out` as JSON for developer validation. Variable rarity data is researched and documented to inform the future computation layer.

## User-Facing Behavior

- **Behavior: Theme Resolution Logging (developer-facing)**
  - GIVEN the ThorgMainWebview starts up
  - WHEN the webview React tree mounts
  - THEN `VSCodeThemeResolver.resolveVSCodeTheme()` is called
  - AND the resolved theme is logged to `Out` as JSON

No user-visible behavior changes. This is infrastructure only.

## Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| All properties optional | `string \| undefined` | Not all themes set all variables; supports future fallback chains |
| ~291 variables (union of Dracula + popular themes + current usage) | Broad capture | Even rarely-set variables matter for full-fledged themes; computation layer handles missing values |
| Location: `thorg-presentation/src/styling/resolvedVSCodeTheme/` | Presentation layer | tsconfig has `DOM` lib; lives alongside existing `vscodeTheme.ts` |
| Static method on class | `VSCodeThemeResolver.resolveVSCodeTheme()` | Stateless, explicit, webview-only |
| Empty string from getComputedStyle maps to `undefined` | Cleaner optionality | `""` is not a useful value; `undefined` signals "not set" |
| Grouped by VSCode CSS variable prefix | Sub-interfaces per category | Mirrors VSCode theme color documentation; predictable structure |
| Log to Out on startup | JSON via `Val` | Developer validation without UI impact |
| Research phase first | Separate task | Rarity data informs documentation and future fallback design |

## Key Types & Interfaces

### Root Interface

```typescript
interface ResolvedVSCodeTheme {
  readonly base?: ResolvedVSCodeBase;
  readonly editor?: ResolvedVSCodeEditor;
  readonly text?: ResolvedVSCodeText;
  readonly input?: ResolvedVSCodeInput;
  readonly button?: ResolvedVSCodeButton;
  readonly dropdown?: ResolvedVSCodeDropdown;
  readonly list?: ResolvedVSCodeList;
  readonly activityBar?: ResolvedVSCodeActivityBar;
  readonly sideBar?: ResolvedVSCodeSideBar;
  readonly panel?: ResolvedVSCodePanel;
  readonly statusBar?: ResolvedVSCodeStatusBar;
  readonly titleBar?: ResolvedVSCodeTitleBar;
  readonly tab?: ResolvedVSCodeTab;
  readonly menu?: ResolvedVSCodeMenu;
  readonly breadcrumb?: ResolvedVSCodeBreadcrumb;
  readonly badge?: ResolvedVSCodeBadge;
  readonly scrollbar?: ResolvedVSCodeScrollbar;
  readonly progressBar?: ResolvedVSCodeProgressBar;
  readonly minimap?: ResolvedVSCodeMinimap;
  readonly notification?: ResolvedVSCodeNotification;
  readonly quickInput?: ResolvedVSCodeQuickInput;
  readonly pickerGroup?: ResolvedVSCodePickerGroup;
  readonly terminal?: ResolvedVSCodeTerminal;
  readonly diffEditor?: ResolvedVSCodeDiffEditor;
  readonly merge?: ResolvedVSCodeMerge;
  readonly peekView?: ResolvedVSCodePeekView;
  readonly gitDecoration?: ResolvedVSCodeGitDecoration;
  readonly settings?: ResolvedVSCodeSettings;
  readonly debug?: ResolvedVSCodeDebug;
  readonly extensionButton?: ResolvedVSCodeExtensionButton;
  readonly welcomePage?: ResolvedVSCodeWelcomePage;
  readonly walkThrough?: ResolvedVSCodeWalkThrough;
  readonly inlineChat?: ResolvedVSCodeInlineChat;
  readonly font?: ResolvedVSCodeFont;
  readonly tree?: ResolvedVSCodeTree;  // Phase 01 gap addition
}
```

### Sub-Interfaces

All properties are `readonly` and `string | undefined`. The property name maps to the CSS variable suffix after the category prefix. E.g., `editor.background` maps to CSS variable `--vscode-editor-background`.

```typescript
// ── Base (no prefix) ──
interface ResolvedVSCodeBase {
  foreground?: string;             // --vscode-foreground
  errorForeground?: string;        // --vscode-errorForeground
  disabledForeground?: string;     // --vscode-disabledForeground
  focusBorder?: string;            // --vscode-focusBorder
  contrastActiveBorder?: string;   // --vscode-contrastActiveBorder
  contrastBorder?: string;         // --vscode-contrastBorder
  selectionBackground?: string;    // --vscode-selection-background
  widgetShadow?: string;           // --vscode-widget-shadow
}

// ── Editor ──
interface ResolvedVSCodeEditor {
  background?: string;
  foreground?: string;
  selectionBackground?: string;
  selectionForeground?: string;
  selectionHighlightBackground?: string;
  inactiveSelectionBackground?: string;
  findMatchBackground?: string;
  findMatchHighlightBackground?: string;
  findRangeHighlightBackground?: string;
  hoverHighlightBackground?: string;
  lineHighlightBackground?: string;
  lineHighlightBorder?: string;
  rangeHighlightBackground?: string;
  foldBackground?: string;
  wordHighlightBackground?: string;
  wordHighlightStrongBackground?: string;
  snippetTabstopHighlightBackground?: string;
  snippetTabstopHighlightBorder?: string;
  snippetFinalTabstopHighlightBackground?: string;
  snippetFinalTabstopHighlightBorder?: string;
  // Editor sub-components
  cursor?: { foreground?: string };
  lineNumber?: { foreground?: string; activeForeground?: string };  // activeForeground: Phase 01 gap
  whitespace?: { foreground?: string };
  indentGuide?: { background?: string; activeBackground?: string };
  ruler?: { foreground?: string };
  codeLens?: { foreground?: string };
  link?: { activeForeground?: string };
  bracketMatch?: { background?: string; border?: string };
  bracketHighlight?: {
    foreground1?: string; foreground2?: string; foreground3?: string;
    foreground4?: string; foreground5?: string; foreground6?: string;
    unexpectedBracketForeground?: string;
  };
  gutter?: {
    background?: string; addedBackground?: string;
    modifiedBackground?: string; deletedBackground?: string;
  };
  overviewRuler?: {
    border?: string; addedForeground?: string; modifiedForeground?: string;
    deletedForeground?: string; errorForeground?: string; warningForeground?: string;
    infoForeground?: string; findMatchForeground?: string;
    selectionHighlightForeground?: string; wordHighlightForeground?: string;
    wordHighlightStrongForeground?: string; rangeHighlightForeground?: string;
    currentContentForeground?: string; incomingContentForeground?: string;
  };
  error?: { foreground?: string; border?: string };
  warning?: { foreground?: string; border?: string };
  info?: { foreground?: string; border?: string };
  widget?: { background?: string; border?: string };
  suggestWidget?: {
    background?: string; border?: string; foreground?: string;
    highlightForeground?: string; selectedBackground?: string;
  };
  hoverWidget?: { background?: string; border?: string };
  markerNavigation?: { background?: string };
  markerNavigationError?: { background?: string };
  markerNavigationWarning?: { background?: string };
  group?: { background?: string; border?: string; dropBackground?: string };
  groupHeader?: {
    noTabsBackground?: string; tabsBackground?: string; tabsBorder?: string;
  };
  inlayHint?: { foreground?: string; background?: string };  // Phase 01 gap addition
}

// ── Text ──
interface ResolvedVSCodeText {
  link?: { foreground?: string; activeForeground?: string };
  blockQuote?: { background?: string; border?: string };
  codeBlock?: { background?: string };
  preformat?: { foreground?: string; background?: string };
  separator?: { foreground?: string };
}

// ── Input ──
interface ResolvedVSCodeInput {
  background?: string;
  foreground?: string;
  border?: string;
  placeholderForeground?: string;
  option?: { activeBorder?: string };
  validation?: {
    errorBackground?: string; errorBorder?: string; errorForeground?: string;
    warningBackground?: string; warningBorder?: string; warningForeground?: string;
    infoBackground?: string; infoBorder?: string; infoForeground?: string;
  };
}

// ── Button ──
interface ResolvedVSCodeButton {
  background?: string;
  foreground?: string;
  border?: string;
  hoverBackground?: string;
  secondaryBackground?: string;
  secondaryForeground?: string;
  secondaryHoverBackground?: string;
}

// ── Dropdown ──
interface ResolvedVSCodeDropdown {
  background?: string;
  foreground?: string;
  border?: string;
}

// ── List ──
interface ResolvedVSCodeList {
  activeSelectionBackground?: string;
  activeSelectionForeground?: string;
  inactiveSelectionBackground?: string;
  inactiveSelectionForeground?: string;
  focusBackground?: string;
  focusForeground?: string;
  hoverBackground?: string;
  hoverForeground?: string;
  highlightForeground?: string;
  dropBackground?: string;
  errorForeground?: string;
  warningForeground?: string;
  filterWidget?: {
    background?: string; outline?: string; noMatchesOutline?: string;
  };
}

// ── Activity Bar ──
interface ResolvedVSCodeActivityBar {
  background?: string;
  foreground?: string;
  border?: string;
  activeBackground?: string;
  activeBorder?: string;
  inactiveForeground?: string;
  dropBackground?: string;
  badge?: { background?: string; foreground?: string };
}

// ── Side Bar ──
interface ResolvedVSCodeSideBar {
  background?: string;
  foreground?: string;
  border?: string;
  title?: { foreground?: string };
  sectionHeader?: {
    background?: string; foreground?: string; border?: string;
  };
}

// ── Panel ──
interface ResolvedVSCodePanel {
  background?: string;
  border?: string;
  title?: {
    activeForeground?: string; inactiveForeground?: string; activeBorder?: string;
  };
}

// ── Status Bar ──
interface ResolvedVSCodeStatusBar {
  background?: string;
  foreground?: string;
  border?: string;
  debuggingBackground?: string;
  debuggingForeground?: string;
  noFolderBackground?: string;
  noFolderForeground?: string;
  item?: {
    activeBackground?: string; hoverBackground?: string;
    prominentBackground?: string; prominentHoverBackground?: string;
    remoteBackground?: string; remoteForeground?: string;
  };
}

// ── Title Bar ──
interface ResolvedVSCodeTitleBar {
  activeBackground?: string;
  activeForeground?: string;
  inactiveBackground?: string;
  inactiveForeground?: string;
}

// ── Tab ──
interface ResolvedVSCodeTab {
  activeBackground?: string;
  activeForeground?: string;
  activeBorder?: string;
  activeBorderTop?: string;
  inactiveBackground?: string;
  inactiveForeground?: string;
  border?: string;
  unfocusedActiveBorder?: string;
  unfocusedActiveForeground?: string;
  unfocusedInactiveForeground?: string;
}

// ── Menu ──
interface ResolvedVSCodeMenu {
  background?: string;
  foreground?: string;
  selectionBackground?: string;
  selectionForeground?: string;
  separatorBackground?: string;
}

// ── Breadcrumb ──
interface ResolvedVSCodeBreadcrumb {
  foreground?: string;
  background?: string;
  focusForeground?: string;
  activeSelectionForeground?: string;
  picker?: { background?: string };
}

// ── Badge ──
interface ResolvedVSCodeBadge {
  background?: string;
  foreground?: string;
}

// ── Scrollbar ──
interface ResolvedVSCodeScrollbar {
  shadow?: string;
  slider?: {
    background?: string; hoverBackground?: string; activeBackground?: string;
  };
}

// ── Progress Bar ──
interface ResolvedVSCodeProgressBar {
  background?: string;
}

// ── Minimap ──
interface ResolvedVSCodeMinimap {
  background?: string;
  foregroundOpacity?: string;
  slider?: {
    background?: string; hoverBackground?: string; activeBackground?: string;
  };
}

// ── Notification ──
interface ResolvedVSCodeNotification {
  background?: string;
  foreground?: string;
  border?: string;
}

// ── Quick Input ──
interface ResolvedVSCodeQuickInput {
  background?: string;
  foreground?: string;
  list?: { focusBackground?: string; focusForeground?: string };
}

// ── Picker Group ──
interface ResolvedVSCodePickerGroup {
  border?: string;
  foreground?: string;
}

// ── Terminal ──
interface ResolvedVSCodeTerminal {
  background?: string;
  foreground?: string;
  ansiBlack?: string;
  ansiRed?: string;
  ansiGreen?: string;
  ansiYellow?: string;
  ansiBlue?: string;
  ansiMagenta?: string;
  ansiCyan?: string;
  ansiWhite?: string;
  ansiBrightBlack?: string;
  ansiBrightRed?: string;
  ansiBrightGreen?: string;
  ansiBrightYellow?: string;
  ansiBrightBlue?: string;
  ansiBrightMagenta?: string;
  ansiBrightCyan?: string;
  ansiBrightWhite?: string;
}

// ── Diff Editor ──
interface ResolvedVSCodeDiffEditor {
  insertedTextBackground?: string;
  insertedTextBorder?: string;
  removedTextBackground?: string;
  removedTextBorder?: string;
}

// ── Merge ──
interface ResolvedVSCodeMerge {
  border?: string;
  currentContentBackground?: string;
  currentHeaderBackground?: string;
  incomingContentBackground?: string;
  incomingHeaderBackground?: string;
}

// ── Peek View ──
interface ResolvedVSCodePeekView {
  border?: string;
  editor?: {
    background?: string; matchHighlightBackground?: string;
    gutter?: { background?: string };
  };
  result?: {
    background?: string; fileForeground?: string; lineForeground?: string;
    matchHighlightBackground?: string; selectionBackground?: string;
    selectionForeground?: string;
  };
  title?: { background?: string };
  titleLabel?: { foreground?: string };
  titleDescription?: { foreground?: string };
}

// ── Git Decoration ──
interface ResolvedVSCodeGitDecoration {
  modifiedResourceForeground?: string;
  deletedResourceForeground?: string;
  untrackedResourceForeground?: string;
  ignoredResourceForeground?: string;
  conflictingResourceForeground?: string;
}

// ── Settings ──
interface ResolvedVSCodeSettings {
  headerForeground?: string;
  modifiedItemIndicator?: string;
  inactiveSelectedItemBorder?: string;
  checkbox?: { background?: string; foreground?: string; border?: string };
  dropdown?: { background?: string; foreground?: string; border?: string };
  textInput?: { background?: string; foreground?: string; border?: string };
  numberInput?: { background?: string; foreground?: string; border?: string };
}

// ── Debug ──
interface ResolvedVSCodeDebug {
  toolBar?: { background?: string };
  exceptionWidget?: { background?: string; border?: string };
}

// ── Extension Button ──
interface ResolvedVSCodeExtensionButton {
  prominentBackground?: string;
  prominentForeground?: string;
  prominentHoverBackground?: string;
}

// ── Welcome Page ──
interface ResolvedVSCodeWelcomePage {
  buttonBackground?: string;
  buttonHoverBackground?: string;
}

// ── Walk Through ──
interface ResolvedVSCodeWalkThrough {
  embeddedEditorBackground?: string;
}

// ── Inline Chat ──
interface ResolvedVSCodeInlineChat {
  regionHighlight?: string;
}

// ── Tree ── (Phase 01 gap addition)
interface ResolvedVSCodeTree {
  indentGuidesStroke?: string;    // --vscode-tree-indentGuidesStroke
}

// ── Font (from VSCode settings, not theme colors) ──
interface ResolvedVSCodeFont {
  family?: string;              // --vscode-font-family
  editorFontFamily?: string;    // --vscode-editor-font-family
  editorFontSize?: string;      // --vscode-editor-font-size
  editorFontWeight?: string;    // --vscode-editor-font-weight
}
```

## Components / Architecture

```
[Webview DOM]
     |
     | getComputedStyle(document.documentElement)
     v
[VSCodeThemeResolver.resolveVSCodeTheme()]
     |
     | returns
     v
[ResolvedVSCodeTheme]  ──log as JSON──>  [Out]
```

- **VSCodeThemeResolver**: Webview-only. Reads all ~291 CSS variables, maps empty strings to `undefined`, returns typed `ResolvedVSCodeTheme`.
- **ResolvedVSCodeTheme**: Pure data. No behavior. All readonly, all optional.
- Future: `ResolvedVSCodeTheme` feeds into `createVSCodeTheme()` for derived computations.

## Approved Behavior Changes

None - no existing behaviors will be changed. This is purely additive infrastructure.

## Success Criteria

- [x] `ResolvedVSCodeTheme` interface defined with ~291 optional properties across sub-interfaces
- [x] `VSCodeThemeResolver.resolveVSCodeTheme()` resolves all CSS variables from `getComputedStyle`
- [x] Empty/missing CSS values mapped to `undefined`
- [x] Resolved theme logged as JSON to `Out` at webview startup
- [x] Unit tests verify resolver behavior (mocked `getComputedStyle`)
- [x] Rarity research documented: each variable annotated with commonality level
- [x] Barrel exports from `thorg-presentation`
- [x] `./compile.sh` passes
- [x] **INVARIANT**: Existing user-facing behaviors SHALL remain unchanged
- [x] **INVARIANT**: Tests that solidify existing user behavior SHALL NOT be deleted or modified

## Phases Overview

| Phase | Name | Summary |
|-------|------|---------|
| 01 | Research Variable Rarity | Gather and document which CSS variables are commonly vs rarely set by popular themes |
| 02 | Implementation | Create interfaces, resolver, tests, webview integration + logging |

See individual task files in `./tasks/done/` for details.

## Open Questions

- ~~Should `VSCodeThemeResolver` accept a `Document` parameter for testability, or rely on global `document`?~~ **Resolved**: Accepts `doc: Document = document` parameter, defaults to global `document`.

## Callouts

### From Phase 01: Research Variable Rarity

| What | Why Called Out | Why It Was Done |
|------|--------------|-----------------|
| `editorLineNumber.activeForeground` missing from interface | Defined by 9/10 themes (Tier A) but NOT in `ResolvedVSCodeTheme` | **RESOLVED in Phase 02** -- added to `editor.lineNumber.activeForeground` |
| `editorInlayHint.foreground/background` missing | Defined by 5-6/10 themes (Tier B), increasingly important with AI tooling | **RESOLVED in Phase 02** -- added as `editor.inlayHint` sub-object |
| `tree.indentGuidesStroke` missing | Defined by 5/10 themes (Tier B) | **RESOLVED in Phase 02** -- added as `tree.indentGuidesStroke` with new `ResolvedVSCodeTree` interface |
| ~30% Tier D (rare) variables | 32 variables defined by 0-1 themes only — mostly Settings sub-keys | Included in interface for completeness; computation layer should always use computed defaults for these |
| GitHub Theme / Catppuccin use generated themes | Theme JSONs are gitignored — keys extracted from source/forks | Transparent methodology; slight accuracy risk but sufficient for rarity classification |
| Dracula `editorWidgetBorder` key format | Uses legacy flat key instead of `editorWidget.border` — marked as `-` in report | Consistent exact-match methodology; does not affect tier classification |

### From Phase 02: Implementation

- No callouts during 02_implementation.md.
- Implementation APPROVED by reviewer with zero blocking/important issues.
- PARETO analysis: complexity justified by domain (291 CSS variables).
- DRY/SRP: No violations found.
- One minor suggestion from reviewer: `ResolvedVSCodeFont` properties lack rarity tier annotations (font vars were not part of Phase 01 research). Low priority.
