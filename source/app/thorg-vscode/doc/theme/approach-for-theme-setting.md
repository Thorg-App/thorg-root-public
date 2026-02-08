# Approach for Theme Setting

This document specifies the approach for setting theme properties across the Thorg WYSIWYG editor and related UI components.

## Overview

Thorg supports multiple design approaches (Craft, Terminal, Nord, Synthwave, etc.) through a **unified `ThemeProperties` interface** with optional design-specific extensions.

## Core Principles

### 1. Unified Structure with Optional Extensions

```
ThemeProperties (unified)
├── core (required)           → backgrounds, borders, text colors
├── typography (required)     → fonts, sizes, line heights
├── state (required)          → error, warning, loading colors
├── editor (required)         → WYSIWYG-specific styling
└── designExtensions (optional) → design-specific properties
    ├── accent?               → Craft, Terminal may use
    ├── reference?            → Craft uses for golden marginalia
    ├── letterSpacing?        → Craft uses for typography control
    ├── glow?                 → Synthwave may use (future)
    └── syntaxColors?         → Terminal may use (future)
```

### 2. Required vs Optional Properties

| Property Type | Type Definition | JS Behavior | CSS Behavior |
|---------------|-----------------|-------------|--------------|
| **Required** | No `?` suffix | ALWAYS sets CSS variable | `var(--prop)` - no fallback needed |
| **Optional** | Has `?` suffix | ONLY sets if present | `var(--prop, fallback)` - MUST use fallback |

### 3. JS Owns All Theme Values

The JavaScript theme hook is the **single source of truth** for all CSS variable values:

- **Required properties**: JS always sets them (type system guarantees they exist)
- **Optional properties**: JS only sets if the value is present (prevents namespace pollution)

This approach:
- Keeps themes clean (Craft doesn't pollute with glow variables)
- Provides compile-time safety for required properties
- Makes debugging easier (one place to check)

## Implementation Flow

```
┌─────────────────────┐     ┌──────────────────────┐     ┌─────────────────────┐
│   ThemeProperties   │     │    React Hook        │     │   CSS Variables     │
│   (typed object)    │ ──► │    (applies theme)   │ ──► │   (on DOM :root)    │
└─────────────────────┘     └──────────────────────┘     └─────────────────────┘
```

### Step 1: Define Theme Object

```typescript
const craftTheme: ThemeProperties = {
  // Required - must be provided
  core: {
    backgroundColor: '#1a1b1e',
    textColor: '#d8dce3',
    backgrounds: { page: '#1a1b1e', surface: '#222428', ... },
    borders: { muted: '#2d2f35', default: '#3d4048', emphasis: '#4a4d55' },
  },
  typography: { ... },
  state: { errorColor: '#cf6679', warningColor: '#c9a962', ... },
  editor: { ... },

  // Optional - Craft uses these, other designs may not
  designExtensions: {
    reference: { color: '#b8a07a', hoverColor: '#d4bc96', ... },
    accent: { primary: '#6b8cce', hover: '#8ba3db', ... },
    letterSpacing: { tight: '-0.02em', normal: '0', wide: '0.05em' },
  },
};
```

### Step 2: Apply Theme via JS Hook

```typescript
function applyTheme(theme: ThemeProperties) {
  const root = document.documentElement;

  // =========================================================================
  // REQUIRED - Always set (type guarantees these exist)
  // =========================================================================
  root.style.setProperty('--bg-page', theme.core.backgrounds.page);
  root.style.setProperty('--text-color', theme.core.textColor);
  root.style.setProperty('--error-color', theme.state.errorColor);
  // ... all required properties

  // =========================================================================
  // OPTIONAL - Only set if present (no pollution)
  // =========================================================================
  if (theme.designExtensions?.accent) {
    root.style.setProperty('--accent-primary', theme.designExtensions.accent.primary);
    root.style.setProperty('--accent-hover', theme.designExtensions.accent.hover);
  }
  // If accent not present, --accent-primary is simply never set

  if (theme.designExtensions?.glow) {
    root.style.setProperty('--glow-neon', theme.designExtensions.glow.neonPink);
  }
  // Craft doesn't set glow, so these variables don't exist for Craft
}
```

### Step 3: CSS Uses Appropriate Patterns

```css
/* Required properties - direct use, no fallback needed */
.editor {
  background: var(--bg-page);
  color: var(--text-color);
}

/* Optional properties - MUST use fallbacks */
.wiki-link {
  /* Falls back to link color if accent not defined */
  color: var(--accent-primary, var(--link-color));
}

.synthwave-element {
  /* Falls back to "none" if glow not defined */
  text-shadow: var(--glow-neon, none);
}

.fancy-border {
  /* Falls back to transparent if glow-color not defined */
  border-color: var(--glow-color, transparent);
}
```

## CSS Fallback Patterns

| Scenario | Fallback Pattern | Example |
|----------|------------------|---------|
| Fall back to another variable | `var(--optional, var(--fallback))` | `var(--accent-primary, var(--link-color))` |
| Fall back to "off" state | `var(--optional, none)` | `text-shadow: var(--glow, none)` |
| Fall back to invisible | `var(--optional, transparent)` | `border-color: var(--glow-border, transparent)` |
| Fall back to zero | `var(--optional, 0)` | `letter-spacing: var(--tracking-wide, 0)` |

## Design-Specific Extensions

Each design chooses which extensions to populate:

| Design | Extensions Used | Not Used |
|--------|-----------------|----------|
| **Craft** | `reference`, `accent`, `letterSpacing` | `glow`, `syntaxColors` |
| **Terminal** | `accent`, `syntaxColors` (future) | `reference`, `glow` |
| **Synthwave** | `accent`, `glow` (future) | `reference`, `letterSpacing` |
| **Nord** | `accent` | Most others |

## User Custom Themes

When users provide custom themes:

1. User provides partial theme (possibly just color overrides)
2. System merges with base theme defaults
3. Result is a complete `ThemeProperties` object
4. Hook applies the merged theme

```typescript
function createTheme(
  base: ThemeProperties,           // Built-in design (e.g., Craft)
  userOverrides?: DeepPartial<ThemeProperties>  // User customizations
): ThemeProperties {
  return deepMerge(base, userOverrides);
}

// Usage
const userTheme = createTheme(CRAFT_THEME, {
  core: { backgroundColor: '#0d1117' }  // User wants darker background
});
```

## Benefits of This Approach

| Benefit | How It's Achieved |
|---------|-------------------|
| **Type Safety** | Required properties enforced at compile time |
| **No Pollution** | Optional properties only set if used |
| **Single Source of Truth** | JS hook owns all CSS variable logic |
| **Easy Debugging** | One place to check theme values |
| **Design Flexibility** | Each design chooses its extensions |
| **User Customization** | Deep merge onto base themes |
| **CSS Simplicity** | Required props use simple `var()`, optional use fallbacks |

## References

- `ThemeProperties.ts` - Type definitions
- `1_craft-design-showcase.html` - Reference implementation
- Industry best practices: [CSS-Tricks](https://css-tricks.com/theming-with-variables-globals-and-locals/), [Smashing Magazine](https://www.smashingmagazine.com/2018/05/css-custom-properties-strategy-guide/)
