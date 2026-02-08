/**
 * Theme properties for UI components.
 *
 * Organized into logical groups for maintainability and clear semantic meaning.
 * Each sub-interface represents a cohesive set of related styling properties.
 *
 * ## Design Philosophy
 * This interface supports multiple design approaches (Craft, Terminal, Nord, etc.)
 * through a unified structure. Common properties cover ~70% of needs across designs,
 * while optional design-specific extensions handle unique requirements.
 *
 * ## Required vs Optional Properties
 *
 * **Required properties** (no `?`):
 * - Must be provided by all themes
 * - JS hook ALWAYS sets corresponding CSS variables
 * - CSS can use `var(--property)` directly without fallback
 *
 * **Optional properties** (`?` suffix):
 * - Only populated by designs that use them (e.g., glow effects for Synthwave)
 * - JS hook ONLY sets CSS variable if value is present (no pollution)
 * - CSS MUST use fallback: `var(--optional-prop, var(--fallback))` or `var(--optional-prop, none)`
 *
 * This approach:
 * - Keeps themes clean (no irrelevant properties)
 * - Provides compile-time safety for required properties
 * - Allows designs to express unique characteristics via extensions
 *
 * ## Property Categories
 * - **Core**: Fundamental colors, text, backgrounds, borders
 * - **Typography**: Font families, sizes, weights, line heights
 * - **State**: Loading, error, warning, success indicators
 * - **Editor**: WYSIWYG-specific styling (wiki links, transclusions, tables)
 * - **DesignExtensions**: Optional design-specific properties (accent, glow, etc.)
 *
 * @see approach-for-theme-setting.md for full implementation details
 * @see PreSetThemes.Craft in thorg-react-primitives for the Craft theme preset.
 */

// =============================================================================
// Core Theme - Fundamental colors and appearance
// =============================================================================

/** Text opacity levels for secondary and tertiary text. */
export interface TextOpacityTheme {
  /** Opacity for secondary text (less emphasized). */
  secondary: string;
  /** Opacity for tertiary text (least emphasized). */
  tertiary: string;
}

/**
 * Background color tiers for visual depth and elevation.
 *
 * All designs use 3-5 background levels to create visual hierarchy.
 * Colors progress from deepest (page) to most elevated (interactive).
 */
export interface BackgroundTiersTheme {
  /** Base page/editor background - the deepest level. */
  page: string;
  /** Surface background - slightly elevated from page (cards, panels). */
  surface: string;
  /** Elevated background - interactive elements, code blocks. */
  elevated: string;
  /** Code block background - may differ from elevated for syntax highlighting. */
  code: string;
}

/**
 * Border color tiers for visual hierarchy.
 *
 * All designs differentiate border emphasis levels:
 * - Muted: Subtle separators, hairlines
 * - Default: Standard borders, rules
 * - Emphasis: Important boundaries, ornamental
 */
export interface BorderTiersTheme {
  /** Subtle/hairline borders - barely visible separators. */
  muted: string;
  /** Default borders - standard visual separation. */
  default: string;
  /** Emphasis borders - important boundaries, ornamental rules. */
  emphasis: string;
}

/** Core theme properties for fundamental colors and appearance. */
export interface CoreTheme {
  /** Primary background color. */
  backgroundColor: string;
  /** Primary text color. */
  textColor: string;
  /** Text opacity levels. */
  textOpacity: TextOpacityTheme;
  /** Background color for highlighted/hovered items. */
  highlightBackgroundColor: string;
  /** Text color for highlighted/hovered items. */
  highlightTextColor: string;
  /** Default border color. */
  borderColor: string;
  /**
   * Background color tiers for visual depth.
   * Provides page, surface, elevated, and code backgrounds.
   */
  backgrounds: BackgroundTiersTheme;
  /**
   * Border color tiers for visual hierarchy.
   * Provides muted, default, and emphasis levels.
   */
  borders: BorderTiersTheme;
}

// =============================================================================
// Typography Theme - Font settings
// =============================================================================

/** Font size variants for general UI elements. */
export interface FontSizeTheme {
  small: string;
  medium: string;
  large: string;
}

