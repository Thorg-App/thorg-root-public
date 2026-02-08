/**
 * Resolved VSCode theme interfaces.
 *
 * These interfaces represent actual computed color values extracted from VSCode CSS variables
 * via `getComputedStyle`. All properties are optional (`string | undefined`) because not all
 * themes set all variables.
 *
 * Rarity tiers (from Phase 01 research across 10 popular themes):
 * - Tier A (8-10/10): Almost always set by themes
 * - Tier B (5-7/10): Commonly set
 * - Tier C (2-4/10): Uncommonly set
 * - Tier D (0-1/10): Rarely set
 */

// ── Root Interface ──

export interface ResolvedVSCodeTheme {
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
  readonly tree?: ResolvedVSCodeTree;
}

// ── Base (no CSS prefix -- uses --vscode-<property>) ──

/** Base-level VSCode theme colors (no category prefix). Mixed Tier A/B/D. */
export interface ResolvedVSCodeBase {
  /** Tier B (5/10) */
  readonly foreground?: string;
  /** Tier B (6/10) */
  readonly errorForeground?: string;
  /** Tier D (1/10) */
  readonly disabledForeground?: string;
  /** Tier A (9/10) */
  readonly focusBorder?: string;
  /** Tier D (1/10) */
  readonly contrastActiveBorder?: string;
  /** Tier C (2/10) */
  readonly contrastBorder?: string;
  /** Tier B (7/10) */
  readonly selectionBackground?: string;
  /** Tier B (6/10) */
  readonly widgetShadow?: string;
}

// ── Editor ──

/** Editor theme colors. Mostly Tier A/B. */
export interface ResolvedVSCodeEditor {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier A (10/10) */
  readonly foreground?: string;
  /** Tier A (10/10) */
  readonly selectionBackground?: string;
  /** Tier D (1/10) */
  readonly selectionForeground?: string;
  /** Tier A (9/10) */
  readonly selectionHighlightBackground?: string;
  /** Tier B (6/10) */
  readonly inactiveSelectionBackground?: string;
  /** Tier B (7/10) */
  readonly findMatchBackground?: string;
  /** Tier A (8/10) */
  readonly findMatchHighlightBackground?: string;
  /** Tier B (5/10) */
  readonly findRangeHighlightBackground?: string;
  /** Tier C (3/10) */
  readonly hoverHighlightBackground?: string;
  /** Tier A (10/10) */
  readonly lineHighlightBackground?: string;
  /** Tier C (4/10) */
  readonly lineHighlightBorder?: string;
  /** Tier B (5/10) */
  readonly rangeHighlightBackground?: string;
  /** Tier C (3/10) */
  readonly foldBackground?: string;
  /** Tier A (9/10) */
  readonly wordHighlightBackground?: string;
  /** Tier A (9/10) */
  readonly wordHighlightStrongBackground?: string;
  /** Tier C (2/10) */
  readonly snippetTabstopHighlightBackground?: string;
  /** Tier D (1/10) */
  readonly snippetTabstopHighlightBorder?: string;
  /** Tier D (1/10) */
  readonly snippetFinalTabstopHighlightBackground?: string;
  /** Tier D (1/10) */
  readonly snippetFinalTabstopHighlightBorder?: string;

