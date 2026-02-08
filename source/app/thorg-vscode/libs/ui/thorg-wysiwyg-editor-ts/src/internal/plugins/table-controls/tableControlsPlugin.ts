/**
 * Table Controls Plugin for Milkdown.
 *
 * Provides hover-triggered visual controls for adding rows and columns to tables.
 * Shows a blue bar with "+" button OUTSIDE the table:
 * - Below the table: Add row
 * - Right of the table: Add column
 *
 * Activation zones extend 16px inside AND outside each table edge (32px total band).
 * Uses document-level mouse tracking to detect hover even outside the table.
 */

import { $prose } from '@milkdown/utils';
import { Plugin, PluginKey } from '@milkdown/prose/state';
import { EditorView } from '@milkdown/prose/view';
import { TextSelection } from '@milkdown/prose/state';
import { addRowAfterCommand, addColAfterCommand } from '@milkdown/preset-gfm';
import { callCommand } from '@milkdown/utils';
import type { Ctx } from '@milkdown/ctx';

import { detectHoverZone, EDGE_THRESHOLD, type HoverZone } from './hoverZoneDetection';

export const tableControlsPluginKey = new PluginKey('tableControls');

/** CSS class names for overlay elements. */
const CSS_CLASSES = {
  container: 'thorg-table-controls',
  addRow: 'thorg-table-add-row',
  addCol: 'thorg-table-add-col',
  button: 'thorg-table-add-btn',
  visible: 'visible',
} as const;

/**
 * State tracked by the plugin for overlay positioning.
 */
interface TableControlsState {
  /** Position of the currently hovered table in the document. */
  tablePos: number | null;
  /** DOM element of the currently hovered table. */
  tableElement: HTMLTableElement | null;
  /** Current hover zone. */
  hoverZone: HoverZone;
}

/**
 * Creates the overlay DOM structure.
 */
function createOverlayElements(): {
  container: HTMLDivElement;
  rowControl: HTMLDivElement;
  colControl: HTMLDivElement;
  rowButton: HTMLButtonElement;
  colButton: HTMLButtonElement;
} {
  const container = document.createElement('div');
  container.className = CSS_CLASSES.container;

  const rowControl = document.createElement('div');
  rowControl.className = CSS_CLASSES.addRow;

  const rowButton = document.createElement('button');
  rowButton.className = CSS_CLASSES.button;
  rowButton.textContent = '+';
  rowButton.type = 'button';
  rowControl.appendChild(rowButton);

  const colControl = document.createElement('div');
  colControl.className = CSS_CLASSES.addCol;

  const colButton = document.createElement('button');
  colButton.className = CSS_CLASSES.button;
  colButton.textContent = '+';
  colButton.type = 'button';
  colControl.appendChild(colButton);

  container.appendChild(rowControl);
  container.appendChild(colControl);

  return { container, rowControl, colControl, rowButton, colButton };
}

/**
 * Finds the table element and its document position from a table DOM element.
 */
function findTablePosition(
  view: EditorView,
  tableElement: HTMLTableElement
): number | null {
  try {
    const pos = view.posAtDOM(tableElement, 0);
    if (pos < 0) return null;

    const $pos = view.state.doc.resolve(pos);
    for (let d = $pos.depth; d >= 0; d--) {
      const node = $pos.node(d);
      if (node.type.name === 'table') {
        return $pos.before(d);
      }
    }
  } catch {
    // posAtDOM can throw if element is not in editor
  }
  return null;
}

/**
 * Finds the best table to show controls for based on mouse position.
 * Returns the table whose activation zone the mouse is in.
 */
function findTableNearMouse(
  view: EditorView,
  mouseX: number,
  mouseY: number
): { element: HTMLTableElement; pos: number; zone: HoverZone } | null {
  const tables = view.dom.querySelectorAll('table');

  for (const table of tables) {
    const tableElement = table as HTMLTableElement;
    const tableRect = tableElement.getBoundingClientRect();

    // Check if mouse is in the activation zone (extends outside the table)
    const zone = detectHoverZone(mouseX, mouseY, tableRect);

    if (zone !== 'none') {
      const pos = findTablePosition(view, tableElement);
      if (pos !== null) {
        return { element: tableElement, pos, zone };
      }
    }
  }

  return null;
}

