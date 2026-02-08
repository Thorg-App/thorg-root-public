import { type ThemeProperties, BORDER_EDGE_NONE } from '@thorg/core-data-only';

/**
 * Pre-defined theme configurations.
 *
 * Each static member is a complete, valid ThemeProperties object representing
 * a specific design approach. These themes are ready to pass directly to
 * {@link useApplyThemeVariables}.
 *
 * Uses `satisfies ThemeProperties` for compile-time safety: if a required field
 * is added to ThemeProperties, any incomplete theme here will fail to compile.
 */
export class PreSetThemes {
  /**
   * Craft design theme: artisanal typography with scholarly aesthetics.
   *
   * Key characteristics:
   * - Dark palette with warm accents
   * - Serif prose font (Charter), sans-serif headings (Inter)
   * - Scholarly blue accent (#6b8cce), warm gold references (#b8a07a)
   * - Augmented Fourth typographic scale (1.414)
   * - Line heights: tight 1.3, normal 1.75, relaxed 1.9
   */
  static readonly Craft: ThemeProperties = {
    core: {
      backgroundColor: '#1a1b1e',
      textColor: '#d8dce3',
      textOpacity: { secondary: '0.7', tertiary: '0.5' },
      highlightBackgroundColor: 'rgba(107, 140, 206, 0.08)',
      highlightTextColor: '#f0f2f5',
      borderColor: '#3d4048',
      backgrounds: { page: '#1a1b1e', surface: '#222428', elevated: '#222428', code: '#1e1f23' },
      borders: { muted: '#2d2f35', default: '#3d4048', emphasis: '#4a4d55' },
    },
    typography: {
      fontFamily: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
      fontFamilies: {
        prose: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
        heading: '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
        mono: '"JetBrains Mono", "Fira Code", "Source Code Pro", "Consolas", monospace',
      },
      fontSize: { small: '0.875rem', medium: '1rem', large: '1.125rem' },
      headingFontSize: { h1: '2rem', h2: '1.602rem', h3: '1.414rem', h4: '1.266rem', h5: '1.125rem', h6: '1rem' },
      fontWeight: { medium: '500', bold: '600' },
      lineHeightBase: '1.75',
      lineHeights: { tight: '1.3', normal: '1.75', relaxed: '1.9' },
    },
    state: {
      errorColor: '#cf6679',
      errorBackground: 'rgba(207, 102, 121, 0.1)',
      warningColor: '#c9a962',
      warningBackground: 'rgba(201, 169, 98, 0.1)',
      loadingColor: '#5a5d66',
    },
    input: {
      backgroundColor: '#222428',
      textColor: '#d8dce3',
      placeholderColor: '#6b7280',
      borderColor: '#3d4048',
      listItemHoverBackgroundColor: 'rgba(107, 140, 206, 0.08)',
      resultsListMaxHeight: '300px',
    },
    spacing: { small: '0.5rem', medium: '1rem', large: '1.5rem', xLarge: '2rem' },
    error: { color: '#cf6679', borderColor: '#cf6679' },
    transitions: { durationShort: '200ms', timingFunctionDefault: 'ease' },
    borders: { widthDefault: '1px', radiusDefault: '3px' },
    minimap: {
      background: '#15161a',
      slider: { background: 'rgba(107, 140, 206, 0.2)', hoverBackground: 'rgba(107, 140, 206, 0.3)' },
      foregroundOpacity: '0.7',
    },
    edge: {
      stroke: { default: '#6b8cce', emphasis: '#b8a07a', faded: '#3d4048' },
      pattern: { primary: '#6b8cce', secondary: '#b8a07a' },
      decorationShadow: 'rgba(0, 0, 0, 0.3)',
    },
    editor: {
      background: '#1a1b1e',
      surfaceDark: '#15161a',
      text: { color: '#d8dce3', secondary: '#9ca3af', muted: '#6b7280' },
      heading: { bright: '#f0f2f5', secondary: '#d8dce3' },
      link: { color: '#6b8cce', hoverColor: '#8ba3db' },
      wikiLink: {
        color: '#6b8cce',
        hoverColor: '#8ba3db',
        backgroundColor: 'transparent',
        hoverBackgroundColor: 'transparent',
        brokenColor: '#cf6679',
      },
      state: {
        loadingColor: '#5a5d66',
        errorColor: '#cf6679',
        errorBackground: 'rgba(207, 102, 121, 0.1)',
        warningColor: '#c9a962',
        warningBackground: 'rgba(201, 169, 98, 0.1)',
      },
      transclusion: {
        // Legacy fields (kept for wikiLink/mermaid consumers)
        borderColor: '#585d66',
        backgroundColor: 'transparent',
        headerBackground: 'transparent',
        cardBackground: 'transparent',
        // Per-side borders: left border only (scholarly style)
        borderTop: BORDER_EDGE_NONE,
        borderRight: BORDER_EDGE_NONE,
        borderBottom: BORDER_EDGE_NONE,
        borderLeft: { width: '1px', color: '#585d66' },
        // Appearance: no card
        borderRadius: '0',
        boxShadow: 'none',
        background: 'transparent',
        padding: '1em 0 1em 1.5em',
        accent: { primary: '#585d66', secondary: '#6b7280', tertiary: '#4a4d55' },
        // Header: no gradient lines
        headerLineDisplay: 'none',
        // Source pill: scholarly text with "source:" prefix
        sourcePill: {
          fontFamily: '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
          fontSize: '0.75rem',
          fontVariant: 'small-caps',
          letterSpacing: '0.05em',
          color: '#b8a07a',
          hoverColor: '#d4bc96',
          background: 'transparent',
          border: 'none',
          borderRadius: '0',
          padding: '0',
          prefix: '"source: "',
          prefixColor: '#6b7280',
        },
        // Terminal marks: diamond decorations
        terminalMarks: {
          display: 'block',
          size: '9px',
          background: '#1a1b1e',
          borderWidth: '1.5px',
        },
      },
      table: {
        controlColor: '#6b7280',
        controlHoverColor: '#9ca3af',
        controlSize: '24px',
        controlBtnSize: '20px',
        controlBorderRadius: '3px',
        marginRight: '0',
        borderRadius: '0',
        outerBorderWidth: '0',
        outerBorderColor: 'transparent',
        headerBackground: 'transparent',
        headerColor: '#f0f2f5',
        headerWeight: '600',
        // Scholarly tables: horizontal rules only, no vertical borders
        headerBorderBottom: { width: '2px', color: '#3d4048' },
        headerBorderRight: BORDER_EDGE_NONE,
        cellColor: '#d8dce3',
        cellPaddingVertical: '0.6em',
        cellPaddingHorizontal: '1.5em',
        cellBorderBottom: { width: '1px', color: '#2d2f35' },
        cellBorderRight: BORDER_EDGE_NONE,
        rowHoverBackground: 'rgba(107, 140, 206, 0.08)',
        fontSize: '0.875rem',
      },
      blockquote: { borderColor: '#3d4048', borderWidth: '3px', backgroundColor: 'transparent', textColor: '#9ca3af' },
      code: { background: '#1e1f23', textColor: '#d8dce3', borderColor: '#2d2f35' },
      mark: { backgroundColor: 'rgba(184, 160, 122, 0.15)', textColor: '#f0f2f5' },
      typography: {
        fontFamily: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
        fontSizeSmall: '0.875rem',
      },
      spacing: { xs: '0.25rem', sm: '0.5rem', md: '1rem', contentPadding: '1.5rem' },
      borders: { radius: '3px', width: '1px' },
      transitions: { duration: '200ms' },
    },
    designExtensions: {
      reference: { color: '#b8a07a', hoverColor: '#d4bc96', mutedBackground: 'rgba(184, 160, 122, 0.15)' },
      accent: { primary: '#6b8cce', hover: '#8ba3db', muted: '#3d4a66', faint: 'rgba(107, 140, 206, 0.08)' },
      letterSpacing: { tight: '-0.02em', normal: '0', wide: '0.05em' },
    },
  } satisfies ThemeProperties;
}
