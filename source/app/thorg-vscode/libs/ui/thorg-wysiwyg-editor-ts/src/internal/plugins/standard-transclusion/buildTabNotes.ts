/**
 * Pure function to build per-tab state for multi-note transclusion.
 *
 * Maps each TransclusionNote to a TabNote discriminated union,
 * running loop detection independently per note against the ancestor path.
 */

import { detectLoop } from './loopDetection';
import type { TransclusionNote } from '@thorg/core-data-only';
import type { TabNote } from './TabNote';

/**
 * Build tab notes from resolved transclusion notes, applying per-note loop detection.
 *
 * For each note, checks if its ID already appears in the ancestor path.
 * If a loop is detected, produces a `LoopDetectedTabNote`; otherwise a `ResolvedTabNote`.
 *
 * @param transclusionNotes - Resolved notes from the resolver (metadata + content)
 * @param ancestorPath - Current ancestor note IDs for loop detection
 * @returns Readonly array of TabNote, one per input note
 */
export function buildTabNotes(
  transclusionNotes: readonly TransclusionNote[],
  ancestorPath: readonly string[]
): readonly TabNote[] {
  return transclusionNotes.map((note): TabNote => {
    const loopResult = detectLoop(ancestorPath, note.metadata.id);

    if (loopResult.isLoop) {
      return {
        kind: 'loopDetected',
        metadata: note.metadata,
        loopPath: loopResult.loopPath ?? '',
      };
    }

    return {
      kind: 'resolved',
      metadata: note.metadata,
      content: note.content,
    };
  });
}