/** Small gap between table edge and control bar. */
const CONTROL_GAP = 2;

/**
 * Updates overlay position based on table geometry.
 */
function updateOverlayPosition(
  container: HTMLDivElement,
  rowControl: HTMLDivElement,
  colControl: HTMLDivElement,
  tableElement: HTMLTableElement,
  editorContainer: HTMLElement,
  zone: HoverZone
): void {
  const tableRect = tableElement.getBoundingClientRect();
  const editorRect = editorContainer.getBoundingClientRect();

  const relativeLeft = tableRect.left - editorRect.left;
  const relativeTop = tableRect.top - editorRect.top;
  const tableWidth = tableRect.width;
  const tableHeight = tableRect.height;

  // Position container to cover the table area plus space for controls outside
  container.style.left = `${relativeLeft}px`;
  container.style.top = `${relativeTop}px`;
  container.style.width = `${tableWidth + EDGE_THRESHOLD + CONTROL_GAP}px`;
  container.style.height = `${tableHeight + EDGE_THRESHOLD + CONTROL_GAP}px`;

  // Row control: OUTSIDE the table, below the bottom edge
  rowControl.style.left = '0';
  rowControl.style.top = `${tableHeight + CONTROL_GAP}px`;
  rowControl.style.width = `${tableWidth}px`;

  // Column control: OUTSIDE the table, to the right of the right edge
  colControl.style.left = `${tableWidth + CONTROL_GAP}px`;
  colControl.style.top = '0';
  colControl.style.height = `${tableHeight}px`;

  // Toggle visibility based on zone
  const showRow = zone === 'bottom' || zone === 'both';
  const showCol = zone === 'right' || zone === 'both';

  rowControl.classList.toggle(CSS_CLASSES.visible, showRow);
  colControl.classList.toggle(CSS_CLASSES.visible, showCol);
}

/**
 * Positions selection inside a table cell to prepare for command execution.
 */
function setSelectionInTableCell(
  view: EditorView,
  tablePos: number,
  selectLastRow: boolean,
  selectLastCol: boolean
): boolean {
  const $pos = view.state.doc.resolve(tablePos);
  const table = $pos.nodeAfter;

  if (!table || table.type.name !== 'table') {
    return false;
  }

  let targetRowIndex = 0;
  let rowCount = 0;
  table.forEach(() => rowCount++);

  if (selectLastRow) {
    targetRowIndex = rowCount - 1;
  }

  const targetRow = table.child(targetRowIndex);
  if (!targetRow) return false;

  let targetCellIndex = 0;
  let cellCount = 0;
  targetRow.forEach(() => cellCount++);

  if (selectLastCol) {
    targetCellIndex = cellCount - 1;
  }

  let rowOffset = 0;
  for (let i = 0; i < targetRowIndex; i++) {
    rowOffset += table.child(i).nodeSize;
  }

  let cellOffset = 0;
  for (let i = 0; i < targetCellIndex; i++) {
    cellOffset += targetRow.child(i).nodeSize;
  }

  const cellContentPos = tablePos + 1 + rowOffset + 1 + cellOffset + 1;

  try {
    const tr = view.state.tr.setSelection(
      TextSelection.create(view.state.doc, cellContentPos)
    );
    view.dispatch(tr);
    return true;
  } catch {
    return false;
  }
}

/**
 * Creates the table controls ProseMirror plugin.
 */