  // Editor sub-components
  readonly cursor?: {
    /** Tier A (10/10) */
    readonly foreground?: string;
  };
  readonly lineNumber?: {
    /** Tier A (9/10) */
    readonly foreground?: string;
    /** Tier A (9/10) -- Phase 01 HIGH gap addition */
    readonly activeForeground?: string;
  };
  readonly whitespace?: {
    /** Tier A (10/10) */
    readonly foreground?: string;
  };
  readonly indentGuide?: {
    /** Tier A (8/10) */
    readonly background?: string;
    /** Tier A (8/10) */
    readonly activeBackground?: string;
  };
  readonly ruler?: {
    /** Tier B (7/10) */
    readonly foreground?: string;
  };
  readonly codeLens?: {
    /** Tier B (5/10) */
    readonly foreground?: string;
  };
  readonly link?: {
    /** Tier B (5/10) */
    readonly activeForeground?: string;
  };
  readonly bracketMatch?: {
    /** Tier B (6/10) */
    readonly background?: string;
    /** Tier B (6/10) */
    readonly border?: string;
  };
  readonly bracketHighlight?: {
    /** Tier B (6/10) */
    readonly foreground1?: string;
    /** Tier B (6/10) */
    readonly foreground2?: string;
    /** Tier B (6/10) */
    readonly foreground3?: string;
    /** Tier C (4/10) */
    readonly foreground4?: string;
    /** Tier C (4/10) */
    readonly foreground5?: string;
    /** Tier C (4/10) */
    readonly foreground6?: string;
    /** Tier C (4/10) */
    readonly unexpectedBracketForeground?: string;
  };
  readonly gutter?: {
    /** Tier C (3/10) */
    readonly background?: string;
    /** Tier B (7/10) */
    readonly addedBackground?: string;
    /** Tier B (7/10) */
    readonly modifiedBackground?: string;
    /** Tier B (7/10) */
    readonly deletedBackground?: string;
  };
  readonly overviewRuler?: {
    /** Tier B (5/10) */
    readonly border?: string;
    /** Tier C (4/10) */
    readonly addedForeground?: string;
    /** Tier C (4/10) */
    readonly modifiedForeground?: string;
    /** Tier C (4/10) */
    readonly deletedForeground?: string;
    /** Tier C (4/10) */
    readonly errorForeground?: string;
    /** Tier C (4/10) */
    readonly warningForeground?: string;
    /** Tier C (3/10) */
    readonly infoForeground?: string;
    /** Tier C (4/10) */
    readonly findMatchForeground?: string;
    /** Tier C (3/10) */
    readonly selectionHighlightForeground?: string;
    /** Tier C (4/10) */
    readonly wordHighlightForeground?: string;
    /** Tier C (4/10) */
    readonly wordHighlightStrongForeground?: string;
    /** Tier C (3/10) */
    readonly rangeHighlightForeground?: string;
    /** Tier C (3/10) */
    readonly currentContentForeground?: string;
    /** Tier C (3/10) */
    readonly incomingContentForeground?: string;
  };
  readonly error?: {
    /** Tier B (6/10) */
    readonly foreground?: string;
    /** Tier C (3/10) */
    readonly border?: string;
  };
  readonly warning?: {
    /** Tier B (6/10) */
    readonly foreground?: string;
    /** Tier C (3/10) */
    readonly border?: string;
  };
  readonly info?: {
    /** Tier D (1/10) */
    readonly foreground?: string;
    /** Tier D (0/10) */
    readonly border?: string;
  };
  readonly widget?: {
    /** Tier A (10/10) */
    readonly background?: string;
    /** Tier B (5/10) */
    readonly border?: string;
  };
  readonly suggestWidget?: {
    /** Tier A (8/10) */
    readonly background?: string;
    /** Tier A (8/10) */
    readonly border?: string;
    /** Tier C (3/10) */
    readonly foreground?: string;
    /** Tier B (5/10) */
    readonly highlightForeground?: string;
    /** Tier B (7/10) */
    readonly selectedBackground?: string;
  };
  readonly hoverWidget?: {
    /** Tier A (9/10) */
    readonly background?: string;
    /** Tier A (8/10) */
    readonly border?: string;
  };
  readonly markerNavigation?: {
    /** Tier B (6/10) */
    readonly background?: string;
  };
  readonly markerNavigationError?: {
    /** Tier C (4/10) */
    readonly background?: string;
  };
  readonly markerNavigationWarning?: {
    /** Tier C (4/10) */
    readonly background?: string;
  };
  readonly group?: {
    /** Tier B (5/10) */
    readonly background?: string;
    /** Tier A (10/10) */
    readonly border?: string;
    /** Tier B (6/10) */
    readonly dropBackground?: string;
  };
  readonly groupHeader?: {
    /** Tier B (5/10) */
    readonly noTabsBackground?: string;
    /** Tier A (10/10) */
    readonly tabsBackground?: string;
    /** Tier B (6/10) */
    readonly tabsBorder?: string;
  };
  /** Phase 01 MEDIUM gap addition -- Tier B (5-6/10) */
  readonly inlayHint?: {
    /** Tier B (6/10) */
    readonly foreground?: string;
    /** Tier B (5/10) */
    readonly background?: string;
  };
}

