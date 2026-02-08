/**
 * Mermaid Navigation Plugin for Milkdown.
 *
 * Intercepts ArrowDown/ArrowUp when the cursor is at the boundary of a block
 * adjacent to a mermaid diagram node and opens the diagram's edit area instead
 * of ProseMirror's default navigation (which causes the cursor to disappear
 * on atom nodes).
 *
 * Communication with the React NodeView is via a custom DOM event dispatched
 * on the mermaid node's DOM element.
 */

import { $prose } from '@milkdown/utils';
import { Plugin, PluginKey } from '@milkdown/prose/state';
import type { EditorView } from '@milkdown/prose/view';
import type { ResolvedPos } from '@milkdown/prose/model';

/**
 * Custom DOM event name dispatched on mermaid node DOM elements
 * to signal the React NodeView to enter edit mode.
 *
 * The event detail contains `cursorPlacement` indicating where to place
 * the cursor in the textarea ('start' or 'end').
 */
export const MERMAID_ENTER_EDIT_EVENT = 'mermaid-enter-edit';

export interface MermaidEnterEditDetail {
  /** Where to place the cursor in the textarea */
  readonly cursorPlacement: 'start' | 'end';
}

export const mermaidNavigationPluginKey = new PluginKey('mermaidNavigation');

/** Direction for adjacent block lookup: 1 = next sibling, -1 = previous sibling */
type SiblingDirection = 1 | -1;

/**
 * Finds the top-level block depth and parent context for a resolved position.
 *
 * Walks up from the cursor position to find the first block at any depth,
 * then returns the block's depth, parent node, and block index within the parent.
 */
function findBlockContext($pos: ResolvedPos): {
  readonly blockDepth: number;
  readonly parent: ReturnType<ResolvedPos['node']>;
  readonly blockIndex: number;
} {
  const depth = $pos.depth;

  // Find the block at the highest level that's still within the document
  // For simple documents: doc > paragraph > text, depth=2 for text, we want depth=1 (paragraph)
  let blockDepth = 1;
  for (let d = 1; d <= depth; d++) {
    const node = $pos.node(d);
    if (node.isBlock) {
      blockDepth = d;
      break;
    }
  }

  const parent = $pos.node(blockDepth - 1); // The parent containing blocks (usually doc)
  const blockIndex = $pos.index(blockDepth - 1); // Index of current block in parent

  return { blockDepth, parent, blockIndex };
}

/**
 * Finds a mermaid diagram node adjacent to the current block in the given direction.
 *
 * @param $pos - The resolved position of the cursor
 * @param direction - 1 to look at the next sibling, -1 to look at the previous sibling
 * @returns The position of the mermaid node, or null if not found
 */
function findAdjacentMermaidNode(
  $pos: ResolvedPos,
  direction: SiblingDirection
): number | null {
  const { blockDepth, parent, blockIndex } = findBlockContext($pos);

  const adjacentIndex = blockIndex + direction;

  // Bounds check
  if (adjacentIndex < 0 || adjacentIndex >= parent.childCount) {
    return null;
  }

  const adjacentNode = parent.child(adjacentIndex);
  if (adjacentNode.type.name !== 'mermaidDiagram') {
    return null;
  }

  // Calculate the position of the mermaid node.
  // $pos.start(depth) returns the position at the start of the parent's content.
  const parentDepth = blockDepth - 1;
  let pos = $pos.start(parentDepth);
  for (let i = 0; i < adjacentIndex; i++) {
    pos += parent.child(i).nodeSize;
  }

  return pos;
}

/**
 * Dispatches a custom DOM event on the mermaid component's root element
 * to signal the React NodeView to enter edit mode.
 *
 * WHY querySelector: view.nodeDOM() returns the prosemirror-adapter wrapper div,
 * but the React component's event listener is on its own root div (`.mermaidDiagram`).
 * We find the component's root element inside the wrapper to dispatch the event there.
 *
 * @returns true if the event was dispatched successfully
 */
function dispatchEnterEditEvent(
  view: EditorView,
  mermaidNodePos: number,
  cursorPlacement: 'start' | 'end'
): boolean {
  const wrapperNode = view.nodeDOM(mermaidNodePos);
  if (!wrapperNode || !(wrapperNode instanceof HTMLElement)) {
    return false;
  }

  // The React component's root div has the 'mermaidDiagram' class
  const componentRoot = wrapperNode.querySelector('.mermaidDiagram') ?? wrapperNode;
  if (!(componentRoot instanceof HTMLElement)) {
    return false;
  }

  const detail: MermaidEnterEditDetail = { cursorPlacement };
  const event = new CustomEvent(MERMAID_ENTER_EDIT_EVENT, {
    bubbles: false,
    detail,
  });
  componentRoot.dispatchEvent(event);
  return true;
}

/**
 * Creates the mermaid navigation ProseMirror plugin.
 *
 * Handles:
 * - ArrowDown at end of text block above a mermaid node: opens edit area, cursor at end
 * - ArrowUp at start of text block below a mermaid node: opens edit area, cursor at start
 *
 * Only triggers when the cursor is at the visual boundary of the text block
 * (last line for ArrowDown, first line for ArrowUp), matching natural editor
 * navigation behavior. Uses ProseMirror's endOfTextblock() to determine this.
 */
export const mermaidNavigationPlugin = $prose(() => {
  return new Plugin({
    key: mermaidNavigationPluginKey,

    props: {
      handleKeyDown(view: EditorView, event: KeyboardEvent): boolean {
        // Only handle plain arrow keys (no modifiers)
        if (event.shiftKey || event.ctrlKey || event.metaKey || event.altKey) {
          return false;
        }

        const { $from } = view.state.selection;

        if (event.key === 'ArrowDown') {
          // Only intercept when cursor is at the end of the text block
          // (last visual line). Otherwise, let ProseMirror handle line-by-line navigation.
          if (!view.endOfTextblock('down')) {
            return false;
          }

          const mermaidPos = findAdjacentMermaidNode($from, 1);
          if (mermaidPos !== null) {
            const dispatched = dispatchEnterEditEvent(view, mermaidPos, 'end');
            if (dispatched) {
              event.preventDefault();
              return true;
            }
          }
        }

        if (event.key === 'ArrowUp') {
          // Only intercept when cursor is at the start of the text block
          // (first visual line). Otherwise, let ProseMirror handle line-by-line navigation.
          if (!view.endOfTextblock('up')) {
            return false;
          }

          const mermaidPos = findAdjacentMermaidNode($from, -1);
          if (mermaidPos !== null) {
            const dispatched = dispatchEnterEditEvent(view, mermaidPos, 'start');
            if (dispatched) {
              event.preventDefault();
              return true;
            }
          }
        }

        return false;
      },
    },
  });
});
