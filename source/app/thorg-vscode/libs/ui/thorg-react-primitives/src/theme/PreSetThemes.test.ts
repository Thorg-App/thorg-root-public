import { describe, it, expect } from 'vitest';
import { PreSetThemes } from './PreSetThemes';

describe('PreSetThemes', () => {
  describe('Craft', () => {
    // Compile-time safety: PreSetThemes.Craft uses `satisfies ThemeProperties`.
    // If a required field is missing, this file would fail to compile.

    it('THEN has expected core background color (#1a1b1e)', () => {
      expect(PreSetThemes.Craft.core.backgroundColor).toBe('#1a1b1e');
    });

    it('THEN has expected typography prose font family (Charter)', () => {
      expect(PreSetThemes.Craft.typography.fontFamilies.prose).toBe(
        '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
      );
    });

    it('THEN has expected heading font family (Inter)', () => {
      expect(PreSetThemes.Craft.typography.fontFamilies.heading).toBe(
        '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
      );
    });

    it('THEN has design extensions with accent, reference, and letterSpacing', () => {
      expect(PreSetThemes.Craft.designExtensions).toBeDefined();
      expect(PreSetThemes.Craft.designExtensions?.accent).toBeDefined();
      expect(PreSetThemes.Craft.designExtensions?.reference).toBeDefined();
      expect(PreSetThemes.Craft.designExtensions?.letterSpacing).toBeDefined();
    });

    it('THEN accent primary is scholarly blue (#6b8cce)', () => {
      expect(PreSetThemes.Craft.designExtensions?.accent?.primary).toBe('#6b8cce');
    });

    it('THEN reference color is warm gold (#b8a07a)', () => {
      expect(PreSetThemes.Craft.designExtensions?.reference?.color).toBe('#b8a07a');
    });

    it('THEN has all 6 heading font sizes', () => {
      const headings = PreSetThemes.Craft.typography.headingFontSize;
      expect(headings.h1).toBe('2rem');
      expect(headings.h2).toBe('1.602rem');
      expect(headings.h3).toBe('1.414rem');
      expect(headings.h4).toBe('1.266rem');
      expect(headings.h5).toBe('1.125rem');
      expect(headings.h6).toBe('1rem');
    });

    it('THEN has all line height variants', () => {
      const lineHeights = PreSetThemes.Craft.typography.lineHeights;
      expect(lineHeights.tight).toBe('1.3');
      expect(lineHeights.normal).toBe('1.75');
      expect(lineHeights.relaxed).toBe('1.9');
    });

    it('THEN does not include optional success state fields', () => {
      expect(PreSetThemes.Craft.state.successColor).toBeUndefined();
      expect(PreSetThemes.Craft.state.successBackground).toBeUndefined();
    });
  });
});