/**
 * Heading font sizes following a typographic scale.
 *
 * Common scales: Golden Ratio (1.618), Augmented Fourth (1.414), Major Third (1.25).
 * All designs define h1-h6 sizes for proper document hierarchy.
 */
export interface HeadingFontSizeTheme {
  /** H1 - largest heading (e.g., 2rem). */
  h1: string;
  /** H2 - second level heading. */
  h2: string;
  /** H3 - third level heading. */
  h3: string;
  /** H4 - fourth level heading. */
  h4: string;
  /** H5 - fifth level heading. */
  h5: string;
  /** H6 - smallest heading (often same as body). */
  h6: string;
}

/** Font weight variants. */
export interface FontWeightTheme {
  medium: string;
  bold: string;
}

/**
 * Line height variants for different content types.
 *
 * All designs use tight/normal/relaxed variants:
 * - Tight: Headings, compact UI (1.2-1.4)
 * - Normal: Body text (1.5-1.75)
 * - Relaxed: Long-form reading (1.75-2.0)
 */
export interface LineHeightTheme {
  /** Tight line height for headings and compact content (e.g., 1.3). */
  tight: string;
  /** Normal/body line height for standard text (e.g., 1.6). */
  normal: string;
  /** Relaxed line height for comfortable reading (e.g., 1.9). */
  relaxed: string;
}

/**
 * Font family stacks for different content types.
 *
 * Designs may use different fonts for:
 * - Prose/body: Often serif for readability (Craft) or sans for clarity (Terminal)
 * - Headings: Often sans-serif for modern look
 * - Monospace: Code blocks, inline code
 */
export interface FontFamilyTheme {
  /** Primary prose/body font family. */
  prose: string;
  /** Heading font family (may differ from prose). */
  heading: string;
  /** Monospace font for code. */
  mono: string;
}

/** Typography theme for font-related properties. */
export interface TypographyTheme {
  /** Font family stack (legacy - prefer fontFamilies). */
  fontFamily: string;
  /**
   * Font family stacks for prose, headings, and code.
   * Use this for designs that differentiate heading vs body fonts.
   */
  fontFamilies: FontFamilyTheme;
  /** Font size variants for UI elements. */
  fontSize: FontSizeTheme;
  /** Heading font sizes (h1-h6). */
  headingFontSize: HeadingFontSizeTheme;
  /** Font weight variants. */
  fontWeight: FontWeightTheme;
  /** Base line height multiplier (legacy - prefer lineHeights). */
  lineHeightBase: string;
  /**
   * Line height variants: tight, normal, relaxed.
   * Use this for proper typographic rhythm.
   */
  lineHeights: LineHeightTheme;
}

// =============================================================================
// Input Theme - Form input styling
// =============================================================================

/** Theme properties for input fields and lists. */
export interface InputTheme {
  /** Input field background color. */
  backgroundColor: string;
  /** Input field text color. */
  textColor: string;
  /** Input field placeholder text color. */
  placeholderColor: string;
  /** Input field border color. */
  borderColor: string;
  /** Background color for hovered list items. */
  listItemHoverBackgroundColor: string;
  /** Maximum height for results lists. */
  resultsListMaxHeight: string;
}

// =============================================================================
// Spacing Theme - Layout spacing values
// =============================================================================

/** Spacing values for layout. */
export interface SpacingTheme {
  small: string;
  medium: string;
  large: string;
  xLarge: string;
}

// =============================================================================
// Error Theme - Error state styling (legacy)
// =============================================================================

/** Theme properties for error states. */
export interface ErrorTheme {
  /** Error text color. */
  color: string;
  /** Error border color. */
  borderColor: string;
}

// =============================================================================
// State Theme - All UI state indicators (error, warning, loading, success)
// =============================================================================

/**
 * UI state indicator colors for feedback.
 *
 * All designs need these states for:
 * - Error: Failed operations, broken links
 * - Warning: Loop detection, deprecation notices
 * - Loading: Async operations in progress
 * - Success: Completed operations (optional for some designs)
 */
