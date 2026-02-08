/**
 * Utility functions for mermaid textarea boundary detection.
 *
 * These pure functions determine cursor position relative to line boundaries,
 * used for keyboard navigation in the mermaid code editor.
 */

/** Direction for ProseMirror cursor placement after exiting the mermaid edit area */
export type ExitDirection = 'above' | 'below';

/**
 * Returns true if the cursor is on the first line of the given text.
 * "First line" means no newline character exists before selectionStart.
 */
export function isOnFirstLine(value: string, selectionStart: number): boolean {
  return value.lastIndexOf('\n', selectionStart - 1) === -1;
}

/**
 * Returns true if the cursor is on the last line of the given text.
 * "Last line" means no newline character exists at or after selectionStart.
 */
export function isOnLastLine(value: string, selectionStart: number): boolean {
  return value.indexOf('\n', selectionStart) === -1;
}

/**
 * Determines whether an arrow key event should trigger exit from the mermaid edit area.
 * Returns the exit direction if the arrow key should exit, or null if it should not.
 *
 * Exit conditions:
 * - ArrowUp on first line (no modifiers) -> exits above
 * - ArrowDown on last line (no modifiers) -> exits below
 * - Any modifier key held -> does not exit (allows text selection, etc.)
 */
export function shouldExitOnArrowKey(
  key: string,
  modifiers: { shiftKey: boolean; ctrlKey: boolean; metaKey: boolean; altKey: boolean },
  value: string,
  selectionStart: number,
): ExitDirection | null {
  if (modifiers.shiftKey || modifiers.ctrlKey || modifiers.metaKey || modifiers.altKey) {
    return null;
  }

  if (key === 'ArrowUp' && isOnFirstLine(value, selectionStart)) {
    return 'above';
  }

  if (key === 'ArrowDown' && isOnLastLine(value, selectionStart)) {
    return 'below';
  }

  return null;
}
