/**
 * Single source of truth mapping between `ResolvedVSCodeTheme` interface dot-paths
 * and their corresponding VSCode CSS variable names.
 *
 * CSS variable naming conventions:
 * - Base properties: `--vscode-<property>` (e.g., `--vscode-foreground`)
 * - Category properties: `--vscode-<category>-<property>` (e.g., `--vscode-editor-background`)
 * - Sub-component properties: `--vscode-<categoryCamelCase>-<property>` (e.g., `--vscode-editorCursor-foreground`)
 * - Notification uses plural: `--vscode-notifications-<property>`
 *
 * This map is NOT exported from the barrel -- it is an implementation detail of VSCodeThemeResolver.
 */
export const VSCODE_CSS_VARIABLE_MAP: Record<string, string> = {
  // ── Base ──
  'base.foreground': '--vscode-foreground',
  'base.errorForeground': '--vscode-errorForeground',
  'base.disabledForeground': '--vscode-disabledForeground',
  'base.focusBorder': '--vscode-focusBorder',
  'base.contrastActiveBorder': '--vscode-contrastActiveBorder',
  'base.contrastBorder': '--vscode-contrastBorder',
  'base.selectionBackground': '--vscode-selection-background',
  'base.widgetShadow': '--vscode-widget-shadow',

  // ── Editor ──
  'editor.background': '--vscode-editor-background',
  'editor.foreground': '--vscode-editor-foreground',
  'editor.selectionBackground': '--vscode-editor-selectionBackground',
  'editor.selectionForeground': '--vscode-editor-selectionForeground',
  'editor.selectionHighlightBackground': '--vscode-editor-selectionHighlightBackground',
  'editor.inactiveSelectionBackground': '--vscode-editor-inactiveSelectionBackground',
  'editor.findMatchBackground': '--vscode-editor-findMatchBackground',
  'editor.findMatchHighlightBackground': '--vscode-editor-findMatchHighlightBackground',
  'editor.findRangeHighlightBackground': '--vscode-editor-findRangeHighlightBackground',
  'editor.hoverHighlightBackground': '--vscode-editor-hoverHighlightBackground',
  'editor.lineHighlightBackground': '--vscode-editor-lineHighlightBackground',
  'editor.lineHighlightBorder': '--vscode-editor-lineHighlightBorder',
  'editor.rangeHighlightBackground': '--vscode-editor-rangeHighlightBackground',
  'editor.foldBackground': '--vscode-editor-foldBackground',
  'editor.wordHighlightBackground': '--vscode-editor-wordHighlightBackground',
  'editor.wordHighlightStrongBackground': '--vscode-editor-wordHighlightStrongBackground',
  'editor.snippetTabstopHighlightBackground': '--vscode-editor-snippetTabstopHighlightBackground',
  'editor.snippetTabstopHighlightBorder': '--vscode-editor-snippetTabstopHighlightBorder',
  'editor.snippetFinalTabstopHighlightBackground': '--vscode-editor-snippetFinalTabstopHighlightBackground',
  'editor.snippetFinalTabstopHighlightBorder': '--vscode-editor-snippetFinalTabstopHighlightBorder',

  // ── Editor Sub: Cursor/Lines/Brackets ──
  'editor.cursor.foreground': '--vscode-editorCursor-foreground',
  'editor.lineNumber.foreground': '--vscode-editorLineNumber-foreground',
  'editor.lineNumber.activeForeground': '--vscode-editorLineNumber-activeForeground',
  'editor.whitespace.foreground': '--vscode-editorWhitespace-foreground',
  'editor.indentGuide.background': '--vscode-editorIndentGuide-background',
  'editor.indentGuide.activeBackground': '--vscode-editorIndentGuide-activeBackground',
  'editor.ruler.foreground': '--vscode-editorRuler-foreground',
  'editor.codeLens.foreground': '--vscode-editorCodeLens-foreground',
  'editor.link.activeForeground': '--vscode-editorLink-activeForeground',
  'editor.bracketMatch.background': '--vscode-editorBracketMatch-background',
  'editor.bracketMatch.border': '--vscode-editorBracketMatch-border',

  // ── Editor Sub: Bracket Highlight ──
  'editor.bracketHighlight.foreground1': '--vscode-editorBracketHighlight-foreground1',
  'editor.bracketHighlight.foreground2': '--vscode-editorBracketHighlight-foreground2',
  'editor.bracketHighlight.foreground3': '--vscode-editorBracketHighlight-foreground3',
  'editor.bracketHighlight.foreground4': '--vscode-editorBracketHighlight-foreground4',
  'editor.bracketHighlight.foreground5': '--vscode-editorBracketHighlight-foreground5',
  'editor.bracketHighlight.foreground6': '--vscode-editorBracketHighlight-foreground6',
  'editor.bracketHighlight.unexpectedBracketForeground': '--vscode-editorBracketHighlight-unexpectedBracketForeground',

  // ── Editor Sub: Gutter ──
  'editor.gutter.background': '--vscode-editorGutter-background',
  'editor.gutter.addedBackground': '--vscode-editorGutter-addedBackground',
  'editor.gutter.modifiedBackground': '--vscode-editorGutter-modifiedBackground',
  'editor.gutter.deletedBackground': '--vscode-editorGutter-deletedBackground',

  // ── Editor Sub: Overview Ruler ──
  'editor.overviewRuler.border': '--vscode-editorOverviewRuler-border',
  'editor.overviewRuler.addedForeground': '--vscode-editorOverviewRuler-addedForeground',
  'editor.overviewRuler.modifiedForeground': '--vscode-editorOverviewRuler-modifiedForeground',
  'editor.overviewRuler.deletedForeground': '--vscode-editorOverviewRuler-deletedForeground',
  'editor.overviewRuler.errorForeground': '--vscode-editorOverviewRuler-errorForeground',
  'editor.overviewRuler.warningForeground': '--vscode-editorOverviewRuler-warningForeground',
  'editor.overviewRuler.infoForeground': '--vscode-editorOverviewRuler-infoForeground',
  'editor.overviewRuler.findMatchForeground': '--vscode-editorOverviewRuler-findMatchForeground',
  'editor.overviewRuler.selectionHighlightForeground': '--vscode-editorOverviewRuler-selectionHighlightForeground',
  'editor.overviewRuler.wordHighlightForeground': '--vscode-editorOverviewRuler-wordHighlightForeground',
  'editor.overviewRuler.wordHighlightStrongForeground': '--vscode-editorOverviewRuler-wordHighlightStrongForeground',
  'editor.overviewRuler.rangeHighlightForeground': '--vscode-editorOverviewRuler-rangeHighlightForeground',
  'editor.overviewRuler.currentContentForeground': '--vscode-editorOverviewRuler-currentContentForeground',
  'editor.overviewRuler.incomingContentForeground': '--vscode-editorOverviewRuler-incomingContentForeground',

  // ── Editor Sub: Errors/Warnings ──
  'editor.error.foreground': '--vscode-editorError-foreground',
  'editor.error.border': '--vscode-editorError-border',
  'editor.warning.foreground': '--vscode-editorWarning-foreground',
  'editor.warning.border': '--vscode-editorWarning-border',
  'editor.info.foreground': '--vscode-editorInfo-foreground',
  'editor.info.border': '--vscode-editorInfo-border',

  // ── Editor Widget ──
  'editor.widget.background': '--vscode-editorWidget-background',
  'editor.widget.border': '--vscode-editorWidget-border',

  // ── Editor Suggest Widget ──
  'editor.suggestWidget.background': '--vscode-editorSuggestWidget-background',
  'editor.suggestWidget.border': '--vscode-editorSuggestWidget-border',
  'editor.suggestWidget.foreground': '--vscode-editorSuggestWidget-foreground',
  'editor.suggestWidget.highlightForeground': '--vscode-editorSuggestWidget-highlightForeground',
  'editor.suggestWidget.selectedBackground': '--vscode-editorSuggestWidget-selectedBackground',

  // ── Editor Hover Widget ──
  'editor.hoverWidget.background': '--vscode-editorHoverWidget-background',
  'editor.hoverWidget.border': '--vscode-editorHoverWidget-border',

  // ── Editor Marker Navigation ──
  'editor.markerNavigation.background': '--vscode-editorMarkerNavigation-background',
  'editor.markerNavigationError.background': '--vscode-editorMarkerNavigationError-background',
  'editor.markerNavigationWarning.background': '--vscode-editorMarkerNavigationWarning-background',

  // ── Editor Group ──
  'editor.group.background': '--vscode-editorGroup-background',
  'editor.group.border': '--vscode-editorGroup-border',
  'editor.group.dropBackground': '--vscode-editorGroup-dropBackground',
  'editor.groupHeader.noTabsBackground': '--vscode-editorGroupHeader-noTabsBackground',
  'editor.groupHeader.tabsBackground': '--vscode-editorGroupHeader-tabsBackground',
  'editor.groupHeader.tabsBorder': '--vscode-editorGroupHeader-tabsBorder',

  // ── Editor Inlay Hint (Phase 01 MEDIUM gap) ──
  'editor.inlayHint.foreground': '--vscode-editorInlayHint-foreground',
  'editor.inlayHint.background': '--vscode-editorInlayHint-background',

  // ── Text ──
  'text.link.foreground': '--vscode-textLink-foreground',
  'text.link.activeForeground': '--vscode-textLink-activeForeground',
  'text.blockQuote.background': '--vscode-textBlockQuote-background',
  'text.blockQuote.border': '--vscode-textBlockQuote-border',
  'text.codeBlock.background': '--vscode-textCodeBlock-background',
  'text.preformat.foreground': '--vscode-textPreformat-foreground',
  'text.preformat.background': '--vscode-textPreformat-background',
  'text.separator.foreground': '--vscode-textSeparator-foreground',

  // ── Input ──
  'input.background': '--vscode-input-background',
  'input.foreground': '--vscode-input-foreground',
  'input.border': '--vscode-input-border',
  'input.placeholderForeground': '--vscode-input-placeholderForeground',
  'input.option.activeBorder': '--vscode-inputOption-activeBorder',
  'input.validation.errorBackground': '--vscode-inputValidation-errorBackground',
  'input.validation.errorBorder': '--vscode-inputValidation-errorBorder',
  'input.validation.errorForeground': '--vscode-inputValidation-errorForeground',
  'input.validation.warningBackground': '--vscode-inputValidation-warningBackground',
  'input.validation.warningBorder': '--vscode-inputValidation-warningBorder',
  'input.validation.warningForeground': '--vscode-inputValidation-warningForeground',
  'input.validation.infoBackground': '--vscode-inputValidation-infoBackground',
  'input.validation.infoBorder': '--vscode-inputValidation-infoBorder',
  'input.validation.infoForeground': '--vscode-inputValidation-infoForeground',

  // ── Button ──
  'button.background': '--vscode-button-background',
  'button.foreground': '--vscode-button-foreground',
  'button.border': '--vscode-button-border',
  'button.hoverBackground': '--vscode-button-hoverBackground',
  'button.secondaryBackground': '--vscode-button-secondaryBackground',
  'button.secondaryForeground': '--vscode-button-secondaryForeground',
  'button.secondaryHoverBackground': '--vscode-button-secondaryHoverBackground',

  // ── Dropdown ──
  'dropdown.background': '--vscode-dropdown-background',
  'dropdown.foreground': '--vscode-dropdown-foreground',
  'dropdown.border': '--vscode-dropdown-border',

  // ── List ──
  'list.activeSelectionBackground': '--vscode-list-activeSelectionBackground',
  'list.activeSelectionForeground': '--vscode-list-activeSelectionForeground',
  'list.inactiveSelectionBackground': '--vscode-list-inactiveSelectionBackground',
  'list.inactiveSelectionForeground': '--vscode-list-inactiveSelectionForeground',
  'list.focusBackground': '--vscode-list-focusBackground',
  'list.focusForeground': '--vscode-list-focusForeground',
  'list.hoverBackground': '--vscode-list-hoverBackground',
  'list.hoverForeground': '--vscode-list-hoverForeground',
  'list.highlightForeground': '--vscode-list-highlightForeground',
  'list.dropBackground': '--vscode-list-dropBackground',
  'list.errorForeground': '--vscode-list-errorForeground',
  'list.warningForeground': '--vscode-list-warningForeground',
  'list.filterWidget.background': '--vscode-listFilterWidget-background',
  'list.filterWidget.outline': '--vscode-listFilterWidget-outline',
  'list.filterWidget.noMatchesOutline': '--vscode-listFilterWidget-noMatchesOutline',

  // ── Activity Bar ──
  'activityBar.background': '--vscode-activityBar-background',
  'activityBar.foreground': '--vscode-activityBar-foreground',
  'activityBar.border': '--vscode-activityBar-border',
  'activityBar.activeBackground': '--vscode-activityBar-activeBackground',
  'activityBar.activeBorder': '--vscode-activityBar-activeBorder',
  'activityBar.inactiveForeground': '--vscode-activityBar-inactiveForeground',
  'activityBar.dropBackground': '--vscode-activityBar-dropBackground',
  'activityBar.badge.background': '--vscode-activityBarBadge-background',
  'activityBar.badge.foreground': '--vscode-activityBarBadge-foreground',

  // ── Side Bar ──
  'sideBar.background': '--vscode-sideBar-background',
  'sideBar.foreground': '--vscode-sideBar-foreground',
  'sideBar.border': '--vscode-sideBar-border',
  'sideBar.title.foreground': '--vscode-sideBarTitle-foreground',
  'sideBar.sectionHeader.background': '--vscode-sideBarSectionHeader-background',
  'sideBar.sectionHeader.foreground': '--vscode-sideBarSectionHeader-foreground',
  'sideBar.sectionHeader.border': '--vscode-sideBarSectionHeader-border',

  // ── Panel ──
  'panel.background': '--vscode-panel-background',
  'panel.border': '--vscode-panel-border',
  'panel.title.activeForeground': '--vscode-panelTitle-activeForeground',
  'panel.title.inactiveForeground': '--vscode-panelTitle-inactiveForeground',
  'panel.title.activeBorder': '--vscode-panelTitle-activeBorder',

  // ── Status Bar ──
  'statusBar.background': '--vscode-statusBar-background',
  'statusBar.foreground': '--vscode-statusBar-foreground',
  'statusBar.border': '--vscode-statusBar-border',
  'statusBar.debuggingBackground': '--vscode-statusBar-debuggingBackground',
  'statusBar.debuggingForeground': '--vscode-statusBar-debuggingForeground',
  'statusBar.noFolderBackground': '--vscode-statusBar-noFolderBackground',
  'statusBar.noFolderForeground': '--vscode-statusBar-noFolderForeground',
  'statusBar.item.activeBackground': '--vscode-statusBarItem-activeBackground',
  'statusBar.item.hoverBackground': '--vscode-statusBarItem-hoverBackground',
  'statusBar.item.prominentBackground': '--vscode-statusBarItem-prominentBackground',
  'statusBar.item.prominentHoverBackground': '--vscode-statusBarItem-prominentHoverBackground',
  'statusBar.item.remoteBackground': '--vscode-statusBarItem-remoteBackground',
  'statusBar.item.remoteForeground': '--vscode-statusBarItem-remoteForeground',

  // ── Title Bar ──
  'titleBar.activeBackground': '--vscode-titleBar-activeBackground',
  'titleBar.activeForeground': '--vscode-titleBar-activeForeground',
  'titleBar.inactiveBackground': '--vscode-titleBar-inactiveBackground',
  'titleBar.inactiveForeground': '--vscode-titleBar-inactiveForeground',

  // ── Tab ──
  'tab.activeBackground': '--vscode-tab-activeBackground',
  'tab.activeForeground': '--vscode-tab-activeForeground',
  'tab.activeBorder': '--vscode-tab-activeBorder',
  'tab.activeBorderTop': '--vscode-tab-activeBorderTop',
  'tab.inactiveBackground': '--vscode-tab-inactiveBackground',
  'tab.inactiveForeground': '--vscode-tab-inactiveForeground',
  'tab.border': '--vscode-tab-border',
  'tab.unfocusedActiveBorder': '--vscode-tab-unfocusedActiveBorder',
  'tab.unfocusedActiveForeground': '--vscode-tab-unfocusedActiveForeground',
  'tab.unfocusedInactiveForeground': '--vscode-tab-unfocusedInactiveForeground',

  // ── Menu ──
  'menu.background': '--vscode-menu-background',
  'menu.foreground': '--vscode-menu-foreground',
  'menu.selectionBackground': '--vscode-menu-selectionBackground',
  'menu.selectionForeground': '--vscode-menu-selectionForeground',
  'menu.separatorBackground': '--vscode-menu-separatorBackground',

  // ── Breadcrumb ──
  'breadcrumb.foreground': '--vscode-breadcrumb-foreground',
  'breadcrumb.background': '--vscode-breadcrumb-background',
  'breadcrumb.focusForeground': '--vscode-breadcrumb-focusForeground',
  'breadcrumb.activeSelectionForeground': '--vscode-breadcrumb-activeSelectionForeground',
  'breadcrumb.picker.background': '--vscode-breadcrumbPicker-background',

  // ── Badge ──
  'badge.background': '--vscode-badge-background',
  'badge.foreground': '--vscode-badge-foreground',

  // ── Scrollbar ──
  'scrollbar.shadow': '--vscode-scrollbar-shadow',
  'scrollbar.slider.background': '--vscode-scrollbarSlider-background',
  'scrollbar.slider.hoverBackground': '--vscode-scrollbarSlider-hoverBackground',
  'scrollbar.slider.activeBackground': '--vscode-scrollbarSlider-activeBackground',

  // ── Progress Bar ──
  'progressBar.background': '--vscode-progressBar-background',

  // ── Minimap ──
  'minimap.background': '--vscode-minimap-background',
  'minimap.foregroundOpacity': '--vscode-minimap-foregroundOpacity',
  'minimap.slider.background': '--vscode-minimapSlider-background',
  'minimap.slider.hoverBackground': '--vscode-minimapSlider-hoverBackground',
  'minimap.slider.activeBackground': '--vscode-minimapSlider-activeBackground',

  // ── Notification (CSS uses plural "notifications") ──
  'notification.background': '--vscode-notifications-background',
  'notification.foreground': '--vscode-notifications-foreground',
  'notification.border': '--vscode-notifications-border',

  // ── Quick Input ──
  'quickInput.background': '--vscode-quickInput-background',
  'quickInput.foreground': '--vscode-quickInput-foreground',
  'quickInput.list.focusBackground': '--vscode-quickInputList-focusBackground',
  'quickInput.list.focusForeground': '--vscode-quickInputList-focusForeground',

  // ── Picker Group ──
  'pickerGroup.border': '--vscode-pickerGroup-border',
  'pickerGroup.foreground': '--vscode-pickerGroup-foreground',

  // ── Terminal ──
  'terminal.background': '--vscode-terminal-background',
  'terminal.foreground': '--vscode-terminal-foreground',
  'terminal.ansiBlack': '--vscode-terminal-ansiBlack',
  'terminal.ansiRed': '--vscode-terminal-ansiRed',
  'terminal.ansiGreen': '--vscode-terminal-ansiGreen',
  'terminal.ansiYellow': '--vscode-terminal-ansiYellow',
  'terminal.ansiBlue': '--vscode-terminal-ansiBlue',
  'terminal.ansiMagenta': '--vscode-terminal-ansiMagenta',
  'terminal.ansiCyan': '--vscode-terminal-ansiCyan',
  'terminal.ansiWhite': '--vscode-terminal-ansiWhite',
  'terminal.ansiBrightBlack': '--vscode-terminal-ansiBrightBlack',
  'terminal.ansiBrightRed': '--vscode-terminal-ansiBrightRed',
  'terminal.ansiBrightGreen': '--vscode-terminal-ansiBrightGreen',
  'terminal.ansiBrightYellow': '--vscode-terminal-ansiBrightYellow',
  'terminal.ansiBrightBlue': '--vscode-terminal-ansiBrightBlue',
  'terminal.ansiBrightMagenta': '--vscode-terminal-ansiBrightMagenta',
  'terminal.ansiBrightCyan': '--vscode-terminal-ansiBrightCyan',
  'terminal.ansiBrightWhite': '--vscode-terminal-ansiBrightWhite',

  // ── Diff Editor ──
  'diffEditor.insertedTextBackground': '--vscode-diffEditor-insertedTextBackground',
  'diffEditor.insertedTextBorder': '--vscode-diffEditor-insertedTextBorder',
  'diffEditor.removedTextBackground': '--vscode-diffEditor-removedTextBackground',
  'diffEditor.removedTextBorder': '--vscode-diffEditor-removedTextBorder',

  // ── Merge ──
  'merge.border': '--vscode-merge-border',
  'merge.currentContentBackground': '--vscode-merge-currentContentBackground',
  'merge.currentHeaderBackground': '--vscode-merge-currentHeaderBackground',
  'merge.incomingContentBackground': '--vscode-merge-incomingContentBackground',
  'merge.incomingHeaderBackground': '--vscode-merge-incomingHeaderBackground',

  // ── Peek View ──
  'peekView.border': '--vscode-peekView-border',
  'peekView.editor.background': '--vscode-peekViewEditor-background',
  'peekView.editor.matchHighlightBackground': '--vscode-peekViewEditor-matchHighlightBackground',
  'peekView.editor.gutter.background': '--vscode-peekViewEditorGutter-background',
  'peekView.result.background': '--vscode-peekViewResult-background',
  'peekView.result.fileForeground': '--vscode-peekViewResult-fileForeground',
  'peekView.result.lineForeground': '--vscode-peekViewResult-lineForeground',
  'peekView.result.matchHighlightBackground': '--vscode-peekViewResult-matchHighlightBackground',
  'peekView.result.selectionBackground': '--vscode-peekViewResult-selectionBackground',
  'peekView.result.selectionForeground': '--vscode-peekViewResult-selectionForeground',
  'peekView.title.background': '--vscode-peekViewTitle-background',
  'peekView.titleLabel.foreground': '--vscode-peekViewTitleLabel-foreground',
  'peekView.titleDescription.foreground': '--vscode-peekViewTitleDescription-foreground',

  // ── Git Decoration ──
  'gitDecoration.modifiedResourceForeground': '--vscode-gitDecoration-modifiedResourceForeground',
  'gitDecoration.deletedResourceForeground': '--vscode-gitDecoration-deletedResourceForeground',
  'gitDecoration.untrackedResourceForeground': '--vscode-gitDecoration-untrackedResourceForeground',
  'gitDecoration.ignoredResourceForeground': '--vscode-gitDecoration-ignoredResourceForeground',
  'gitDecoration.conflictingResourceForeground': '--vscode-gitDecoration-conflictingResourceForeground',

  // ── Settings ──
  'settings.headerForeground': '--vscode-settings-headerForeground',
  'settings.modifiedItemIndicator': '--vscode-settings-modifiedItemIndicator',
  'settings.inactiveSelectedItemBorder': '--vscode-settings-inactiveSelectedItemBorder',
  'settings.checkbox.background': '--vscode-settings-checkboxBackground',
  'settings.checkbox.foreground': '--vscode-settings-checkboxForeground',
  'settings.checkbox.border': '--vscode-settings-checkboxBorder',
  'settings.dropdown.background': '--vscode-settings-dropdownBackground',
  'settings.dropdown.foreground': '--vscode-settings-dropdownForeground',
  'settings.dropdown.border': '--vscode-settings-dropdownBorder',
  'settings.textInput.background': '--vscode-settings-textInputBackground',
  'settings.textInput.foreground': '--vscode-settings-textInputForeground',
  'settings.textInput.border': '--vscode-settings-textInputBorder',
  'settings.numberInput.background': '--vscode-settings-numberInputBackground',
  'settings.numberInput.foreground': '--vscode-settings-numberInputForeground',
  'settings.numberInput.border': '--vscode-settings-numberInputBorder',

  // ── Debug ──
  'debug.toolBar.background': '--vscode-debugToolBar-background',
  'debug.exceptionWidget.background': '--vscode-debugExceptionWidget-background',
  'debug.exceptionWidget.border': '--vscode-debugExceptionWidget-border',

  // ── Extension Button ──
  'extensionButton.prominentBackground': '--vscode-extensionButton-prominentBackground',
  'extensionButton.prominentForeground': '--vscode-extensionButton-prominentForeground',
  'extensionButton.prominentHoverBackground': '--vscode-extensionButton-prominentHoverBackground',

  // ── Welcome Page ──
  'welcomePage.buttonBackground': '--vscode-welcomePage-buttonBackground',
  'welcomePage.buttonHoverBackground': '--vscode-welcomePage-buttonHoverBackground',

  // ── Walk Through ──
  'walkThrough.embeddedEditorBackground': '--vscode-walkThrough-embeddedEditorBackground',

  // ── Inline Chat ──
  'inlineChat.regionHighlight': '--vscode-inlineChat-regionHighlight',

  // ── Font ──
  'font.family': '--vscode-font-family',
  'font.editorFontFamily': '--vscode-editor-font-family',
  'font.editorFontSize': '--vscode-editor-font-size',
  'font.editorFontWeight': '--vscode-editor-font-weight',

  // ── Tree (Phase 01 MEDIUM gap) ──
  'tree.indentGuidesStroke': '--vscode-tree-indentGuidesStroke',
};
