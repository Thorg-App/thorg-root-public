/**
 * Table Navigation Plugin for Milkdown.
 *
 * Implements LibreOffice Calc-style keyboard navigation for table cells:
 * - Enter: Move to cell below; exit table below if in bottom row
 * - Shift+Enter: Move to cell above; exit table above if in top row
 * - Ctrl+Enter (or Cmd+Enter on Mac): Insert hardbreak (newline) in cell
 * - Up Arrow: At start of cell content, move to cell above
 * - Down Arrow: At end of cell content, move to cell below
 *
 * Uses handleKeyDown plugin prop which runs BEFORE all keymaps,
 * ensuring our handlers intercept the events before GFM's default handlers.
 */

import { $prose } from '@milkdown/utils';
import { Plugin, PluginKey, TextSelection } from '@milkdown/prose/state';
import { Selection } from '@milkdown/prose/state';
import type { EditorView } from '@milkdown/prose/view';
import type { EditorState } from '@milkdown/prose/state';
import { isInTable, selectionCell, nextCell } from '@milkdown/prose/tables';

export const tableNavigationPluginKey = new PluginKey('tableNavigation');

/**
 * Finds the table node containing the current selection.
 * Returns the table node and its position in the document.
 */
function findTable(state: EditorState): { node: Node; pos: number } | null {
  const $pos = state.selection.$from;

  for (let depth = $pos.depth; depth >= 0; depth--) {
    const node = $pos.node(depth);
    if (node.type.name === 'table') {
      return { node: node as unknown as Node, pos: $pos.before(depth) };
    }
  }

  return null;
}

/**
 * Finds the first valid text position inside a cell.
 * GFM table structure: table > table_row > table_cell > paragraph > text
 * We need to position cursor inside the paragraph, not directly in table_cell.
 *
 * @param doc - The document
 * @param cellPos - Position of the cell node
 * @returns Position inside the cell's content (first paragraph)
 */
function findCellContentPos(doc: EditorState['doc'], cellPos: number): number {
  const cell = doc.nodeAt(cellPos);
  if (!cell) {
    return cellPos + 1;
  }

  // Cell structure: table_cell > paragraph > inline content
  // cellPos points to the cell, cellPos + 1 is inside the cell
  // We need cellPos + 1 + 1 to get inside the paragraph
  // This handles: cellPos -> [table_cell -> [paragraph -> content]]
  if (cell.firstChild) {
    // Position inside the first child (paragraph): cellPos + 1 (enter cell) + 1 (enter paragraph)
    return cellPos + 2;
  }

  return cellPos + 1;
}

/**
 * Moves the cursor vertically to an adjacent cell.
 *
 * @param view - The editor view
 * @param dir - Direction: 1 for down, -1 for up
 * @returns true if handled (cursor moved or exited table), false otherwise
 */
function moveVertically(view: EditorView, dir: 1 | -1): boolean {
  const state = view.state;

  // Get the current cell's resolved position
  let $cell;
  try {
    $cell = selectionCell(state);
  } catch {
    // selectionCell throws if not in a cell
    return false;
  }

  // Try to find the next cell in the vertical direction
  const next = nextCell($cell, 'vert', dir);

  if (next) {
    // Move to start of next cell's paragraph content
    const contentPos = findCellContentPos(state.doc, next.pos);
    const tr = state.tr.setSelection(TextSelection.create(state.doc, contentPos));
    view.dispatch(tr.scrollIntoView());
    return true;
  }

  // At table boundary - exit table
  return exitTable(view, dir);
}

/**
 * Exits the table in the specified direction.
 *
 * @param view - The editor view
 * @param dir - Direction: 1 for below, -1 for above
 * @returns true if handled, false otherwise
 */
function exitTable(view: EditorView, dir: 1 | -1): boolean {
  const state = view.state;
  const table = findTable(state);

  if (!table) {
    return false;
  }

  // Calculate target position: after table for down, before table for up
  const tableNode = state.doc.nodeAt(table.pos);
  if (!tableNode) {
    return false;
  }

  const targetPos = dir === 1
    ? table.pos + tableNode.nodeSize  // After table
    : table.pos;                       // Before table

  const $target = state.doc.resolve(targetPos);
  const sel = Selection.near($target, dir);
  const tr = state.tr.setSelection(sel);
  view.dispatch(tr.scrollIntoView());
  return true;
}

/**
 * Inserts a hardbreak (line break) at the current cursor position.
 *
 * Note: Do NOT set tr.setMeta('hardbreak', true) - this would trigger
 * Milkdown's hardbreakFilterPlugin which blocks hardbreaks inside tables.
 * Direct insertion bypasses the filter intentionally.
 *
 * @param view - The editor view
 * @returns true if handled, false otherwise
 */
function insertHardbreak(view: EditorView): boolean {
  const state = view.state;
  const hardbreakType = state.schema.nodes.hardbreak;

  if (!hardbreakType) {
    return false;
  }

  const tr = state.tr.replaceSelectionWith(hardbreakType.create()).scrollIntoView();
  view.dispatch(tr);
  return true;
}

/**
 * Checks if the cursor is at the start or end of the current cell's content.
 *
 * @param state - The editor state
 * @param direction - 'start' to check if at beginning, 'end' to check if at end
 * @returns true if cursor is at the specified boundary
 */
function isAtCellBoundary(state: EditorState, direction: 'start' | 'end'): boolean {
  const $from = state.selection.$from;
  const parentOffset = $from.parentOffset;
  const contentSize = $from.parent.content.size;

  return direction === 'start'
    ? parentOffset === 0
    : parentOffset === contentSize;
}

/**
 * Creates the table navigation ProseMirror plugin.
 */
export const tableNavigationPlugin = $prose(() => {
  return new Plugin({
    key: tableNavigationPluginKey,

    props: {
      /**
       * handleKeyDown runs BEFORE all keymaps, allowing us to intercept
       * Enter/arrows before GFM's default table handlers.
       */
      handleKeyDown(view: EditorView, event: KeyboardEvent): boolean {
        // Only handle events when cursor is in a table
        if (!isInTable(view.state)) {
          return false;
        }

        // Ctrl+Enter or Cmd+Enter: Insert hardbreak
        if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
          event.preventDefault();
          return insertHardbreak(view);
        }

        // Shift+Enter: Move up
        if (event.key === 'Enter' && event.shiftKey) {
          event.preventDefault();
          return moveVertically(view, -1);
        }

        // Enter (no modifiers): Move down
        if (event.key === 'Enter' && !event.shiftKey && !event.ctrlKey && !event.metaKey && !event.altKey) {
          event.preventDefault();
          return moveVertically(view, 1);
        }

        // ArrowUp at start of cell: Move up
        if (event.key === 'ArrowUp' && !event.shiftKey && !event.ctrlKey && !event.metaKey && !event.altKey) {
          if (isAtCellBoundary(view.state, 'start')) {
            event.preventDefault();
            return moveVertically(view, -1);
          }
          // Let normal text navigation handle it
          return false;
        }

        // ArrowDown at end of cell: Move down
        if (event.key === 'ArrowDown' && !event.shiftKey && !event.ctrlKey && !event.metaKey && !event.altKey) {
          if (isAtCellBoundary(view.state, 'end')) {
            event.preventDefault();
            return moveVertically(view, 1);
          }
          // Let normal text navigation handle it
          return false;
        }

        return false;
      },
    },
  });
});
