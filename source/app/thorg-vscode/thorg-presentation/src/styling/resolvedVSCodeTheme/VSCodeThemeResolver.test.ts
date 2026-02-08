// @vitest-environment jsdom
import { describe, it, expect, beforeEach } from 'vitest';
import { VSCodeThemeResolver } from './VSCodeThemeResolver';
import { VSCODE_CSS_VARIABLE_MAP } from './vscodeVariableMap';

describe('VSCodeThemeResolver', () => {
  beforeEach(() => {
    // Clear any previously set CSS variables between tests
    const style = document.documentElement.style;
    for (const cssVarName of Object.values(VSCODE_CSS_VARIABLE_MAP)) {
      style.removeProperty(cssVarName);
    }
  });

  describe('resolveVSCodeTheme', () => {
    it('GIVEN document with CSS variables set WHEN resolveVSCodeTheme called THEN returns populated theme', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editor-background', '#1e1e1e');
      document.documentElement.style.setProperty('--vscode-editor-foreground', '#d4d4d4');
      document.documentElement.style.setProperty('--vscode-foreground', '#cccccc');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.background).toBe('#1e1e1e');
      expect(theme.editor?.foreground).toBe('#d4d4d4');
      expect(theme.base?.foreground).toBe('#cccccc');
    });

    it('GIVEN document with no CSS variables WHEN resolveVSCodeTheme called THEN all categories are undefined', () => {
      // GIVEN - clean document (no CSS vars set)

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.base).toBeUndefined();
      expect(theme.editor).toBeUndefined();
      expect(theme.terminal).toBeUndefined();
      expect(theme.font).toBeUndefined();
    });

    it('GIVEN document with partial CSS variables WHEN resolveVSCodeTheme called THEN only set properties are populated', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editor-background', '#282a36');
      document.documentElement.style.setProperty('--vscode-editor-foreground', '#f8f8f2');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.background).toBe('#282a36');
      expect(theme.editor?.foreground).toBe('#f8f8f2');
      // Other editor properties should be undefined
      expect(theme.editor?.selectionBackground).toBeUndefined();
      // Other categories should be undefined
      expect(theme.base).toBeUndefined();
      expect(theme.terminal).toBeUndefined();
    });

    it('GIVEN CSS variable returns empty string WHEN resolveVSCodeTheme called THEN that property is undefined', () => {
      // GIVEN - set a variable then clear it to produce empty string
      document.documentElement.style.setProperty('--vscode-editor-background', '');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.background).toBeUndefined();
    });

    it('GIVEN CSS variable with whitespace value WHEN resolveVSCodeTheme called THEN value is trimmed', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editor-background', '  #ff0000  ');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.background).toBe('#ff0000');
    });

    it('GIVEN deeply nested property WHEN resolveVSCodeTheme called THEN nested object is correctly built', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editorBracketHighlight-foreground1', '#ffd700');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.bracketHighlight?.foreground1).toBe('#ffd700');
    });

    it('GIVEN Phase 01 gap variable editorLineNumber.activeForeground WHEN resolveVSCodeTheme called THEN property is populated', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editorLineNumber-activeForeground', '#c6c6c6');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.lineNumber?.activeForeground).toBe('#c6c6c6');
    });

    it('GIVEN Phase 01 gap variable editorInlayHint WHEN resolveVSCodeTheme called THEN property is populated', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-editorInlayHint-foreground', '#969696');
      document.documentElement.style.setProperty('--vscode-editorInlayHint-background', '#2a2a2a');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.editor?.inlayHint?.foreground).toBe('#969696');
      expect(theme.editor?.inlayHint?.background).toBe('#2a2a2a');
    });

    it('GIVEN Phase 01 gap variable tree.indentGuidesStroke WHEN resolveVSCodeTheme called THEN property is populated', () => {
      // GIVEN
      document.documentElement.style.setProperty('--vscode-tree-indentGuidesStroke', '#585858');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.tree?.indentGuidesStroke).toBe('#585858');
    });

    it('GIVEN notification CSS variable (plural) WHEN resolveVSCodeTheme called THEN maps to singular interface path', () => {
      // GIVEN - CSS uses plural "notifications" but interface uses singular "notification"
      document.documentElement.style.setProperty('--vscode-notifications-background', '#252526');

      // WHEN
      const theme = VSCodeThemeResolver.resolveVSCodeTheme(document);

      // THEN
      expect(theme.notification?.background).toBe('#252526');
    });
  });

  describe('variable map completeness', () => {
    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN all values start with --vscode-', () => {
      // GIVEN/WHEN
      const values = Object.values(VSCODE_CSS_VARIABLE_MAP);

      // THEN
      for (const value of values) {
        expect(value).toMatch(/^--vscode-/);
      }
    });

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN has no duplicate CSS variable names', () => {
      // GIVEN
      const values = Object.values(VSCODE_CSS_VARIABLE_MAP);

      // WHEN
      const uniqueValues = new Set(values);

      // THEN
      expect(uniqueValues.size).toBe(values.length);
    });

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN has no duplicate dot-path keys', () => {
      // GIVEN
      const keys = Object.keys(VSCODE_CSS_VARIABLE_MAP);

      // WHEN
      const uniqueKeys = new Set(keys);

      // THEN - inherent in JS objects, but explicit test documents the invariant
      expect(uniqueKeys.size).toBe(keys.length);
    });

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN counted THEN has expected number of entries (~291)', () => {
      // Canary test: if interface properties drift from the map, this count will change.
      // 283 base variables + 4 Phase 01 gap additions + 4 font variables = 291
      const entryCount = Object.keys(VSCODE_CSS_VARIABLE_MAP).length;
      expect(entryCount).toBe(291);
    });
  });
});
