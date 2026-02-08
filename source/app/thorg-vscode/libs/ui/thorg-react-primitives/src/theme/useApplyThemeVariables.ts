import { useEffect } from 'react';
import type { ThemeProperties, DesignExtensionsTheme, StateColorsTheme, BorderEdge } from '@thorg/core-data-only';

/** Maps a BorderEdge to two CSS variables: `{prefix}-width` and `{prefix}-color`. */
function applyBorderEdge(root: HTMLElement, cssVarPrefix: string, edge: BorderEdge): void {
  if (!edge) {
    // Stale dist: run `npm run compile:core` to rebuild @thorg/core-data-only
    console.error(`[useApplyThemeVariables] BorderEdge for '${cssVarPrefix}' is undefined. Run: npm run compile:core`);
    return;
  }
  root.style.setProperty(`${cssVarPrefix}-width`, edge.width);
  root.style.setProperty(`${cssVarPrefix}-color`, edge.color);
}

/**
 * Applies all required ThemeProperties fields as CSS custom properties on the given root element.
 *
 * This is a pure (non-React) helper for testability.
 * Covers 126 required CSS variables across all theme categories.
 */
export function applyRequiredCssVariables(root: HTMLElement, theme: ThemeProperties): void {
  // Core
  root.style.setProperty('--thorg-core-bg', theme.core.backgroundColor);
  root.style.setProperty('--thorg-core-text-color', theme.core.textColor);
  root.style.setProperty('--thorg-core-text-opacity-secondary', theme.core.textOpacity.secondary);
  root.style.setProperty('--thorg-core-text-opacity-tertiary', theme.core.textOpacity.tertiary);
  root.style.setProperty('--thorg-core-highlight-bg', theme.core.highlightBackgroundColor);
  root.style.setProperty('--thorg-core-highlight-text', theme.core.highlightTextColor);
  root.style.setProperty('--thorg-core-border-color', theme.core.borderColor);
  root.style.setProperty('--thorg-core-bg-page', theme.core.backgrounds.page);
  root.style.setProperty('--thorg-core-bg-surface', theme.core.backgrounds.surface);
  root.style.setProperty('--thorg-core-bg-elevated', theme.core.backgrounds.elevated);
  root.style.setProperty('--thorg-core-bg-code', theme.core.backgrounds.code);
  root.style.setProperty('--thorg-core-border-muted', theme.core.borders.muted);
  root.style.setProperty('--thorg-core-border-default', theme.core.borders.default);
  root.style.setProperty('--thorg-core-border-emphasis', theme.core.borders.emphasis);

  // Typography
  root.style.setProperty('--thorg-typo-font-family', theme.typography.fontFamily);
  root.style.setProperty('--thorg-typo-ff-prose', theme.typography.fontFamilies.prose);
  root.style.setProperty('--thorg-typo-ff-heading', theme.typography.fontFamilies.heading);
  root.style.setProperty('--thorg-typo-ff-mono', theme.typography.fontFamilies.mono);
  root.style.setProperty('--thorg-typo-font-size-small', theme.typography.fontSize.small);
  root.style.setProperty('--thorg-typo-font-size-medium', theme.typography.fontSize.medium);
  root.style.setProperty('--thorg-typo-font-size-large', theme.typography.fontSize.large);
  root.style.setProperty('--thorg-typo-heading-h1', theme.typography.headingFontSize.h1);
  root.style.setProperty('--thorg-typo-heading-h2', theme.typography.headingFontSize.h2);
  root.style.setProperty('--thorg-typo-heading-h3', theme.typography.headingFontSize.h3);
  root.style.setProperty('--thorg-typo-heading-h4', theme.typography.headingFontSize.h4);
  root.style.setProperty('--thorg-typo-heading-h5', theme.typography.headingFontSize.h5);
  root.style.setProperty('--thorg-typo-heading-h6', theme.typography.headingFontSize.h6);
  root.style.setProperty('--thorg-typo-font-weight-medium', theme.typography.fontWeight.medium);
  root.style.setProperty('--thorg-typo-font-weight-bold', theme.typography.fontWeight.bold);
  root.style.setProperty('--thorg-typo-line-height-base', theme.typography.lineHeightBase);
  root.style.setProperty('--thorg-typo-lh-tight', theme.typography.lineHeights.tight);
  root.style.setProperty('--thorg-typo-lh-normal', theme.typography.lineHeights.normal);
  root.style.setProperty('--thorg-typo-lh-relaxed', theme.typography.lineHeights.relaxed);

  // State (required fields)
  root.style.setProperty('--thorg-state-error-color', theme.state.errorColor);
  root.style.setProperty('--thorg-state-error-bg', theme.state.errorBackground);
  root.style.setProperty('--thorg-state-warning-color', theme.state.warningColor);
  root.style.setProperty('--thorg-state-warning-bg', theme.state.warningBackground);
  root.style.setProperty('--thorg-state-loading-color', theme.state.loadingColor);

  // Input
  root.style.setProperty('--thorg-input-bg', theme.input.backgroundColor);
  root.style.setProperty('--thorg-input-text-color', theme.input.textColor);
  root.style.setProperty('--thorg-input-placeholder-color', theme.input.placeholderColor);
  root.style.setProperty('--thorg-input-border-color', theme.input.borderColor);
  root.style.setProperty('--thorg-input-list-hover-bg', theme.input.listItemHoverBackgroundColor);
  root.style.setProperty('--thorg-input-results-max-height', theme.input.resultsListMaxHeight);

  // Spacing
  root.style.setProperty('--thorg-spacing-small', theme.spacing.small);
  root.style.setProperty('--thorg-spacing-medium', theme.spacing.medium);
  root.style.setProperty('--thorg-spacing-large', theme.spacing.large);
  root.style.setProperty('--thorg-spacing-x-large', theme.spacing.xLarge);

  // Error (legacy)
  root.style.setProperty('--thorg-error-color', theme.error.color);
  root.style.setProperty('--thorg-error-border-color', theme.error.borderColor);

  // Transitions
  root.style.setProperty('--thorg-transition-duration-short', theme.transitions.durationShort);
  root.style.setProperty('--thorg-transition-timing-default', theme.transitions.timingFunctionDefault);

  // Borders
  root.style.setProperty('--thorg-border-width-default', theme.borders.widthDefault);
  root.style.setProperty('--thorg-border-radius-default', theme.borders.radiusDefault);

  // Minimap
  root.style.setProperty('--thorg-minimap-bg', theme.minimap.background);
  root.style.setProperty('--thorg-minimap-slider-bg', theme.minimap.slider.background);
  root.style.setProperty('--thorg-minimap-slider-hover-bg', theme.minimap.slider.hoverBackground);
  root.style.setProperty('--thorg-minimap-fg-opacity', theme.minimap.foregroundOpacity);

  // Edge
  root.style.setProperty('--thorg-edge-stroke-default', theme.edge.stroke.default);
  root.style.setProperty('--thorg-edge-stroke-emphasis', theme.edge.stroke.emphasis);
  root.style.setProperty('--thorg-edge-stroke-faded', theme.edge.stroke.faded);
  root.style.setProperty('--thorg-edge-pattern-primary', theme.edge.pattern.primary);
  root.style.setProperty('--thorg-edge-pattern-secondary', theme.edge.pattern.secondary);
  root.style.setProperty('--thorg-edge-decoration-shadow', theme.edge.decorationShadow);

  // Editor - existing 47 CSS variables (names preserved exactly)
  root.style.setProperty('--thorg-editor-text-color', theme.editor.text.color);
  root.style.setProperty('--thorg-editor-text-secondary', theme.editor.text.secondary);
  root.style.setProperty('--thorg-editor-text-muted', theme.editor.text.muted);
  root.style.setProperty('--thorg-editor-background', theme.editor.background);
  root.style.setProperty('--thorg-editor-surface-dark', theme.editor.surfaceDark);
  root.style.setProperty('--thorg-editor-heading-bright', theme.editor.heading.bright);
  root.style.setProperty('--thorg-editor-heading-secondary', theme.editor.heading.secondary);
  root.style.setProperty('--thorg-editor-link-color', theme.editor.link.color);
  root.style.setProperty('--thorg-editor-link-hover-color', theme.editor.link.hoverColor);
  root.style.setProperty('--thorg-editor-loading-color', theme.editor.state.loadingColor);
  root.style.setProperty('--thorg-editor-error-color', theme.editor.state.errorColor);
  root.style.setProperty('--thorg-editor-error-background', theme.editor.state.errorBackground);
  root.style.setProperty('--thorg-editor-transclusion-border', theme.editor.transclusion.borderColor);
  root.style.setProperty('--thorg-editor-transclusion-background', theme.editor.transclusion.backgroundColor);
  root.style.setProperty('--thorg-editor-transclusion-header-background', theme.editor.transclusion.headerBackground);
  root.style.setProperty('--thorg-editor-transclusion-card-bg', theme.editor.transclusion.cardBackground);
  root.style.setProperty('--thorg-editor-transclusion-accent', theme.editor.transclusion.accent.primary);
  root.style.setProperty('--thorg-editor-transclusion-accent-secondary', theme.editor.transclusion.accent.secondary);
  root.style.setProperty('--thorg-editor-transclusion-accent-tertiary', theme.editor.transclusion.accent.tertiary);

  // Transclusion: per-side border variables (new)
  applyBorderEdge(root, '--thorg-transclusion-border-top', theme.editor.transclusion.borderTop);
  applyBorderEdge(root, '--thorg-transclusion-border-right', theme.editor.transclusion.borderRight);
  applyBorderEdge(root, '--thorg-transclusion-border-bottom', theme.editor.transclusion.borderBottom);
  applyBorderEdge(root, '--thorg-transclusion-border-left', theme.editor.transclusion.borderLeft);

  // Transclusion: appearance variables (new)
  root.style.setProperty('--thorg-transclusion-border-radius', theme.editor.transclusion.borderRadius);
  root.style.setProperty('--thorg-transclusion-box-shadow', theme.editor.transclusion.boxShadow);
  root.style.setProperty('--thorg-transclusion-background', theme.editor.transclusion.background);
  root.style.setProperty('--thorg-transclusion-padding', theme.editor.transclusion.padding);
  root.style.setProperty('--thorg-transclusion-header-line-display', theme.editor.transclusion.headerLineDisplay);

  // Transclusion: source pill variables (new)
  root.style.setProperty('--thorg-transclusion-pill-font-family', theme.editor.transclusion.sourcePill.fontFamily);
  root.style.setProperty('--thorg-transclusion-pill-font-size', theme.editor.transclusion.sourcePill.fontSize);
  root.style.setProperty('--thorg-transclusion-pill-font-variant', theme.editor.transclusion.sourcePill.fontVariant);
  root.style.setProperty('--thorg-transclusion-pill-letter-spacing', theme.editor.transclusion.sourcePill.letterSpacing);
  root.style.setProperty('--thorg-transclusion-pill-color', theme.editor.transclusion.sourcePill.color);
  root.style.setProperty('--thorg-transclusion-pill-hover-color', theme.editor.transclusion.sourcePill.hoverColor);
  root.style.setProperty('--thorg-transclusion-pill-background', theme.editor.transclusion.sourcePill.background);
  root.style.setProperty('--thorg-transclusion-pill-border', theme.editor.transclusion.sourcePill.border);
  root.style.setProperty('--thorg-transclusion-pill-border-radius', theme.editor.transclusion.sourcePill.borderRadius);
  root.style.setProperty('--thorg-transclusion-pill-padding', theme.editor.transclusion.sourcePill.padding);
  root.style.setProperty('--thorg-transclusion-pill-prefix', theme.editor.transclusion.sourcePill.prefix);
  root.style.setProperty('--thorg-transclusion-pill-prefix-color', theme.editor.transclusion.sourcePill.prefixColor);

  // Transclusion: terminal marks variables (new)
  root.style.setProperty('--thorg-transclusion-terminal-display', theme.editor.transclusion.terminalMarks.display);
  root.style.setProperty('--thorg-transclusion-terminal-size', theme.editor.transclusion.terminalMarks.size);
  root.style.setProperty('--thorg-transclusion-terminal-background', theme.editor.transclusion.terminalMarks.background);
  root.style.setProperty('--thorg-transclusion-terminal-border-width', theme.editor.transclusion.terminalMarks.borderWidth);

  // Table controls
  root.style.setProperty('--thorg-table-control-color', theme.editor.table.controlColor);
  root.style.setProperty('--thorg-table-control-hover-color', theme.editor.table.controlHoverColor);
  root.style.setProperty('--thorg-table-control-size', theme.editor.table.controlSize);
  root.style.setProperty('--thorg-table-control-btn-size', theme.editor.table.controlBtnSize);
  root.style.setProperty('--thorg-table-control-border-radius', theme.editor.table.controlBorderRadius);
  root.style.setProperty('--thorg-table-margin-right', theme.editor.table.marginRight);
  root.style.setProperty('--thorg-table-border-radius', theme.editor.table.borderRadius);
  root.style.setProperty('--thorg-table-outer-border-width', theme.editor.table.outerBorderWidth);
  root.style.setProperty('--thorg-table-outer-border-color', theme.editor.table.outerBorderColor);
  root.style.setProperty('--thorg-table-header-bg', theme.editor.table.headerBackground);
  root.style.setProperty('--thorg-table-header-color', theme.editor.table.headerColor);
  root.style.setProperty('--thorg-table-header-weight', theme.editor.table.headerWeight);

  // Table: per-side header border variables (new, replaces --thorg-table-border-color)
  applyBorderEdge(root, '--thorg-table-header-border-bottom', theme.editor.table.headerBorderBottom);
  applyBorderEdge(root, '--thorg-table-header-border-right', theme.editor.table.headerBorderRight);

  root.style.setProperty('--thorg-table-cell-color', theme.editor.table.cellColor);
  root.style.setProperty('--thorg-table-cell-padding-vertical', theme.editor.table.cellPaddingVertical);
  root.style.setProperty('--thorg-table-cell-padding-horizontal', theme.editor.table.cellPaddingHorizontal);

  // Table: per-side cell border variables (new, replaces --thorg-table-cell-border-color)
  applyBorderEdge(root, '--thorg-table-cell-border-bottom', theme.editor.table.cellBorderBottom);
  applyBorderEdge(root, '--thorg-table-cell-border-right', theme.editor.table.cellBorderRight);

  root.style.setProperty('--thorg-table-row-hover-bg', theme.editor.table.rowHoverBackground);
  root.style.setProperty('--thorg-table-font-size', theme.editor.table.fontSize);
  root.style.setProperty('--thorg-editor-font-family', theme.editor.typography.fontFamily);
  root.style.setProperty('--thorg-editor-font-size-small', theme.editor.typography.fontSizeSmall);
  root.style.setProperty('--thorg-editor-spacing-xs', theme.editor.spacing.xs);
  root.style.setProperty('--thorg-editor-spacing-sm', theme.editor.spacing.sm);
  root.style.setProperty('--thorg-editor-spacing-md', theme.editor.spacing.md);
  root.style.setProperty('--thorg-editor-content-padding', theme.editor.spacing.contentPadding);
  root.style.setProperty('--thorg-editor-border-radius', theme.editor.borders.radius);
  root.style.setProperty('--thorg-editor-border-width', theme.editor.borders.width);
  root.style.setProperty('--thorg-editor-transition-duration', theme.editor.transitions.duration);

  // Editor - new variables (fields added to ThemeProperties but not yet in useEditorThemeVariables)
  root.style.setProperty('--thorg-editor-warning-color', theme.editor.state.warningColor);
  root.style.setProperty('--thorg-editor-warning-background', theme.editor.state.warningBackground);
  root.style.setProperty('--thorg-editor-wikilink-color', theme.editor.wikiLink.color);
  root.style.setProperty('--thorg-editor-wikilink-hover-color', theme.editor.wikiLink.hoverColor);
  root.style.setProperty('--thorg-editor-wikilink-bg', theme.editor.wikiLink.backgroundColor);
  root.style.setProperty('--thorg-editor-wikilink-hover-bg', theme.editor.wikiLink.hoverBackgroundColor);
  root.style.setProperty('--thorg-editor-wikilink-broken-color', theme.editor.wikiLink.brokenColor);
  root.style.setProperty('--thorg-editor-blockquote-border-color', theme.editor.blockquote.borderColor);
  root.style.setProperty('--thorg-editor-blockquote-border-width', theme.editor.blockquote.borderWidth);
  root.style.setProperty('--thorg-editor-blockquote-bg', theme.editor.blockquote.backgroundColor);
  root.style.setProperty('--thorg-editor-blockquote-text-color', theme.editor.blockquote.textColor);
  root.style.setProperty('--thorg-editor-code-bg', theme.editor.code.background);
  root.style.setProperty('--thorg-editor-code-text-color', theme.editor.code.textColor);
  root.style.setProperty('--thorg-editor-code-border-color', theme.editor.code.borderColor);
  root.style.setProperty('--thorg-editor-mark-bg', theme.editor.mark.backgroundColor);
  root.style.setProperty('--thorg-editor-mark-text-color', theme.editor.mark.textColor);
}

