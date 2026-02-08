/**
 * @vitest-environment node
 *
 * Unit tests for loopDetection.ts - pure function loop detection.
 */

import { describe, it, expect } from 'vitest';
import { detectLoop } from './loopDetection';

describe('detectLoop', () => {
  describe('GIVEN an empty ancestor path', () => {
    const ancestorPath: string[] = [];

    it('WHEN checking any noteId THEN returns no loop', () => {
      const result = detectLoop(ancestorPath, 'any-note');
      expect(result).toEqual({ isLoop: false });
    });
  });

  describe('GIVEN a single-element ancestor path', () => {
    const ancestorPath = ['note-a'];

    it('WHEN noteId is different THEN returns no loop', () => {
      const result = detectLoop(ancestorPath, 'note-b');
      expect(result).toEqual({ isLoop: false });
    });

    it('WHEN noteId matches (self-reference) THEN returns loop with path', () => {
      const result = detectLoop(ancestorPath, 'note-a');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-a -> note-a');
    });
  });

  describe('GIVEN a two-element ancestor path [a, b]', () => {
    const ancestorPath = ['note-a', 'note-b'];

    it('WHEN noteId is different THEN returns no loop', () => {
      const result = detectLoop(ancestorPath, 'note-c');
      expect(result).toEqual({ isLoop: false });
    });

    it('WHEN noteId matches first element (A->B->A) THEN returns loop', () => {
      const result = detectLoop(ancestorPath, 'note-a');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-a -> note-b -> note-a');
    });

    it('WHEN noteId matches second element (B->B) THEN returns loop', () => {
      const result = detectLoop(ancestorPath, 'note-b');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-b -> note-b');
    });
  });

  describe('GIVEN a deep ancestor path [a, b, c, d]', () => {
    const ancestorPath = ['note-a', 'note-b', 'note-c', 'note-d'];

    it('WHEN noteId is different THEN returns no loop', () => {
      const result = detectLoop(ancestorPath, 'note-e');
      expect(result).toEqual({ isLoop: false });
    });

    it('WHEN noteId matches middle element (B->C->D->B) THEN returns loop from that point', () => {
      const result = detectLoop(ancestorPath, 'note-b');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-b -> note-c -> note-d -> note-b');
    });

    it('WHEN noteId matches first element THEN returns full loop path', () => {
      const result = detectLoop(ancestorPath, 'note-a');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-a -> note-b -> note-c -> note-d -> note-a');
    });

    it('WHEN noteId matches last element THEN returns minimal loop', () => {
      const result = detectLoop(ancestorPath, 'note-d');
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('note-d -> note-d');
    });
  });

  describe('GIVEN a getNoteTitle function', () => {
    const ancestorPath = ['note-001', 'note-002'];
    const titleMap: Record<string, string> = {
      'note-001': 'Welcome',
      'note-002': 'Getting Started',
    };
    const getNoteTitle = (id: string) => titleMap[id] ?? id;

    it('WHEN loop detected THEN uses titles in path string', () => {
      const result = detectLoop(ancestorPath, 'note-001', getNoteTitle);
      expect(result.isLoop).toBe(true);
      expect(result.loopPath).toBe('Welcome -> Getting Started -> Welcome');
    });

    it('WHEN no loop THEN result has no loopPath', () => {
      const result = detectLoop(ancestorPath, 'note-003', getNoteTitle);
      expect(result.isLoop).toBe(false);
      expect(result.loopPath).toBeUndefined();
    });
  });

  describe('GIVEN edge cases', () => {
    it('WHEN ancestorPath is readonly THEN function does not mutate it', () => {
      const original = ['a', 'b', 'c'] as const;
      const copy = [...original];
      detectLoop(original, 'a');
      expect(original).toEqual(copy);
    });

    it('WHEN noteId is empty string THEN handles correctly', () => {
      const result = detectLoop(['', 'a'], '');
      expect(result.isLoop).toBe(true);
      // Path: '' -> 'a' -> '' (the loop starts from first empty string)
      expect(result.loopPath).toBe(' -> a -> ');
    });
  });
});
