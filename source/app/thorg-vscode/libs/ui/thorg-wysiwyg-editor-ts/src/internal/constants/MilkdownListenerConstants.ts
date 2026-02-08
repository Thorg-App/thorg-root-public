/**
 * ⚠️ DO NOT CHANGE THIS VALUE - it mirrors a hardcoded constant in @milkdown/plugin-listener.
 *
 * Source: node_modules/@milkdown/plugin-listener/lib/index.js line 141
 *   `}, 200);` - the debounce delay for markdownUpdated callbacks
 *
 * Purpose: We reference this value in test cleanup (src/test/setup.ts) to wait for
 * Milkdown's debounced callbacks to complete before destroying the editor.
 *
 * If Milkdown changes this value in a future version, update this constant to match.
 */
export const MILKDOWN_LISTENER_DEBOUNCE_MS = 200