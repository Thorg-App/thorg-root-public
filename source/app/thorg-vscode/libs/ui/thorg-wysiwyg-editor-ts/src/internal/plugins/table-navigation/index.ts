/**
 * Table Navigation Plugin for Milkdown.
 *
 * Provides LibreOffice Calc-style keyboard navigation for GFM tables.
 *
 * Features:
 * - Enter: Move to cell below; exit table if in bottom row
 * - Shift+Enter: Move to cell above; exit table if in top row
 * - Ctrl/Cmd+Enter: Insert newline (hardbreak) in cell
 * - Up Arrow: At start of cell, move to cell above
 * - Down Arrow: At end of cell, move to cell below
 *
 * Usage:
 *   import { tableNavigationPlugin } from '../internal/plugins/table-navigation';
 *   Editor.make()
 *     .use(gfm)  // Required - provides table support
 *     .use(tableNavigationPlugin)
 */

export { tableNavigationPlugin, tableNavigationPluginKey } from './tableNavigationPlugin';
