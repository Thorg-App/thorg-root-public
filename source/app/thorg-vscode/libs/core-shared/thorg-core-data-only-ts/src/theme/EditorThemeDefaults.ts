import type {
  BorderEdge,
  EditorBordersTheme,
  EditorSpacingTheme,
  EditorTransitionsTheme,
  TransclusionSourcePillTheme,
  TransclusionTerminalMarksTheme,
} from './ThemeProperties';

/**
 * Theme-independent editor layout defaults.
 *
 * These values are structural/layout constants that do NOT vary between
 * light and dark themes. They represent the editor's visual design system
 * (sizing, spacing, border radii, font sizes, weights, transitions, padding).
 *
 * Color values are NOT included here because they differ per theme variant.
 *
 * Used by: mockLightTheme, mockDarkTheme, PreSetThemes.Craft.
 */

/** A border edge that is invisible (0-width, transparent). */
export const BORDER_EDGE_NONE: BorderEdge = { width: '0', color: 'transparent' };

/** Editor spacing constants (theme-independent). */
export const EDITOR_SPACING_DEFAULTS: EditorSpacingTheme = {
  xs: '4px',
  sm: '8px',
  md: '12px',
  contentPadding: '1rem',
};

/** Editor border constants (theme-independent). */
export const EDITOR_BORDERS_DEFAULTS: EditorBordersTheme = {
  radius: '3px',
  width: '1px',
};

/** Editor transition constants (theme-independent). */
export const EDITOR_TRANSITIONS_DEFAULTS: EditorTransitionsTheme = {
  duration: '150ms',
};

/** Editor font size small constant (theme-independent). */
export const EDITOR_FONT_SIZE_SMALL_DEFAULT = '0.85em';

/**
 * Theme-independent table layout properties.
 *
 * These are the sizing, spacing, and weight values for tables that
 * remain constant regardless of light/dark theme. Color properties
 * are intentionally excluded.
 */
export const EDITOR_TABLE_LAYOUT_DEFAULTS = {
  controlSize: '20px',
  controlBtnSize: '24px',
  controlBorderRadius: '6px',
  marginRight: '20px',
  borderRadius: '8px',
  outerBorderWidth: '2px',
  headerWeight: '600',
  cellPaddingVertical: '0.875rem',
  cellPaddingHorizontal: '1.25rem',
  fontSize: '0.95rem',
} as const;

/**
 * Layout defaults for transclusion container (theme-independent).
 * Color values are always theme-specific and must be set in each preset.
 */
export const EDITOR_TRANSCLUSION_LAYOUT_DEFAULTS = {
  borderRadius: '8px',
  padding: '12px 14px',
  headerLineDisplay: 'flex',
} as const;

/**
 * Layout defaults for the transclusion source pill (theme-independent).
 * Only structural values; color values must be set per theme.
 */
export const EDITOR_TRANSCLUSION_SOURCE_PILL_DEFAULTS: Omit<
  TransclusionSourcePillTheme,
  'color' | 'hoverColor' | 'background' | 'border' | 'prefixColor' | 'fontFamily'
> = {
  fontSize: '0.65rem',
  fontVariant: 'normal',
  letterSpacing: '0',
  borderRadius: '3px',
  padding: '2px 8px',
  prefix: 'none',
} as const;

/**
 * Layout defaults for transclusion terminal marks (theme-independent).
 * Default: hidden. Color values must be set per theme when display is 'block'.
 */
export const EDITOR_TRANSCLUSION_TERMINAL_MARKS_DEFAULTS: Omit<
  TransclusionTerminalMarksTheme,
  'background'
> = {
  display: 'none',
  size: '7px',
  borderWidth: '1px',
} as const;

/** Default blockquote border width (theme-independent). */
export const EDITOR_BLOCKQUOTE_BORDER_WIDTH_DEFAULT = '3px';