// ── Text ──

/** Text-related theme colors. Mostly Tier B/C. */
export interface ResolvedVSCodeText {
  readonly link?: {
    /** Tier B (5/10) */
    readonly foreground?: string;
    /** Tier C (4/10) */
    readonly activeForeground?: string;
  };
  readonly blockQuote?: {
    /** Tier B (5/10) */
    readonly background?: string;
    /** Tier C (3/10) */
    readonly border?: string;
  };
  readonly codeBlock?: {
    /** Tier C (4/10) */
    readonly background?: string;
  };
  readonly preformat?: {
    /** Tier B (5/10) */
    readonly foreground?: string;
    /** Tier D (1/10) */
    readonly background?: string;
  };
  readonly separator?: {
    /** Tier C (3/10) */
    readonly foreground?: string;
  };
}

// ── Input ──

/** Input field theme colors. Mostly Tier A/B. */
export interface ResolvedVSCodeInput {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier A (8/10) */
  readonly foreground?: string;
  /** Tier B (7/10) */
  readonly border?: string;
  /** Tier B (7/10) */
  readonly placeholderForeground?: string;
  readonly option?: {
    /** Tier B (6/10) */
    readonly activeBorder?: string;
  };
  readonly validation?: {
    /** Tier B (7/10) */
    readonly errorBackground?: string;
    /** Tier B (7/10) */
    readonly errorBorder?: string;
    /** Tier C (2/10) */
    readonly errorForeground?: string;
    /** Tier B (7/10) */
    readonly warningBackground?: string;
    /** Tier B (7/10) */
    readonly warningBorder?: string;
    /** Tier C (2/10) */
    readonly warningForeground?: string;
    /** Tier B (7/10) */
    readonly infoBackground?: string;
    /** Tier B (7/10) */
    readonly infoBorder?: string;
    /** Tier C (2/10) */
    readonly infoForeground?: string;
  };
}

// ── Button ──

/** Button theme colors. Mixed Tier A/B/C/D. */
export interface ResolvedVSCodeButton {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier B (7/10) */
  readonly foreground?: string;
  /** Tier D (1/10) */
  readonly border?: string;
  /** Tier B (7/10) */
  readonly hoverBackground?: string;
  /** Tier B (6/10) */
  readonly secondaryBackground?: string;
  /** Tier B (5/10) */
  readonly secondaryForeground?: string;
  /** Tier C (4/10) */
  readonly secondaryHoverBackground?: string;
}

// ── Dropdown ──

/** Dropdown theme colors. Tier A. */
export interface ResolvedVSCodeDropdown {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier B (6/10) */
  readonly foreground?: string;
  /** Tier A (8/10) */
  readonly border?: string;
}

// ── List ──

