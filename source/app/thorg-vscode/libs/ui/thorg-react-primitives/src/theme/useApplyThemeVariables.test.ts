import { renderHook } from '@testing-library/react';
import { describe, it, expect, beforeEach } from 'vitest';
import type { ThemeProperties } from '@thorg/core-data-only';
import { useApplyThemeVariables } from './useApplyThemeVariables';
import { PreSetThemes } from './PreSetThemes';

/**
 * Reads a CSS custom property value from the document root.
 */
function getCssVar(name: string): string {
  return document.documentElement.style.getPropertyValue(name);
}

/**
 * Extension CSS variables that must be cleared between tests to verify
 * that the hook does not pollute `:root` when extensions are absent/partial.
 */
const EXTENSION_CSS_VARS_TO_CLEAR = [
  '--thorg-ext-accent-primary',
  '--thorg-ext-ref-color',
  '--thorg-ext-ls-tight',
] as const;

/**
 * Removes extension CSS variables from the document root.
 * Used to ensure a clean slate before testing optional extension behavior.
 */
function clearExtensionCssVars(): void {
  for (const varName of EXTENSION_CSS_VARS_TO_CLEAR) {
    document.documentElement.style.removeProperty(varName);
  }
}

/**
 * Creates a ThemeProperties without designExtensions by spreading Craft
 * and explicitly setting designExtensions to undefined.
 */
function createThemeWithoutExtensions(): ThemeProperties {
  return { ...PreSetThemes.Craft, designExtensions: undefined };
}

/**
 * Creates a ThemeProperties with only accent in designExtensions (no reference, no letterSpacing).
 */
function createThemeWithPartialExtensions(): ThemeProperties {
  return {
    ...PreSetThemes.Craft,
    designExtensions: {
      accent: PreSetThemes.Craft.designExtensions?.accent,
    },
  };
}

/**
 * Creates a ThemeProperties with successColor and successBackground populated.
 */
function createThemeWithSuccessState(): ThemeProperties {
  return {
    ...PreSetThemes.Craft,
    state: {
      ...PreSetThemes.Craft.state,
      successColor: '#4caf50',
      successBackground: 'rgba(76, 175, 80, 0.1)',
    },
  };
}