export interface StateColorsTheme {
  /** Error state - text/icon color (e.g., red/rose). */
  errorColor: string;
  /** Error state - subtle background for containers. */
  errorBackground: string;
  /** Warning state - text/icon color (e.g., amber/yellow). Required for loop detection. */
  warningColor: string;
  /** Warning state - subtle background for containers. */
  warningBackground: string;
  /** Loading state - text/icon color (e.g., muted gray). */
  loadingColor: string;
  /** Success state - text/icon color (optional, e.g., green). */
  successColor?: string;
  /** Success state - subtle background (optional). */
  successBackground?: string;
}

// =============================================================================
// Transitions Theme - Animation timing
// =============================================================================

/** Theme properties for transitions and animations. */
export interface TransitionsTheme {
  /** Short transition duration. */
  durationShort: string;
  /** Default timing function for transitions. */
  timingFunctionDefault: string;
}

// =============================================================================
// Borders Theme - Border styling
// =============================================================================

/** Theme properties for borders. */
export interface BordersTheme {
  /** Default border width. */
  widthDefault: string;
  /** Default border radius. */
  radiusDefault: string;
}

// =============================================================================
// Minimap Theme - Minimap styling
// =============================================================================

/** Theme properties for minimap slider. */
export interface MinimapSliderTheme {
  /** Slider background color. */
  background: string;
  /** Slider hover background color. */
  hoverBackground: string;
}

/** Theme properties for minimap component. */
export interface MinimapTheme {
  /** Minimap background color. */
  background: string;
  /** Minimap slider styling. */
  slider: MinimapSliderTheme;
  /** Minimap foreground opacity. */
  foregroundOpacity: string;
}

// =============================================================================
// Edge Theme - Graph edge styling
// =============================================================================

/** Theme properties for edge stroke colors. */
export interface EdgeStrokeTheme {
  /** Default edge stroke color. */
  default: string;
  /** Emphasized edge stroke color (e.g., for embed relationships). */
  emphasis: string;
  /** Faded edge stroke color (e.g., for less important edges). */
  faded: string;
}

/** Theme properties for edge pattern colors. */
export interface EdgePatternTheme {
  /** Primary pattern color. */
  primary: string;
  /** Secondary pattern color. */
  secondary: string;
}

/** Theme properties for graph edges. */
export interface EdgeTheme {
  /** Edge stroke colors. */
  stroke: EdgeStrokeTheme;
  /** Edge pattern colors. */
  pattern: EdgePatternTheme;
  /** Shadow color for edge decorations. */
  decorationShadow: string;
}

// =============================================================================
// Editor Theme - WYSIWYG editor-specific styling (47 CSS variables)
// =============================================================================

/** Editor text colors. */
export interface EditorTextTheme {
  /** Primary text color. */
  color: string;
  /** Secondary text color (e.g., metadata). */
  secondary: string;
  /** Muted text color (e.g., placeholders). */
  muted: string;
}

/** Editor heading colors. */
export interface EditorHeadingTheme {
  /** Bright/primary heading color (h1, h2). */
  bright: string;
  /** Secondary heading color (h3+). */
  secondary: string;
}

/** Editor link colors. */
export interface EditorLinkTheme {
  /** Default link color. */
  color: string;
  /** Link color on hover. */
  hoverColor: string;
}

/**
 * Wiki link styling.
 *
 * Wiki links have distinct states and may use different styling than regular links.
 * Craft design uses small-caps; Terminal uses syntax highlighting colors.
 */
export interface EditorWikiLinkTheme {
  /** Default text color for resolved wiki links. */
  color: string;
  /** Hover text color. */
  hoverColor: string;
  /** Background color (transparent for most designs). */
  backgroundColor: string;
  /** Hover background color. */
  hoverBackgroundColor: string;
  /** Color for broken/non-existent links. */
  brokenColor: string;
}

/**
 * Editor state indicator colors.
 *
 * Used for wiki link states, transclusion states, and inline feedback.
 */
