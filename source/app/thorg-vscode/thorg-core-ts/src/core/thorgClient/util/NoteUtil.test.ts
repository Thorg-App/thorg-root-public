import { describe, it, expect } from 'vitest';
import { MatchedNotePreview, Note } from '@thorg/core-shared';
import { NoteUtil } from './NoteUtil';
import { TestPaths } from '../../../testUtil/path';

describe('NoteUtil', () => {
  describe('getVaultNameFromPath', () => {
    describe('GIVEN Unix paths', () => {
      it('WHEN path has forward slashes THEN extracts vault name', () => {
        const result = NoteUtil.getVaultNameFromPath('/home/user/vaults/my-vault');

        expect(result).toBe('my-vault');
      });

      it('WHEN path is just the name THEN returns the name', () => {
        const result = NoteUtil.getVaultNameFromPath('simple-vault');

        expect(result).toBe('simple-vault');
      });
    });

    describe('GIVEN Windows paths', () => {
      it('WHEN path has backslashes THEN extracts vault name', () => {
        const result = NoteUtil.getVaultNameFromPath('C:\\Users\\user\\vaults\\my-vault');

        expect(result).toBe('my-vault');
      });

      it('WHEN path has drive letter only THEN extracts vault name', () => {
        const result = NoteUtil.getVaultNameFromPath('D:\\vault');

        expect(result).toBe('vault');
      });
    });

    describe('GIVEN invalid paths', () => {
      it('WHEN path is empty THEN throws error', () => {
        expect(() => NoteUtil.getVaultNameFromPath('')).toThrow('Cannot extract vault name from path: ');
      });
    });
  });

  describe('vaultNameWithoutPath', () => {
    const createMatchedNotePreview = (vault: string): MatchedNotePreview => ({
      preview: {
        id: 'test-id',
        vault,
        name: 'test-note',
        parentIds: [],
        truncatedMarkdown: 'test content',
        description: null,
        title: 'Test Note',
      },
      matchScore: null,
    });

    it('WHEN vault has path THEN extracts vault name using getVaultNameFromPath', () => {
      const note = createMatchedNotePreview('/home/user/vaults/my-vault');

      const result = NoteUtil.vaultNameWithoutPath(note);

      expect(result).toBe('my-vault');
    });

    it('WHEN vault path uses backslashes THEN also works (cross-platform)', () => {
      const note = createMatchedNotePreview('C:\\Users\\user\\vaults\\my-vault');

      const result = NoteUtil.vaultNameWithoutPath(note);

      expect(result).toBe('my-vault');
    });
  });

  describe('getFilePath', () => {
    it('WHEN given a matched note preview THEN returns full file path', () => {
      const vaultPath = TestPaths.join(TestPaths.home(), 'vault');
      const note: MatchedNotePreview = {
        preview: {
          id: 'test-id',
          vault: vaultPath,
          name: 'my-note',
          parentIds: [],
          truncatedMarkdown: 'content',
          description: null,
          title: 'My Note',
        },
        matchScore: null,
      };

      const result = NoteUtil.getFilePath(note);

      expect(result).toBe(TestPaths.join(vaultPath, 'my-note.md'));
    });
  });

  describe('getFilePathFromNote', () => {
    it('WHEN given a note THEN returns full file path', () => {
      const vaultPath = TestPaths.join(TestPaths.home(), 'vault');
      const note: Note = {
        id: 'test-id',
        vault: vaultPath,
        name: 'my-note',
        md: 'content',
        description: null,
        title: 'My Note',
        anchorPoint: null,
      };

      const result = NoteUtil.getFilePathFromNote(note);

      expect(result).toBe(TestPaths.join(vaultPath, 'my-note.md'));
    });
  });
});
