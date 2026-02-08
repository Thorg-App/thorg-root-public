/**
 * Per-tab state types for multi-note transclusion rendering.
 *
 * These are internal to the standard-transclusion plugin -- they represent
 * the rendering state after loop detection has been applied to each resolved note.
 */

import type { WikiLinkMetadata, NoteContent } from '@thorg/core-data-only';

/**
 * A tab note whose content was successfully resolved (no loop detected).
 */
export interface ResolvedTabNote {
  readonly kind: 'resolved';
  readonly metadata: WikiLinkMetadata;
  readonly content: NoteContent;
}

/**
 * A tab note where transclusion loop was detected.
 */
export interface LoopDetectedTabNote {
  readonly kind: 'loopDetected';
  readonly metadata: WikiLinkMetadata;
  /** Human-readable loop path (e.g., "A -> B -> A") */
  readonly loopPath: string;
}

/**
 * Discriminated union for per-tab state in multi-note transclusion.
 * Each tab is either successfully resolved or has a loop detected.
 */
export type TabNote = ResolvedTabNote | LoopDetectedTabNote;