export interface EditorStateTheme {
  /** Loading indicator color - for async operations. */
  loadingColor: string;
  /** Error text color - for broken links, failed loads. */
  errorColor: string;
  /** Error background color - subtle container background. */
  errorBackground: string;
  /** Warning text color - for loop detection, deprecation. Required for all designs. */
  warningColor: string;
  /** Warning background color - subtle container background. */
  warningBackground: string;
}

/**
 * Defines one side of a border (width + color).
 * Used for per-side border control in tables and transclusions.
 */
export interface BorderEdge {
  readonly width: string;
  readonly color: string;
}

/** Transclusion accent colors for nesting depth. */
export interface EditorTransclusionAccentTheme {
  /** Level 1 accent (primary). */
  primary: string;
  /** Level 2 accent. */
  secondary: string;
  /** Level 3+ accent. */
  tertiary: string;
}

/**
 * Full styling control for the transclusion source pill (note title badge/label).
 * Enables designs ranging from bordered badges to plain scholarly text.
 */
export interface TransclusionSourcePillTheme {
  readonly fontFamily: string;
  readonly fontSize: string;
  readonly fontVariant: string;
  readonly letterSpacing: string;
  readonly color: string;
  readonly hoverColor: string;
  readonly background: string;
  /** Full border shorthand: '1px solid #color' or 'none'. */
  readonly border: string;
  readonly borderRadius: string;
  readonly padding: string;
  /** CSS content for ::before, e.g., '"source: "' or 'none'. */
  readonly prefix: string;
  readonly prefixColor: string;
}

/**
 * Terminal marks: decorative diamonds/squares at the top and bottom of
 * the transclusion left border. Used in the Craft scholarly design.
 */
export interface TransclusionTerminalMarksTheme {
  /** 'block' to show, 'none' to hide. */
  readonly display: string;
  /** Size of each mark (width = height). e.g., '7px'. */
  readonly size: string;
  /** Background color (typically page background for "cut-through" effect). */
  readonly background: string;
  /** Border width of each mark. e.g., '1px'. */
  readonly borderWidth: string;
}

/** Editor transclusion block styling. */
export interface EditorTransclusionTheme {
  // === Legacy fields (KEPT for wikiLink.css, mermaidDiagram.css consumers) ===
  /** Border color. Sets --thorg-editor-transclusion-border (consumed by wikiLink, mermaid). */
  readonly borderColor: string;
  /** Background color. Sets --thorg-editor-transclusion-background (consumed by mermaid). */
  readonly backgroundColor: string;
  /** Header background. Sets --thorg-editor-transclusion-header-background (consumed by wikiLink, mermaid). */
  readonly headerBackground: string;
  /** Card background. Sets --thorg-editor-transclusion-card-bg. */
  readonly cardBackground: string;

  // === Per-side borders (used by transclusion container CSS) ===
  readonly borderTop: BorderEdge;
  readonly borderRight: BorderEdge;
  readonly borderBottom: BorderEdge;
  readonly borderLeft: BorderEdge;

  // === Appearance ===
  readonly borderRadius: string;
  readonly boxShadow: string;
  readonly background: string;
  readonly padding: string;

  /** Accent colors for nesting depth. */
  readonly accent: EditorTransclusionAccentTheme;

  /** Controls visibility of gradient line decorations. 'flex' to show, 'none' to hide. */
  readonly headerLineDisplay: string;

  /** Source pill styling. */
  readonly sourcePill: TransclusionSourcePillTheme;

  /** Terminal marks - decorative marks at border endpoints. */
  readonly terminalMarks: TransclusionTerminalMarksTheme;
}

