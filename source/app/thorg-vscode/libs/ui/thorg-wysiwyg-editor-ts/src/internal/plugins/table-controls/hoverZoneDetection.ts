/**
 * Hover zone detection for table controls.
 *
 * Determines which edge(s) of a table the mouse is near based on
 * cursor position and table bounding rect.
 *
 * Activation zones extend 16px INSIDE and 16px OUTSIDE each edge,
 * creating a 32px wide activation band centered on the edge.
 */

/** Distance in pixels from edge (on each side) to trigger hover zone. */
export const EDGE_THRESHOLD = 16;

/** Possible hover zone states. */
export type HoverZone = 'none' | 'bottom' | 'right' | 'both';

/**
 * Detects which hover zone the mouse is in relative to a table.
 *
 * The activation zones are 32px wide bands centered on the table edges:
 * - Bottom: horizontal band from (bottom - 16px) to (bottom + 16px)
 * - Right: vertical band from (right - 16px) to (right + 16px)
 *
 * @param mouseX - Mouse X coordinate (clientX)
 * @param mouseY - Mouse Y coordinate (clientY)
 * @param tableRect - Bounding rectangle of the table element
 * @returns The detected hover zone
 */
export function detectHoverZone(
  mouseX: number,
  mouseY: number,
  tableRect: DOMRect
): HoverZone {
  // Extended horizontal bounds: table width + threshold on right for column control
  const withinExtendedHorizontalBounds =
    mouseX >= tableRect.left && mouseX <= tableRect.right + EDGE_THRESHOLD;

  // Extended vertical bounds: table height + threshold on bottom for row control
  const withinExtendedVerticalBounds =
    mouseY >= tableRect.top && mouseY <= tableRect.bottom + EDGE_THRESHOLD;

  // Near bottom: within 16px inside OR outside the bottom edge, within horizontal bounds
  // This creates a 32px horizontal band centered on the bottom edge
  const distanceFromBottom = Math.abs(mouseY - tableRect.bottom);
  const nearBottom = withinExtendedHorizontalBounds && distanceFromBottom <= EDGE_THRESHOLD;

  // Near right: within 16px inside OR outside the right edge, within vertical bounds
  // This creates a 32px vertical band centered on the right edge
  const distanceFromRight = Math.abs(mouseX - tableRect.right);
  const nearRight = withinExtendedVerticalBounds && distanceFromRight <= EDGE_THRESHOLD;

  if (nearBottom && nearRight) {
    return 'both';
  }
  if (nearBottom) {
    return 'bottom';
  }
  if (nearRight) {
    return 'right';
  }
  return 'none';
}
