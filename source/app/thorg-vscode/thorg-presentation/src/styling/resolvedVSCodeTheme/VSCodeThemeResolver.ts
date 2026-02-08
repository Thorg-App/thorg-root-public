import type { ResolvedVSCodeTheme } from './ResolvedVSCodeTheme';
import { VSCODE_CSS_VARIABLE_MAP } from './vscodeVariableMap';

/**
 * Sets a value on a nested object at the given dot-path, creating intermediate objects as needed.
 *
 * Example: setNestedProperty(obj, 'editor.cursor.foreground', '#fff')
 * results in obj.editor.cursor.foreground === '#fff'
 */
function setNestedProperty(obj: Record<string, unknown>, dotPath: string, value: string): void {
  const parts = dotPath.split('.');
  let current: Record<string, unknown> = obj;
  for (let i = 0; i < parts.length - 1; i++) {
    const part = parts[i];
    if (current[part] === undefined) {
      current[part] = {};
    }
    current = current[part] as Record<string, unknown>;
  }
  current[parts[parts.length - 1]] = value;
}

/**
 * Resolves VSCode CSS variables from the webview DOM into a typed data structure.
 *
 * This class reads all ~290 CSS variables that VSCode injects into the webview
 * via `getComputedStyle(document.documentElement)` and builds a structured
 * `ResolvedVSCodeTheme` object with actual computed color values.
 *
 * Must be called in a webview context where `document` is available.
 */
export class VSCodeThemeResolver {
  /**
   * Resolves all VSCode CSS variables from the DOM into a typed `ResolvedVSCodeTheme`.
   *
   * @param doc - The document to read CSS variables from. Defaults to the global `document`.
   *              Accepts a parameter for testability.
   * @returns A `ResolvedVSCodeTheme` with populated properties for every CSS variable
   *          that has a non-empty value. Properties whose CSS variable is empty or unset
   *          are omitted (remain `undefined`).
   */
  static resolveVSCodeTheme(doc: Document = document): ResolvedVSCodeTheme {
    const computedStyle = getComputedStyle(doc.documentElement);
    const result: Record<string, unknown> = {};

    for (const [dotPath, cssVarName] of Object.entries(VSCODE_CSS_VARIABLE_MAP)) {
      const rawValue = computedStyle.getPropertyValue(cssVarName).trim();
      if (rawValue !== '') {
        setNestedProperty(result, dotPath, rawValue);
      }
    }

    // The object is built dynamically from VSCODE_CSS_VARIABLE_MAP to maintain DRY.
    // Type safety is enforced via unit tests that validate map-to-interface alignment.
    return result as ResolvedVSCodeTheme;
  }
}