/**
 * Applies optional state CSS variables (successColor, successBackground) only when present.
 */
export function applyOptionalStateCssVariables(root: HTMLElement, state: StateColorsTheme): void {
  if (state.successColor !== undefined) {
    root.style.setProperty('--thorg-state-success-color', state.successColor);
  }
  if (state.successBackground !== undefined) {
    root.style.setProperty('--thorg-state-success-bg', state.successBackground);
  }
}

/**
 * Applies optional design extension CSS variables only for sub-objects that are present.
 * Unset extensions produce no CSS variable pollution.
 */
export function applyOptionalDesignExtensionCssVariables(
  root: HTMLElement,
  extensions: DesignExtensionsTheme | undefined,
): void {
  if (!extensions) return;

  if (extensions.accent) {
    root.style.setProperty('--thorg-ext-accent-primary', extensions.accent.primary);
    root.style.setProperty('--thorg-ext-accent-hover', extensions.accent.hover);
    root.style.setProperty('--thorg-ext-accent-muted', extensions.accent.muted);
    root.style.setProperty('--thorg-ext-accent-faint', extensions.accent.faint);
  }

  if (extensions.reference) {
    root.style.setProperty('--thorg-ext-ref-color', extensions.reference.color);
    root.style.setProperty('--thorg-ext-ref-hover', extensions.reference.hoverColor);
    root.style.setProperty('--thorg-ext-ref-muted-bg', extensions.reference.mutedBackground);
  }

  if (extensions.letterSpacing) {
    root.style.setProperty('--thorg-ext-ls-tight', extensions.letterSpacing.tight);
    root.style.setProperty('--thorg-ext-ls-normal', extensions.letterSpacing.normal);
    root.style.setProperty('--thorg-ext-ls-wide', extensions.letterSpacing.wide);
  }
}

/**
 * React hook that applies all ThemeProperties as CSS custom properties on document.documentElement.
 *
 * This is the centralized theme variable hook that replaces per-component variable setting.
 * It covers all required fields (126 CSS variables) plus optional state and design extensions.
 *
 * Required ThemeProperties fields always produce CSS variables.
 * Optional fields (state.successColor/successBackground, designExtensions sub-objects)
 * only produce CSS variables when present -- no pollution.
 *
 * @param theme - The complete theme properties to apply
 */
export function useApplyThemeVariables(theme: ThemeProperties): void {
  useEffect(() => {
    const root = document.documentElement;
    if (!root) return;

    applyRequiredCssVariables(root, theme);
    applyOptionalStateCssVariables(root, theme.state);
    applyOptionalDesignExtensionCssVariables(root, theme.designExtensions);
  }, [theme]);
}