export const tableControlsPlugin = $prose((ctx: Ctx) => {
  let state: TableControlsState = {
    tablePos: null,
    tableElement: null,
    hoverZone: 'none',
  };

  let overlay: ReturnType<typeof createOverlayElements> | null = null;
  let editorContainer: HTMLElement | null = null;
  let editorView: EditorView | null = null;
  let documentMouseMoveHandler: ((e: MouseEvent) => void) | null = null;

  /**
   * Shows or hides overlay based on current state.
   */
  function updateOverlay(): void {
    if (!overlay || !editorContainer) return;

    if (state.tableElement && state.hoverZone !== 'none') {
      updateOverlayPosition(
        overlay.container,
        overlay.rowControl,
        overlay.colControl,
        state.tableElement,
        editorContainer,
        state.hoverZone
      );
      overlay.container.style.display = 'block';
    } else {
      overlay.container.style.display = 'none';
      overlay.rowControl.classList.remove(CSS_CLASSES.visible);
      overlay.colControl.classList.remove(CSS_CLASSES.visible);
    }
  }

  /**
   * Handles document-level mouse movement to detect hover zones.
   * This allows detection even when mouse is outside the table (in the activation zone).
   */
  function handleDocumentMouseMove(event: MouseEvent): void {
    if (!editorView) return;

    const tableInfo = findTableNearMouse(editorView, event.clientX, event.clientY);

    if (!tableInfo) {
      if (state.tableElement !== null) {
        state = { tablePos: null, tableElement: null, hoverZone: 'none' };
        updateOverlay();
      }
      return;
    }

    // Update state if changed
    if (
      state.tableElement !== tableInfo.element ||
      state.tablePos !== tableInfo.pos ||
      state.hoverZone !== tableInfo.zone
    ) {
      state = {
        tablePos: tableInfo.pos,
        tableElement: tableInfo.element,
        hoverZone: tableInfo.zone,
      };
      updateOverlay();
    }
  }

  /**
   * Handles add row button click.
   */
  function handleAddRowClick(view: EditorView, event: Event): void {
    event.preventDefault();
    event.stopPropagation();

    if (state.tablePos === null) return;

    if (!setSelectionInTableCell(view, state.tablePos, true, false)) return;

    callCommand(addRowAfterCommand.key)(ctx);
    view.focus();
  }

  /**
   * Handles add column button click.
   */
  function handleAddColClick(view: EditorView, event: Event): void {
    event.preventDefault();
    event.stopPropagation();

    if (state.tablePos === null) return;

    if (!setSelectionInTableCell(view, state.tablePos, false, true)) return;

    callCommand(addColAfterCommand.key)(ctx);
    view.focus();
  }

  return new Plugin({
    key: tableControlsPluginKey,

    view: (view: EditorView) => {
      editorView = view;
      overlay = createOverlayElements();

      editorContainer = view.dom.closest('.milkdown') as HTMLElement;
      if (!editorContainer) {
        editorContainer = view.dom.parentElement;
      }

      if (editorContainer) {
        const computedStyle = window.getComputedStyle(editorContainer);
        if (computedStyle.position === 'static') {
          editorContainer.style.position = 'relative';
        }
        editorContainer.appendChild(overlay.container);
      }

      // Create bound click handlers
      const boundAddRowClick = (e: Event) => handleAddRowClick(view, e);
      const boundAddColClick = (e: Event) => handleAddColClick(view, e);

      // Attach click handlers to the bar containers (not just buttons) for larger click target
      overlay.rowControl.addEventListener('click', boundAddRowClick);
      overlay.colControl.addEventListener('click', boundAddColClick);
      overlay.container.style.display = 'none';

      // Document-level mouse tracking for smooth hover zone detection
      documentMouseMoveHandler = handleDocumentMouseMove;
      document.addEventListener('mousemove', documentMouseMoveHandler);

      return {
        update: () => {
          if (state.tableElement && state.hoverZone !== 'none') {
            updateOverlay();
          }
        },

        destroy: () => {
          if (documentMouseMoveHandler) {
            document.removeEventListener('mousemove', documentMouseMoveHandler);
            documentMouseMoveHandler = null;
          }
          if (overlay) {
            overlay.rowControl.removeEventListener('click', boundAddRowClick);
            overlay.colControl.removeEventListener('click', boundAddColClick);
            overlay.container.remove();
            overlay = null;
          }
          editorContainer = null;
          editorView = null;
          state = { tablePos: null, tableElement: null, hoverZone: 'none' };
        },
      };
    },
  });
});
