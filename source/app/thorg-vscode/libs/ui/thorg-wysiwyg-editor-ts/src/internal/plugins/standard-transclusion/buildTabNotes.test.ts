/**
 * @vitest-environment node
 *
 * Unit tests for buildTabNotes - pure function that maps TransclusionNotes to TabNotes
 * with per-note loop detection.
 */

import { describe, it, expect } from 'vitest';
import { buildTabNotes } from './buildTabNotes';
import type { TransclusionNote, NotePath } from '@thorg/core-data-only';

// ---------------------------------------------------------------------------
// Fixtures
// ---------------------------------------------------------------------------

function makeTransclusionNote(id: string, vaultName: string, content: string): TransclusionNote {
  return {
    metadata: { id, title: `Title for ${id}`, vaultName, path: `/mock/${vaultName}/${id}.md` as NotePath },
    content: { rawMarkdownWithoutFrontmatter: content, vaultName },
  };
}

const NOTE_A = makeTransclusionNote('note-a', 'vault-a', '# Note A content');
const NOTE_B = makeTransclusionNote('note-b', 'vault-b', '# Note B content');
const NOTE_C = makeTransclusionNote('note-c', 'vault-c', '# Note C content');

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------

describe('buildTabNotes', () => {

  describe('GIVEN a single resolved note', () => {
    const transclusionNotes = [NOTE_A] as const;
    const ancestorPath = ['note-root'];

    it('WHEN note ID is not in ancestor path THEN returns a single resolved TabNote', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result).toHaveLength(1);
      expect(result[0]).toEqual({
        kind: 'resolved',
        metadata: NOTE_A.metadata,
        content: NOTE_A.content,
      });
    });
  });

  describe('GIVEN a single loop-detected note', () => {
    const transclusionNotes = [NOTE_A] as const;
    const ancestorPath = ['note-a'];

    it('WHEN note ID is in ancestor path THEN returns a single loopDetected TabNote', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result).toHaveLength(1);
      expect(result[0].kind).toBe('loopDetected');
    });

    it('WHEN note ID is in ancestor path THEN includes metadata', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result[0].metadata).toEqual(NOTE_A.metadata);
    });

    it('WHEN note ID is in ancestor path THEN includes loopPath string', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      if (result[0].kind !== 'loopDetected') {
        throw new Error('Expected loopDetected');
      }
      expect(result[0].loopPath).toBe('note-a -> note-a');
    });
  });

  describe('GIVEN multiple notes all resolved', () => {
    const transclusionNotes = [NOTE_A, NOTE_B, NOTE_C] as const;
    const ancestorPath = ['note-root'];

    it('WHEN no note ID is in ancestor path THEN returns all resolved', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result).toHaveLength(3);
      expect(result.every(tab => tab.kind === 'resolved')).toBe(true);
    });

    it('WHEN no note ID is in ancestor path THEN preserves input order', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result[0].metadata.id).toBe('note-a');
      expect(result[1].metadata.id).toBe('note-b');
      expect(result[2].metadata.id).toBe('note-c');
    });
  });

  describe('GIVEN multiple notes all loop-detected', () => {
    const transclusionNotes = [NOTE_A, NOTE_B] as const;
    const ancestorPath = ['note-a', 'note-b'];

    it('WHEN all note IDs are in ancestor path THEN returns all loopDetected', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result).toHaveLength(2);
      expect(result.every(tab => tab.kind === 'loopDetected')).toBe(true);
    });
  });

  describe('GIVEN multiple notes with mixed resolution', () => {
    const transclusionNotes = [NOTE_A, NOTE_B, NOTE_C] as const;
    // note-a is an ancestor (loop), note-b and note-c are not
    const ancestorPath = ['note-a'];

    it('WHEN some note IDs are in ancestor path THEN returns mixed kinds', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      expect(result).toHaveLength(3);
      expect(result[0].kind).toBe('loopDetected');
      expect(result[1].kind).toBe('resolved');
      expect(result[2].kind).toBe('resolved');
    });

    it('WHEN mixed THEN resolved notes include content', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      if (result[1].kind !== 'resolved') {
        throw new Error('Expected resolved');
      }
      expect(result[1].content).toEqual(NOTE_B.content);
    });

    it('WHEN mixed THEN loopDetected notes include loopPath', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      if (result[0].kind !== 'loopDetected') {
        throw new Error('Expected loopDetected');
      }
      expect(result[0].loopPath).toContain('note-a');
    });
  });

  describe('GIVEN empty input', () => {
    it('WHEN transclusionNotes is empty THEN returns empty array', () => {
      const result = buildTabNotes([], ['note-root']);

      expect(result).toEqual([]);
    });
  });

  describe('GIVEN a deeper ancestor path', () => {
    const transclusionNotes = [NOTE_B] as const;
    const ancestorPath = ['note-root', 'note-a', 'note-b'];

    it('WHEN note ID appears deeper in ancestor path THEN loopPath reflects full chain', () => {
      const result = buildTabNotes(transclusionNotes, ancestorPath);

      if (result[0].kind !== 'loopDetected') {
        throw new Error('Expected loopDetected');
      }
      expect(result[0].loopPath).toBe('note-b -> note-b');
    });
  });
});