/** Editor table styling. */
export interface EditorTableTheme {
  /** Table control button color. */
  controlColor: string;
  /** Table control hover color. */
  controlHoverColor: string;
  /** Table control size. */
  controlSize: string;
  /** Table control button size. */
  controlBtnSize: string;
  /** Table control border radius. */
  controlBorderRadius: string;
  /** Table right margin. */
  marginRight: string;
  /** Table border radius. */
  borderRadius: string;
  /** Outer border width. */
  outerBorderWidth: string;
  /** Outer border color. */
  outerBorderColor: string;
  /** Header background color. */
  headerBackground: string;
  /** Header text color. */
  headerColor: string;
  /** Header font weight. */
  headerWeight: string;
  /** Header bottom border (header-to-body separator). */
  readonly headerBorderBottom: BorderEdge;
  /** Header right border (column separator). */
  readonly headerBorderRight: BorderEdge;
  /** Cell text color. */
  cellColor: string;
  /** Cell vertical padding. */
  cellPaddingVertical: string;
  /** Cell horizontal padding. */
  cellPaddingHorizontal: string;
  /** Cell bottom border (row separator). */
  readonly cellBorderBottom: BorderEdge;
  /** Cell right border (column separator). */
  readonly cellBorderRight: BorderEdge;
  /** Row hover background color. */
  rowHoverBackground: string;
  /** Table font size. */
  fontSize: string;
}

/** Editor-specific typography. */
export interface EditorTypographyTheme {
  /** Editor font family. */
  fontFamily: string;
  /** Small font size. */
  fontSizeSmall: string;
}

/** Editor-specific spacing. */
export interface EditorSpacingTheme {
  /** Extra small spacing. */
  xs: string;
  /** Small spacing. */
  sm: string;
  /** Medium spacing. */
  md: string;
  /** Content area padding. */
  contentPadding: string;
}

/** Editor-specific border properties. */
export interface EditorBordersTheme {
  /** Default border radius. */
  radius: string;
  /** Default border width. */
  width: string;
}

/** Editor-specific transition properties. */
export interface EditorTransitionsTheme {
  /** Default transition duration. */
  duration: string;
}

/**
 * Blockquote styling.
 *
 * Used for quoted content. Most designs use left border treatment.
 */
export interface EditorBlockquoteTheme {
  /** Border color (typically left border). */
  borderColor: string;
  /** Border width (left border). */
  borderWidth: string;
  /** Background color (often transparent). */
  backgroundColor: string;
  /** Text color (often secondary/muted). */
  textColor: string;
}

/**
 * Code block styling (inline and fenced).
 *
 * All designs need distinct code styling for technical content.
 */
export interface EditorCodeTheme {
  /** Background color for code blocks. */
  background: string;
  /** Text color for code. */
  textColor: string;
  /** Border color for code blocks. */
  borderColor: string;
}

/**
 * Highlight/mark styling for emphasized text.
 */
export interface EditorMarkTheme {
  /** Background color for highlighted text. */
  backgroundColor: string;
  /** Text color for highlighted text (may be same as body). */
  textColor: string;
}

// =============================================================================
// Design-Specific Extensions (Optional)
// =============================================================================

/**
 * Reference colors for transclusion source attribution.
 *
 * Used by Craft design for "golden marginalia" aesthetic.
 * Other designs may use accent colors instead.
 */
export interface ReferenceColorsTheme {
  /** Primary reference color (e.g., warm gold). */
  color: string;
  /** Hover state. */
  hoverColor: string;
  /** Muted/subtle background. */
  mutedBackground: string;
}

/**
 * Accent colors with multiple intensity levels.
 *
 * Common across designs for links, highlights, and interactive elements.
 */
export interface AccentColorsTheme {
  /** Primary accent color. */
  primary: string;
  /** Hover state for accent. */
  hover: string;
  /** Muted accent for subtle emphasis. */
  muted: string;
  /** Faint accent for backgrounds (very low opacity). */
  faint: string;
}

/**
 * Letter spacing variants for typographic control.
 *
 * Craft design uses these extensively; other designs may not need them.
 */
export interface LetterSpacingTheme {
  /** Tight tracking for headings (e.g., -0.02em). */
  tight: string;
  /** Normal tracking (0). */
  normal: string;
  /** Wide tracking for small caps/labels (e.g., 0.05em). */
  wide: string;
}