describe('useApplyThemeVariables', () => {
  describe('GIVEN a complete ThemeProperties with designExtensions (Craft theme)', () => {
    describe('WHEN the hook is rendered', () => {
      beforeEach(() => {
        renderHook(() => useApplyThemeVariables(PreSetThemes.Craft));
      });

      it('THEN sets core CSS variables on document root', () => {
        expect(getCssVar('--thorg-core-bg')).toBe('#1a1b1e');
        expect(getCssVar('--thorg-core-text-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-core-text-opacity-secondary')).toBe('0.7');
        expect(getCssVar('--thorg-core-text-opacity-tertiary')).toBe('0.5');
        expect(getCssVar('--thorg-core-highlight-bg')).toBe('rgba(107, 140, 206, 0.08)');
        expect(getCssVar('--thorg-core-highlight-text')).toBe('#f0f2f5');
        expect(getCssVar('--thorg-core-border-color')).toBe('#3d4048');
        expect(getCssVar('--thorg-core-bg-page')).toBe('#1a1b1e');
        expect(getCssVar('--thorg-core-bg-surface')).toBe('#222428');
        expect(getCssVar('--thorg-core-bg-elevated')).toBe('#222428');
        expect(getCssVar('--thorg-core-bg-code')).toBe('#1e1f23');
        expect(getCssVar('--thorg-core-border-muted')).toBe('#2d2f35');
        expect(getCssVar('--thorg-core-border-default')).toBe('#3d4048');
        expect(getCssVar('--thorg-core-border-emphasis')).toBe('#4a4d55');
      });

      it('THEN sets typography CSS variables', () => {
        expect(getCssVar('--thorg-typo-font-family')).toBe('"Charter", "Georgia", "Cambria", "Times New Roman", serif');
        expect(getCssVar('--thorg-typo-ff-prose')).toBe('"Charter", "Georgia", "Cambria", "Times New Roman", serif');
        expect(getCssVar('--thorg-typo-ff-heading')).toBe('"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif');
        expect(getCssVar('--thorg-typo-ff-mono')).toBe('"JetBrains Mono", "Fira Code", "Source Code Pro", "Consolas", monospace');
        expect(getCssVar('--thorg-typo-font-size-small')).toBe('0.875rem');
        expect(getCssVar('--thorg-typo-font-size-medium')).toBe('1rem');
        expect(getCssVar('--thorg-typo-font-size-large')).toBe('1.125rem');
        expect(getCssVar('--thorg-typo-heading-h1')).toBe('2rem');
        expect(getCssVar('--thorg-typo-heading-h2')).toBe('1.602rem');
        expect(getCssVar('--thorg-typo-heading-h3')).toBe('1.414rem');
        expect(getCssVar('--thorg-typo-heading-h4')).toBe('1.266rem');
        expect(getCssVar('--thorg-typo-heading-h5')).toBe('1.125rem');
        expect(getCssVar('--thorg-typo-heading-h6')).toBe('1rem');
        expect(getCssVar('--thorg-typo-font-weight-medium')).toBe('500');
        expect(getCssVar('--thorg-typo-font-weight-bold')).toBe('600');
        expect(getCssVar('--thorg-typo-line-height-base')).toBe('1.75');
        expect(getCssVar('--thorg-typo-lh-tight')).toBe('1.3');
        expect(getCssVar('--thorg-typo-lh-normal')).toBe('1.75');
        expect(getCssVar('--thorg-typo-lh-relaxed')).toBe('1.9');
      });

      it('THEN sets state CSS variables', () => {
        expect(getCssVar('--thorg-state-error-color')).toBe('#cf6679');
        expect(getCssVar('--thorg-state-error-bg')).toBe('rgba(207, 102, 121, 0.1)');
        expect(getCssVar('--thorg-state-warning-color')).toBe('#c9a962');
        expect(getCssVar('--thorg-state-warning-bg')).toBe('rgba(201, 169, 98, 0.1)');
        expect(getCssVar('--thorg-state-loading-color')).toBe('#5a5d66');
      });

      it('THEN sets input CSS variables', () => {
        expect(getCssVar('--thorg-input-bg')).toBe('#222428');
        expect(getCssVar('--thorg-input-text-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-input-placeholder-color')).toBe('#6b7280');
        expect(getCssVar('--thorg-input-border-color')).toBe('#3d4048');
        expect(getCssVar('--thorg-input-list-hover-bg')).toBe('rgba(107, 140, 206, 0.08)');
        expect(getCssVar('--thorg-input-results-max-height')).toBe('300px');
      });

      it('THEN sets spacing CSS variables', () => {
        expect(getCssVar('--thorg-spacing-small')).toBe('0.5rem');
        expect(getCssVar('--thorg-spacing-medium')).toBe('1rem');
        expect(getCssVar('--thorg-spacing-large')).toBe('1.5rem');
        expect(getCssVar('--thorg-spacing-x-large')).toBe('2rem');
      });

      it('THEN sets error CSS variables', () => {
        expect(getCssVar('--thorg-error-color')).toBe('#cf6679');
        expect(getCssVar('--thorg-error-border-color')).toBe('#cf6679');
      });

      it('THEN sets transition CSS variables', () => {
        expect(getCssVar('--thorg-transition-duration-short')).toBe('200ms');
        expect(getCssVar('--thorg-transition-timing-default')).toBe('ease');
      });

      it('THEN sets border CSS variables', () => {
        expect(getCssVar('--thorg-border-width-default')).toBe('1px');
        expect(getCssVar('--thorg-border-radius-default')).toBe('3px');
      });

      it('THEN sets minimap CSS variables', () => {
        expect(getCssVar('--thorg-minimap-bg')).toBe('#15161a');
        expect(getCssVar('--thorg-minimap-slider-bg')).toBe('rgba(107, 140, 206, 0.2)');
        expect(getCssVar('--thorg-minimap-slider-hover-bg')).toBe('rgba(107, 140, 206, 0.3)');
        expect(getCssVar('--thorg-minimap-fg-opacity')).toBe('0.7');
      });

      it('THEN sets edge CSS variables', () => {
        expect(getCssVar('--thorg-edge-stroke-default')).toBe('#6b8cce');
        expect(getCssVar('--thorg-edge-stroke-emphasis')).toBe('#b8a07a');
        expect(getCssVar('--thorg-edge-stroke-faded')).toBe('#3d4048');
        expect(getCssVar('--thorg-edge-pattern-primary')).toBe('#6b8cce');
        expect(getCssVar('--thorg-edge-pattern-secondary')).toBe('#b8a07a');
        expect(getCssVar('--thorg-edge-decoration-shadow')).toBe('rgba(0, 0, 0, 0.3)');
      });

      it('THEN sets editor text, heading, and link CSS variables (preserving existing names)', () => {
        expect(getCssVar('--thorg-editor-text-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-editor-text-secondary')).toBe('#9ca3af');
        expect(getCssVar('--thorg-editor-text-muted')).toBe('#6b7280');
        expect(getCssVar('--thorg-editor-background')).toBe('#1a1b1e');
        expect(getCssVar('--thorg-editor-surface-dark')).toBe('#15161a');
        expect(getCssVar('--thorg-editor-heading-bright')).toBe('#f0f2f5');
        expect(getCssVar('--thorg-editor-heading-secondary')).toBe('#d8dce3');
        expect(getCssVar('--thorg-editor-link-color')).toBe('#6b8cce');
        expect(getCssVar('--thorg-editor-link-hover-color')).toBe('#8ba3db');
      });

      it('THEN sets editor state CSS variables', () => {
        expect(getCssVar('--thorg-editor-loading-color')).toBe('#5a5d66');
        expect(getCssVar('--thorg-editor-error-color')).toBe('#cf6679');
        expect(getCssVar('--thorg-editor-error-background')).toBe('rgba(207, 102, 121, 0.1)');
        expect(getCssVar('--thorg-editor-warning-color')).toBe('#c9a962');
        expect(getCssVar('--thorg-editor-warning-background')).toBe('rgba(201, 169, 98, 0.1)');
      });

      it('THEN sets editor transclusion CSS variables', () => {
        expect(getCssVar('--thorg-editor-transclusion-border')).toBe('#3d4048');
        expect(getCssVar('--thorg-editor-transclusion-background')).toBe('transparent');
        expect(getCssVar('--thorg-editor-transclusion-header-background')).toBe('transparent');
        expect(getCssVar('--thorg-editor-transclusion-card-bg')).toBe('transparent');
        expect(getCssVar('--thorg-editor-transclusion-accent')).toBe('#3d4048');
        expect(getCssVar('--thorg-editor-transclusion-accent-secondary')).toBe('#4a4d55');
        expect(getCssVar('--thorg-editor-transclusion-accent-tertiary')).toBe('#2d2f35');
      });

      it('THEN sets editor table CSS variables (preserving existing names)', () => {
        expect(getCssVar('--thorg-table-control-color')).toBe('#6b7280');
        expect(getCssVar('--thorg-table-control-hover-color')).toBe('#9ca3af');
        expect(getCssVar('--thorg-table-control-size')).toBe('24px');
        expect(getCssVar('--thorg-table-control-btn-size')).toBe('20px');
        expect(getCssVar('--thorg-table-control-border-radius')).toBe('3px');
        expect(getCssVar('--thorg-table-margin-right')).toBe('0');
        expect(getCssVar('--thorg-table-border-radius')).toBe('0');
        expect(getCssVar('--thorg-table-outer-border-width')).toBe('0');
        expect(getCssVar('--thorg-table-outer-border-color')).toBe('transparent');
        expect(getCssVar('--thorg-table-header-bg')).toBe('transparent');
        expect(getCssVar('--thorg-table-header-color')).toBe('#f0f2f5');
        expect(getCssVar('--thorg-table-header-weight')).toBe('600');
        expect(getCssVar('--thorg-table-cell-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-table-cell-padding-vertical')).toBe('0.6em');
        expect(getCssVar('--thorg-table-cell-padding-horizontal')).toBe('1.5em');
        expect(getCssVar('--thorg-table-row-hover-bg')).toBe('rgba(107, 140, 206, 0.08)');
        expect(getCssVar('--thorg-table-font-size')).toBe('0.875rem');
      });

      it('THEN sets per-side header border variables for Craft scholarly tables', () => {
        expect(getCssVar('--thorg-table-header-border-bottom-width')).toBe('2px');
        expect(getCssVar('--thorg-table-header-border-bottom-color')).toBe('#3d4048');
        expect(getCssVar('--thorg-table-header-border-right-width')).toBe('0');
        expect(getCssVar('--thorg-table-header-border-right-color')).toBe('transparent');
      });

      it('THEN sets per-side cell border variables for Craft scholarly tables', () => {
        expect(getCssVar('--thorg-table-cell-border-bottom-width')).toBe('1px');
        expect(getCssVar('--thorg-table-cell-border-bottom-color')).toBe('#2d2f35');
        expect(getCssVar('--thorg-table-cell-border-right-width')).toBe('0');
        expect(getCssVar('--thorg-table-cell-border-right-color')).toBe('transparent');
      });

      it('THEN sets transclusion per-side border variables', () => {
        expect(getCssVar('--thorg-transclusion-border-top-width')).toBe('0');
        expect(getCssVar('--thorg-transclusion-border-top-color')).toBe('transparent');
        expect(getCssVar('--thorg-transclusion-border-left-width')).toBe('1px');
        expect(getCssVar('--thorg-transclusion-border-left-color')).toBe('#3d4048');
      });

      it('THEN sets transclusion appearance variables', () => {
        expect(getCssVar('--thorg-transclusion-border-radius')).toBe('0');
        expect(getCssVar('--thorg-transclusion-box-shadow')).toBe('none');
        expect(getCssVar('--thorg-transclusion-background')).toBe('transparent');
        expect(getCssVar('--thorg-transclusion-padding')).toBe('1em 0 1em 1.5em');
        expect(getCssVar('--thorg-transclusion-header-line-display')).toBe('none');
      });

      it('THEN sets transclusion source pill variables', () => {
        expect(getCssVar('--thorg-transclusion-pill-font-variant')).toBe('small-caps');
        expect(getCssVar('--thorg-transclusion-pill-color')).toBe('#b8a07a');
        expect(getCssVar('--thorg-transclusion-pill-background')).toBe('transparent');
        expect(getCssVar('--thorg-transclusion-pill-border')).toBe('none');
        expect(getCssVar('--thorg-transclusion-pill-prefix')).toBe('"source: "');
        expect(getCssVar('--thorg-transclusion-pill-prefix-color')).toBe('#6b7280');
      });

      it('THEN sets transclusion terminal marks variables', () => {
        expect(getCssVar('--thorg-transclusion-terminal-display')).toBe('block');
        expect(getCssVar('--thorg-transclusion-terminal-size')).toBe('7px');
        expect(getCssVar('--thorg-transclusion-terminal-background')).toBe('#1a1b1e');
        expect(getCssVar('--thorg-transclusion-terminal-border-width')).toBe('1px');
      });

      it('THEN still sets legacy transclusion variables (for wikiLink/mermaid consumers)', () => {
        expect(getCssVar('--thorg-editor-transclusion-border')).toBe('#3d4048');
        expect(getCssVar('--thorg-editor-transclusion-background')).toBe('transparent');
        expect(getCssVar('--thorg-editor-transclusion-header-background')).toBe('transparent');
        expect(getCssVar('--thorg-editor-transclusion-card-bg')).toBe('transparent');
      });

      it('THEN sets blockquote border-width variable', () => {
        expect(getCssVar('--thorg-editor-blockquote-border-width')).toBe('3px');
      });

      it('THEN sets editor wikiLink CSS variables', () => {
        expect(getCssVar('--thorg-editor-wikilink-color')).toBe('#6b8cce');
        expect(getCssVar('--thorg-editor-wikilink-hover-color')).toBe('#8ba3db');
        expect(getCssVar('--thorg-editor-wikilink-bg')).toBe('transparent');
        expect(getCssVar('--thorg-editor-wikilink-hover-bg')).toBe('transparent');
        expect(getCssVar('--thorg-editor-wikilink-broken-color')).toBe('#cf6679');
      });

      it('THEN sets editor blockquote CSS variables', () => {
        expect(getCssVar('--thorg-editor-blockquote-border-color')).toBe('#3d4048');
        expect(getCssVar('--thorg-editor-blockquote-bg')).toBe('transparent');
        expect(getCssVar('--thorg-editor-blockquote-text-color')).toBe('#9ca3af');
      });

      it('THEN sets editor code CSS variables', () => {
        expect(getCssVar('--thorg-editor-code-bg')).toBe('#1e1f23');
        expect(getCssVar('--thorg-editor-code-text-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-editor-code-border-color')).toBe('#2d2f35');
      });

      it('THEN sets editor mark CSS variables', () => {
        expect(getCssVar('--thorg-editor-mark-bg')).toBe('rgba(184, 160, 122, 0.15)');
        expect(getCssVar('--thorg-editor-mark-text-color')).toBe('#f0f2f5');
      });

      it('THEN sets editor typography, spacing, border, and transition CSS variables', () => {
        expect(getCssVar('--thorg-editor-font-family')).toBe('"Charter", "Georgia", "Cambria", "Times New Roman", serif');
        expect(getCssVar('--thorg-editor-font-size-small')).toBe('0.875rem');
        expect(getCssVar('--thorg-editor-spacing-xs')).toBe('0.25rem');
        expect(getCssVar('--thorg-editor-spacing-sm')).toBe('0.5rem');
        expect(getCssVar('--thorg-editor-spacing-md')).toBe('1rem');
        expect(getCssVar('--thorg-editor-content-padding')).toBe('1.5rem');
        expect(getCssVar('--thorg-editor-border-radius')).toBe('3px');
        expect(getCssVar('--thorg-editor-border-width')).toBe('1px');
        expect(getCssVar('--thorg-editor-transition-duration')).toBe('200ms');
      });

      it('THEN sets design extension accent CSS variables', () => {
        expect(getCssVar('--thorg-ext-accent-primary')).toBe('#6b8cce');
        expect(getCssVar('--thorg-ext-accent-hover')).toBe('#8ba3db');
        expect(getCssVar('--thorg-ext-accent-muted')).toBe('#3d4a66');
        expect(getCssVar('--thorg-ext-accent-faint')).toBe('rgba(107, 140, 206, 0.08)');
      });

      it('THEN sets design extension reference CSS variables', () => {
        expect(getCssVar('--thorg-ext-ref-color')).toBe('#b8a07a');
        expect(getCssVar('--thorg-ext-ref-hover')).toBe('#d4bc96');
        expect(getCssVar('--thorg-ext-ref-muted-bg')).toBe('rgba(184, 160, 122, 0.15)');
      });

      it('THEN sets design extension letterSpacing CSS variables', () => {
        expect(getCssVar('--thorg-ext-ls-tight')).toBe('-0.02em');
        expect(getCssVar('--thorg-ext-ls-normal')).toBe('0');
        expect(getCssVar('--thorg-ext-ls-wide')).toBe('0.05em');
      });
    });
  });

  describe('GIVEN a ThemeProperties WITHOUT designExtensions', () => {
    describe('WHEN the hook is rendered', () => {
      beforeEach(() => {
        clearExtensionCssVars();
        renderHook(() => useApplyThemeVariables(createThemeWithoutExtensions()));
      });

      it('THEN sets all required CSS variables', () => {
        expect(getCssVar('--thorg-core-bg')).toBe('#1a1b1e');
        expect(getCssVar('--thorg-editor-text-color')).toBe('#d8dce3');
        expect(getCssVar('--thorg-edge-stroke-default')).toBe('#6b8cce');
      });

      it('THEN does NOT set --thorg-ext-accent-primary (no pollution)', () => {
        expect(getCssVar('--thorg-ext-accent-primary')).toBe('');
      });

      it('THEN does NOT set --thorg-ext-ref-color (no pollution)', () => {
        expect(getCssVar('--thorg-ext-ref-color')).toBe('');
      });

      it('THEN does NOT set --thorg-ext-ls-tight (no pollution)', () => {
        expect(getCssVar('--thorg-ext-ls-tight')).toBe('');
      });
    });
  });

  describe('GIVEN a ThemeProperties with partial designExtensions (only accent)', () => {
    describe('WHEN the hook is rendered', () => {
      beforeEach(() => {
        clearExtensionCssVars();
        renderHook(() => useApplyThemeVariables(createThemeWithPartialExtensions()));
      });

      it('THEN sets accent CSS variables', () => {
        expect(getCssVar('--thorg-ext-accent-primary')).toBe('#6b8cce');
      });

      it('THEN does NOT set reference CSS variables', () => {
        expect(getCssVar('--thorg-ext-ref-color')).toBe('');
      });

      it('THEN does NOT set letterSpacing CSS variables', () => {
        expect(getCssVar('--thorg-ext-ls-tight')).toBe('');
      });
    });
  });

  describe('GIVEN a theme change', () => {
    it('WHEN re-rendered with a different theme THEN updates CSS variables', () => {
      const altTheme: ThemeProperties = {
        ...PreSetThemes.Craft,
        core: { ...PreSetThemes.Craft.core, backgroundColor: '#ffffff' },
      };

      const { rerender } = renderHook(
        ({ theme }) => useApplyThemeVariables(theme),
        { initialProps: { theme: PreSetThemes.Craft } },
      );

      expect(getCssVar('--thorg-core-bg')).toBe('#1a1b1e');

      rerender({ theme: altTheme });

      expect(getCssVar('--thorg-core-bg')).toBe('#ffffff');
    });
  });

  describe('GIVEN optional state.successColor is present', () => {
    it('WHEN the hook is rendered THEN sets --thorg-state-success-color', () => {
      renderHook(() => useApplyThemeVariables(createThemeWithSuccessState()));

      expect(getCssVar('--thorg-state-success-color')).toBe('#4caf50');
    });

    it('WHEN the hook is rendered THEN sets --thorg-state-success-bg', () => {
      renderHook(() => useApplyThemeVariables(createThemeWithSuccessState()));

      expect(getCssVar('--thorg-state-success-bg')).toBe('rgba(76, 175, 80, 0.1)');
    });
  });

  describe('GIVEN optional state.successColor is absent', () => {
    it('WHEN the hook is rendered THEN does NOT set --thorg-state-success-color', () => {
      document.documentElement.style.removeProperty('--thorg-state-success-color');

      renderHook(() => useApplyThemeVariables(PreSetThemes.Craft));

      expect(getCssVar('--thorg-state-success-color')).toBe('');
    });

    it('WHEN the hook is rendered THEN does NOT set --thorg-state-success-bg', () => {
      document.documentElement.style.removeProperty('--thorg-state-success-bg');

      renderHook(() => useApplyThemeVariables(PreSetThemes.Craft));

      expect(getCssVar('--thorg-state-success-bg')).toBe('');
    });
  });
});