/** List/tree theme colors. Mostly Tier A. */
export interface ResolvedVSCodeList {
  /** Tier A (10/10) */
  readonly activeSelectionBackground?: string;
  /** Tier A (8/10) */
  readonly activeSelectionForeground?: string;
  /** Tier A (10/10) */
  readonly inactiveSelectionBackground?: string;
  /** Tier A (8/10) */
  readonly inactiveSelectionForeground?: string;
  /** Tier A (8/10) */
  readonly focusBackground?: string;
  /** Tier B (7/10) */
  readonly focusForeground?: string;
  /** Tier A (10/10) */
  readonly hoverBackground?: string;
  /** Tier B (6/10) */
  readonly hoverForeground?: string;
  /** Tier A (10/10) */
  readonly highlightForeground?: string;
  /** Tier B (6/10) */
  readonly dropBackground?: string;
  /** Tier C (4/10) */
  readonly errorForeground?: string;
  /** Tier C (4/10) */
  readonly warningForeground?: string;
  readonly filterWidget?: {
    /** Tier C (3/10) */
    readonly background?: string;
    /** Tier C (3/10) */
    readonly outline?: string;
    /** Tier C (3/10) */
    readonly noMatchesOutline?: string;
  };
}

// ── Activity Bar ──

/** Activity bar theme colors. Mostly Tier A. */
export interface ResolvedVSCodeActivityBar {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier A (9/10) */
  readonly foreground?: string;
  /** Tier B (5/10) */
  readonly border?: string;
  /** Tier C (2/10) */
  readonly activeBackground?: string;
  /** Tier C (4/10) */
  readonly activeBorder?: string;
  /** Tier C (4/10) */
  readonly inactiveForeground?: string;
  /** Tier C (3/10) */
  readonly dropBackground?: string;
  readonly badge?: {
    /** Tier A (8/10) */
    readonly background?: string;
    /** Tier A (8/10) */
    readonly foreground?: string;
  };
}

// ── Side Bar ──

/** Side bar theme colors. Tier A/B. */
export interface ResolvedVSCodeSideBar {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier B (6/10) */
  readonly foreground?: string;
  /** Tier B (6/10) */
  readonly border?: string;
  readonly title?: {
    /** Tier B (7/10) */
    readonly foreground?: string;
  };
  readonly sectionHeader?: {
    /** Tier A (9/10) */
    readonly background?: string;
    /** Tier B (7/10) */
    readonly foreground?: string;
    /** Tier C (4/10) */
    readonly border?: string;
  };
}

// ── Panel ──

/** Panel theme colors. Tier A/B. */
export interface ResolvedVSCodePanel {
  /** Tier B (6/10) */
  readonly background?: string;
  /** Tier A (9/10) */
  readonly border?: string;
  readonly title?: {
    /** Tier B (7/10) */
    readonly activeForeground?: string;
    /** Tier B (7/10) */
    readonly inactiveForeground?: string;
    /** Tier B (7/10) */
    readonly activeBorder?: string;
  };
}

// ── Status Bar ──

/** Status bar theme colors. Mostly Tier A/B. */
export interface ResolvedVSCodeStatusBar {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier A (9/10) */
  readonly foreground?: string;
  /** Tier B (6/10) */
  readonly border?: string;
  /** Tier A (9/10) */
  readonly debuggingBackground?: string;
  /** Tier A (8/10) */
  readonly debuggingForeground?: string;
  /** Tier A (10/10) */
  readonly noFolderBackground?: string;
  /** Tier C (3/10) */
  readonly noFolderForeground?: string;
  readonly item?: {
    /** Tier B (6/10) */
    readonly activeBackground?: string;
    /** Tier B (7/10) */
    readonly hoverBackground?: string;
    /** Tier B (7/10) */
    readonly prominentBackground?: string;
    /** Tier B (6/10) */
    readonly prominentHoverBackground?: string;
    /** Tier B (6/10) */
    readonly remoteBackground?: string;
    /** Tier C (4/10) */
    readonly remoteForeground?: string;
  };
}

// ── Title Bar ──

/** Title bar theme colors. All Tier A. */
export interface ResolvedVSCodeTitleBar {
  /** Tier A (10/10) */
  readonly activeBackground?: string;
  /** Tier A (8/10) */
  readonly activeForeground?: string;
  /** Tier A (8/10) */
  readonly inactiveBackground?: string;
  /** Tier A (8/10) */
  readonly inactiveForeground?: string;
}

// ── Tab ──