/**
 * Design-specific extensions for properties not common across all designs.
 *
 * These are OPTIONAL - each design chooses which extensions to populate:
 * - Craft: Uses `reference`, `accent`, `letterSpacing`
 * - Terminal: May use `syntaxColors` (future)
 * - Synthwave: May use `glow` effects (future)
 *
 * ## CSS Fallback Requirement
 * Since these are optional, CSS MUST provide fallbacks:
 * ```css
 * color: var(--accent-primary, var(--link-color));
 * text-shadow: var(--glow-effect, none);
 * ```
 *
 * ## JS Hook Behavior
 * The JS hook only sets CSS variables for extensions that are present.
 * Unset extensions = no CSS variable pollution.
 */
export interface DesignExtensionsTheme {
  /** Reference colors for transclusion attribution (Craft-style golden marginalia). */
  reference?: ReferenceColorsTheme;
  /** Accent colors with intensity variants. */
  accent?: AccentColorsTheme;
  /** Letter spacing variants for fine typographic control. */
  letterSpacing?: LetterSpacingTheme;
}

/** Complete editor theme properties for WYSIWYG editor. */
export interface EditorTheme {
  /** Editor background color. */
  background: string;
  /** Surface color for elevated elements. */
  surfaceDark: string;
  /** Text colors. */
  text: EditorTextTheme;
  /** Heading colors. */
  heading: EditorHeadingTheme;
  /** Link colors (regular markdown links). */
  link: EditorLinkTheme;
  /** Wiki link colors and states. */
  wikiLink: EditorWikiLinkTheme;
  /** State indicator colors (loading, error, warning). */
  state: EditorStateTheme;
  /** Transclusion block styling. */
  transclusion: EditorTransclusionTheme;
  /** Table styling. */
  table: EditorTableTheme;
  /** Blockquote styling. */
  blockquote: EditorBlockquoteTheme;
  /** Code block styling (inline and fenced). */
  code: EditorCodeTheme;
  /** Highlight/mark styling. */
  mark: EditorMarkTheme;
  /** Editor-specific typography. */
  typography: EditorTypographyTheme;
  /** Editor-specific spacing. */
  spacing: EditorSpacingTheme;
  /** Editor-specific borders. */
  borders: EditorBordersTheme;
  /** Editor-specific transitions. */
  transitions: EditorTransitionsTheme;
}

// =============================================================================
// Root Theme Properties
// =============================================================================

/**
 * Complete theme properties for UI components.
 *
 * Organized into logical groups:
 * - **core**: Fundamental colors, backgrounds, borders
 * - **typography**: Font families, sizes, weights, line heights
 * - **state**: Error, warning, loading, success indicators
 * - **input**: Form input styling
 * - **spacing**: Layout spacing values
 * - **error**: Error state styling (legacy - prefer state)
 * - **transitions**: Animation timing
 * - **borders**: Border styling
 * - **minimap**: Minimap component styling
 * - **edge**: Graph edge styling
 * - **editor**: WYSIWYG editor styling
 * - **designExtensions**: Optional design-specific properties
 *
 * ## Design Support
 * This interface supports multiple design approaches:
 * - Craft: Artisanal typography, serif prose, golden references
 * - Terminal: Developer-first, monospace, syntax colors
 * - Nord: Arctic calm, cool blues, Scandinavian minimalism
 * - (and more...)
 */
export interface ThemeProperties {
  /** Core theme - fundamental colors, backgrounds, borders. */
  core: CoreTheme;
  /** Typography theme - font families, sizes, line heights. */
  typography: TypographyTheme;
  /** State colors - error, warning, loading, success indicators. */
  state: StateColorsTheme;
  /** Input theme - form input styling. */
  input: InputTheme;
  /** Spacing theme - layout spacing values. */
  spacing: SpacingTheme;
  /** Error theme - error state styling (legacy - prefer state). */
  error: ErrorTheme;
  /** Transitions theme - animation timing. */
  transitions: TransitionsTheme;
  /** Borders theme - border styling. */
  borders: BordersTheme;
  /** Minimap theme - minimap component styling. */
  minimap: MinimapTheme;
  /** Edge theme - graph edge styling. */
  edge: EdgeTheme;
  /** Editor theme - WYSIWYG editor styling. */
  editor: EditorTheme;
  /** Design-specific extensions (optional). */
  designExtensions?: DesignExtensionsTheme;
}
