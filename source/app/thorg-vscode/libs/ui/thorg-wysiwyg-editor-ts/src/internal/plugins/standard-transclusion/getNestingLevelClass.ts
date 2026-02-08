/**
 * Maps ancestor path length to a CSS nesting level class for transclusion accent tiers.
 *
 * The root editor sets ancestorPath = [currentNoteId] (length 1).
 * Each nested transclusion appends its resolved note ID.
 *
 * | ancestorPath.length | Visual level | CSS class | Accent  |
 * |---------------------|-------------|-----------|---------|
 * | 0 or 1              | Top-level   | (none)    | Cyan    |
 * | 2                   | Nested      | level-2   | Purple  |
 * | 3+                  | Deep nested | level-3   | Orange  |
 */
export function getNestingLevelClass(ancestorPath: readonly string[]): string {
  const depth = ancestorPath.length;
  if (depth <= 1) return '';
  if (depth === 2) return 'level-2';
  return 'level-3';
}