/** Tab theme colors. Mostly Tier A/B. */
export interface ResolvedVSCodeTab {
  /** Tier A (9/10) */
  readonly activeBackground?: string;
  /** Tier A (9/10) */
  readonly activeForeground?: string;
  /** Tier B (7/10) */
  readonly activeBorder?: string;
  /** Tier C (3/10) */
  readonly activeBorderTop?: string;
  /** Tier A (10/10) */
  readonly inactiveBackground?: string;
  /** Tier A (8/10) */
  readonly inactiveForeground?: string;
  /** Tier A (10/10) */
  readonly border?: string;
  /** Tier B (6/10) */
  readonly unfocusedActiveBorder?: string;
  /** Tier B (5/10) */
  readonly unfocusedActiveForeground?: string;
  /** Tier B (5/10) */
  readonly unfocusedInactiveForeground?: string;
}

// ── Menu ──

/** Menu theme colors. Mostly Tier C/D. */
export interface ResolvedVSCodeMenu {
  /** Tier C (2/10) */
  readonly background?: string;
  /** Tier C (3/10) */
  readonly foreground?: string;
  /** Tier D (1/10) */
  readonly selectionBackground?: string;
  /** Tier D (1/10) */
  readonly selectionForeground?: string;
  /** Tier C (3/10) */
  readonly separatorBackground?: string;
}

// ── Breadcrumb ──

/** Breadcrumb theme colors. All Tier C. */
export interface ResolvedVSCodeBreadcrumb {
  /** Tier C (4/10) */
  readonly foreground?: string;
  /** Tier C (2/10) */
  readonly background?: string;
  /** Tier C (4/10) */
  readonly focusForeground?: string;
  /** Tier C (4/10) */
  readonly activeSelectionForeground?: string;
  readonly picker?: {
    /** Tier C (4/10) */
    readonly background?: string;
  };
}

// ── Badge ──

/** Badge theme colors. All Tier A. */
export interface ResolvedVSCodeBadge {
  /** Tier A (10/10) */
  readonly background?: string;
  /** Tier A (8/10) */
  readonly foreground?: string;
}

// ── Scrollbar ──

/** Scrollbar theme colors. Mostly Tier A. */
export interface ResolvedVSCodeScrollbar {
  /** Tier B (7/10) */
  readonly shadow?: string;
  readonly slider?: {
    /** Tier A (8/10) */
    readonly background?: string;
    /** Tier A (8/10) */
    readonly hoverBackground?: string;
    /** Tier A (8/10) */
    readonly activeBackground?: string;
  };
}

// ── Progress Bar ──

/** Progress bar theme colors. */
export interface ResolvedVSCodeProgressBar {
  /** Tier B (7/10) */
  readonly background?: string;
}

// ── Minimap ──

/** Minimap theme colors. Mostly Tier C/D. */
export interface ResolvedVSCodeMinimap {
  /** Tier C (2/10) */
  readonly background?: string;
  /** Tier D (0/10) */
  readonly foregroundOpacity?: string;
  readonly slider?: {
    /** Tier C (2/10) */
    readonly background?: string;
    /** Tier C (2/10) */
    readonly hoverBackground?: string;
    /** Tier C (2/10) */
    readonly activeBackground?: string;
  };
}

// ── Notification ──
// Note: CSS variables use plural "notifications" (e.g., --vscode-notifications-background)

/** Notification theme colors. All Tier C. */
export interface ResolvedVSCodeNotification {
  /** Tier C (4/10) */
  readonly background?: string;
  /** Tier C (3/10) */
  readonly foreground?: string;
  /** Tier C (3/10) */
  readonly border?: string;
}

// ── Quick Input ──

/** Quick input theme colors. Mostly Tier D. */
export interface ResolvedVSCodeQuickInput {
  /** Tier D (1/10) */
  readonly background?: string;
  /** Tier D (1/10) */
  readonly foreground?: string;
  readonly list?: {
    /** Tier C (3/10) */
    readonly focusBackground?: string;
    /** Tier D (1/10) */
    readonly focusForeground?: string;
  };
}

