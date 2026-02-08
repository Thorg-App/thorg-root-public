/**
 * Loop detection utility for standard transclusion.
 *
 * Pure function that checks if adding a note ID to the ancestor path
 * would create a transclusion loop (A -> B -> A).
 */

/**
 * Result of loop detection check.
 */
export interface LoopDetectionResult {
  /** True if adding noteId would create a loop */
  readonly isLoop: boolean;
  /** Human-readable path string if loop detected (e.g., "A -> B -> A") */
  readonly loopPath?: string;
}

/**
 * Check if adding noteId to ancestorPath would create a transclusion loop.
 *
 * @param ancestorPath - Current ancestor note IDs (from context)
 * @param noteId - Note ID to check
 * @param getNoteTitle - Optional function to get display title for note ID
 * @returns Loop detection result with optional path string
 *
 * @example
 * // No loop
 * detectLoop(['a', 'b'], 'c') // { isLoop: false }
 *
 * @example
 * // Self-reference loop
 * detectLoop(['a'], 'a') // { isLoop: true, loopPath: 'A -> A' }
 *
 * @example
 * // Mutual loop
 * detectLoop(['a', 'b'], 'a') // { isLoop: true, loopPath: 'A -> B -> A' }
 */
export function detectLoop(
  ancestorPath: readonly string[],
  noteId: string,
  getNoteTitle?: (id: string) => string
): LoopDetectionResult {
  const loopIndex = ancestorPath.indexOf(noteId);

  if (loopIndex === -1) {
    return { isLoop: false };
  }

  // Build path string: from the first occurrence of noteId to the current point
  const pathFromLoop = [...ancestorPath.slice(loopIndex), noteId];
  const titleFn = getNoteTitle ?? ((id: string) => id);
  const loopPath = pathFromLoop.map(titleFn).join(' -> ');

  return { isLoop: true, loopPath };
}
