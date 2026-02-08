/**
 * Smart scroll positioning utilities for mermaid diagram exit behavior.
 *
 * After exiting mermaid edit mode via keyboard navigation, adjusts the viewport
 * to center the cursor, providing better context for continued editing.
 *
 * KEY BEHAVIORS:
 * - Keyboard navigation exits (ArrowUp/ArrowDown on boundaries, Enter): triggers scroll
 * - Blur/click-outside exits: NO scroll adjustment (user explicitly moved focus elsewhere)
 */

import type { EditorView } from '@milkdown/prose/view';

// -----------------------------------------------------------------------------
// Constants
// -----------------------------------------------------------------------------

/**
 * Dead zone boundaries: if cursor is within 35%-65% of viewport, no scroll needed.
 * Prevents jarring micro-adjustments when cursor is already reasonably centered.
 */
const DEAD_ZONE_MIN = 0.35;
const DEAD_ZONE_MAX = 0.65;

/** Target position: center of viewport (50%) */
const TARGET_RATIO = 0.50;

// -----------------------------------------------------------------------------
// Scroll Container Detection
// -----------------------------------------------------------------------------

/**
 * Finds the first scrollable ancestor element.
 * Walks up the DOM tree checking for `overflowY: auto` or `overflowY: scroll`.
 *
 * @param element - Starting element to search from
 * @returns The first scrollable ancestor, or document scrolling element as fallback
 */
export function findScrollableAncestor(element: HTMLElement): HTMLElement {
  let current = element.parentElement;
  while (current) {
    const { overflowY } = getComputedStyle(current);
    if (overflowY === 'auto' || overflowY === 'scroll') {
      return current;
    }
    current = current.parentElement;
  }
  // Fallback to document scrolling element (typically <html> or <body>)
  return (document.scrollingElement as HTMLElement) ?? document.documentElement;
}

// -----------------------------------------------------------------------------
// Scroll Calculation
// -----------------------------------------------------------------------------

/**
 * Calculates scroll delta to center the cursor, with dead-zone tolerance.
 *
 * @param cursorY - Cursor Y position relative to the viewport (not document)
 * @param viewportHeight - Height of the viewport (scroll container's visible area)
 * @returns Scroll delta in pixels. Positive = scroll down, negative = scroll up. Zero = no adjustment needed.
 */
export function calculateScrollAdjustment(cursorY: number, viewportHeight: number): number {
  // Cursor position as ratio of viewport height
  const cursorRatio = cursorY / viewportHeight;

  // Dead zone check: cursor already reasonably positioned
  if (cursorRatio >= DEAD_ZONE_MIN && cursorRatio <= DEAD_ZONE_MAX) {
    return 0;
  }

  // Calculate delta to center cursor at TARGET_RATIO (50%)
  const targetCursorY = viewportHeight * TARGET_RATIO;
  return cursorY - targetCursorY;
}

// -----------------------------------------------------------------------------
// Smart Scroll After Exit
// -----------------------------------------------------------------------------

/**
 * Calculates and applies smart scroll positioning after exiting mermaid edit mode.
 *
 * This function should only be called for keyboard navigation exits (ArrowUp/ArrowDown
 * on boundaries, Enter), NOT for blur/click-outside exits.
 *
 * @param editorView - ProseMirror editor view
 */
export function smartScrollAfterExit(editorView: EditorView): void {
  // Get cursor position in document coordinates
  const sel = editorView.state.selection;
  const coords = editorView.coordsAtPos(sel.head);

  // Find scroll container
  const editorDom = editorView.dom;
  const scrollContainer = findScrollableAncestor(editorDom);

  // Get viewport dimensions
  // For most scroll containers, clientHeight is the visible area
  const viewportHeight = scrollContainer.clientHeight;

  // Calculate cursor Y relative to viewport (not document)
  // coords.top is in document coordinates, scrollContainer.getBoundingClientRect().top gives container's viewport position
  const containerRect = scrollContainer.getBoundingClientRect();
  const cursorYRelativeToViewport = coords.top - containerRect.top;

  // Calculate scroll adjustment
  const scrollDelta = calculateScrollAdjustment(cursorYRelativeToViewport, viewportHeight);

  // Apply scroll if needed
  if (scrollDelta !== 0) {
    scrollContainer.scrollBy({
      top: scrollDelta,
      behavior: 'instant',
    });
  }
}