// ── Picker Group ──

/** Picker group theme colors. All Tier A. */
export interface ResolvedVSCodePickerGroup {
  /** Tier A (8/10) */
  readonly border?: string;
  /** Tier A (8/10) */
  readonly foreground?: string;
}

// ── Terminal ──

/** Terminal theme colors. ANSI colors are Tier A. */
export interface ResolvedVSCodeTerminal {
  /** Tier B (5/10) */
  readonly background?: string;
  /** Tier B (6/10) */
  readonly foreground?: string;
  /** Tier A (9/10) */
  readonly ansiBlack?: string;
  /** Tier A (9/10) */
  readonly ansiRed?: string;
  /** Tier A (9/10) */
  readonly ansiGreen?: string;
  /** Tier A (9/10) */
  readonly ansiYellow?: string;
  /** Tier A (9/10) */
  readonly ansiBlue?: string;
  /** Tier A (9/10) */
  readonly ansiMagenta?: string;
  /** Tier A (9/10) */
  readonly ansiCyan?: string;
  /** Tier A (9/10) */
  readonly ansiWhite?: string;
  /** Tier A (9/10) */
  readonly ansiBrightBlack?: string;
  /** Tier A (9/10) */
  readonly ansiBrightRed?: string;
  /** Tier A (9/10) */
  readonly ansiBrightGreen?: string;
  /** Tier A (9/10) */
  readonly ansiBrightYellow?: string;
  /** Tier A (9/10) */
  readonly ansiBrightBlue?: string;
  /** Tier A (9/10) */
  readonly ansiBrightMagenta?: string;
  /** Tier A (9/10) */
  readonly ansiBrightCyan?: string;
  /** Tier A (9/10) */
  readonly ansiBrightWhite?: string;
}

// ── Diff Editor ──

/** Diff editor theme colors. Mixed tiers. */
export interface ResolvedVSCodeDiffEditor {
  /** Tier A (9/10) */
  readonly insertedTextBackground?: string;
  /** Tier D (1/10) */
  readonly insertedTextBorder?: string;
  /** Tier B (7/10) */
  readonly removedTextBackground?: string;
  /** Tier D (1/10) */
  readonly removedTextBorder?: string;
}

// ── Merge ──

/** Merge conflict theme colors. All Tier C. */
export interface ResolvedVSCodeMerge {
  /** Tier C (3/10) */
  readonly border?: string;
  /** Tier C (4/10) */
  readonly currentContentBackground?: string;
  /** Tier C (4/10) */
  readonly currentHeaderBackground?: string;
  /** Tier C (4/10) */
  readonly incomingContentBackground?: string;
  /** Tier C (4/10) */
  readonly incomingHeaderBackground?: string;
}

// ── Peek View ──

/** Peek view theme colors. Mostly Tier A/B. */
export interface ResolvedVSCodePeekView {
  /** Tier A (8/10) */
  readonly border?: string;
  readonly editor?: {
    /** Tier A (10/10) */
    readonly background?: string;
    /** Tier A (9/10) */
    readonly matchHighlightBackground?: string;
    readonly gutter?: {
      /** Tier C (2/10) */
      readonly background?: string;
    };
  };
  readonly result?: {
    /** Tier A (10/10) */
    readonly background?: string;
    /** Tier B (5/10) */
    readonly fileForeground?: string;
    /** Tier B (5/10) */
    readonly lineForeground?: string;
    /** Tier B (7/10) */
    readonly matchHighlightBackground?: string;
    /** Tier B (7/10) */
    readonly selectionBackground?: string;
    /** Tier C (4/10) */
    readonly selectionForeground?: string;
  };
  readonly title?: {
    /** Tier A (8/10) */
    readonly background?: string;
  };
  readonly titleLabel?: {
    /** Tier B (5/10) */
    readonly foreground?: string;
  };
  readonly titleDescription?: {
    /** Tier B (5/10) */
    readonly foreground?: string;
  };
}

// ── Git Decoration ──

/** Git decoration theme colors. All Tier B. */
export interface ResolvedVSCodeGitDecoration {
  /** Tier B (6/10) */
  readonly modifiedResourceForeground?: string;
  /** Tier B (6/10) */
  readonly deletedResourceForeground?: string;
  /** Tier B (6/10) */
  readonly untrackedResourceForeground?: string;
  /** Tier B (7/10) */
  readonly ignoredResourceForeground?: string;
  /** Tier B (6/10) */
  readonly conflictingResourceForeground?: string;
}

// ── Settings ──

/** Settings editor theme colors. Mostly Tier D (Dracula-only). */
export interface ResolvedVSCodeSettings {
  /** Tier B (5/10) */
  readonly headerForeground?: string;
  /** Tier C (3/10) */
  readonly modifiedItemIndicator?: string;
  /** Tier D (1/10) */
  readonly inactiveSelectedItemBorder?: string;
  readonly checkbox?: {
    /** Tier D (1/10) */
    readonly background?: string;
    /** Tier D (1/10) */
    readonly foreground?: string;
    /** Tier D (1/10) */
    readonly border?: string;
  };
  readonly dropdown?: {
    /** Tier D (1/10) */
    readonly background?: string;
    /** Tier D (1/10) */
    readonly foreground?: string;
    /** Tier D (1/10) */
    readonly border?: string;
  };
  readonly textInput?: {
    /** Tier D (1/10) */
    readonly background?: string;
    /** Tier D (1/10) */
    readonly foreground?: string;
    /** Tier D (1/10) */
    readonly border?: string;
  };
  readonly numberInput?: {
    /** Tier D (1/10) */
    readonly background?: string;
    /** Tier D (1/10) */
    readonly foreground?: string;
    /** Tier D (1/10) */
    readonly border?: string;
  };
}

// ── Debug ──

/** Debug theme colors. Tier A/B. */
export interface ResolvedVSCodeDebug {
  readonly toolBar?: {
    /** Tier A (9/10) */
    readonly background?: string;
  };
  readonly exceptionWidget?: {
    /** Tier B (6/10) */
    readonly background?: string;
    /** Tier B (6/10) */
    readonly border?: string;
  };
}

// ── Extension Button ──

/** Extension button theme colors. All Tier B. */
export interface ResolvedVSCodeExtensionButton {
  /** Tier B (6/10) */
  readonly prominentBackground?: string;
  /** Tier B (5/10) */
  readonly prominentForeground?: string;
  /** Tier B (6/10) */
  readonly prominentHoverBackground?: string;
}

// ── Welcome Page ──

/** Welcome page theme colors. All Tier B. */
export interface ResolvedVSCodeWelcomePage {
  /** Tier B (5/10) */
  readonly buttonBackground?: string;
  /** Tier B (5/10) */
  readonly buttonHoverBackground?: string;
}

// ── Walk Through ──

/** Walk through theme colors. */
export interface ResolvedVSCodeWalkThrough {
  /** Tier B (6/10) */
  readonly embeddedEditorBackground?: string;
}

// ── Inline Chat ──

/** Inline chat theme colors. */
export interface ResolvedVSCodeInlineChat {
  /** Tier D (1/10) */
  readonly regionHighlight?: string;
}

// ── Font ──

/** Font-related CSS variables (from VSCode settings, not theme colors). */
export interface ResolvedVSCodeFont {
  readonly family?: string;
  readonly editorFontFamily?: string;
  readonly editorFontSize?: string;
  readonly editorFontWeight?: string;
}

// ── Tree ──
// Phase 01 MEDIUM gap addition

/** Tree view theme colors. */
export interface ResolvedVSCodeTree {
  /** Tier B (5/10) */
  readonly indentGuidesStroke?: string;
}
