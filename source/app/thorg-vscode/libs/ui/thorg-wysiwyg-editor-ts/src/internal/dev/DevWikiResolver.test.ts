/**
 * @vitest-environment node
 */
import { describe, it, expect, beforeEach } from 'vitest';
import { DevWikiResolver, DEV_NOTES, DEV_CURRENT_NOTE_ID, findNoteById } from './DevWikiResolver';
import type { WikiLinkTarget, NotePath } from '@thorg/core-data-only';

describe('DevWikiResolver', () => {
  let resolver: DevWikiResolver;

  beforeEach(() => {
    resolver = new DevWikiResolver();
  });

  describe('getMetadataForWikiLink', () => {
    describe('GIVEN a single-vault note target', () => {
      const singleVaultTestCases: Array<{
        target: string;
        expectedTitle: string;
        expectedId: string;
        expectedVaultName: string;
        expectedPath: string;
      }> = [
        { target: 'welcome', expectedTitle: 'Welcome Note', expectedId: 'note-001', expectedVaultName: 'default-vault', expectedPath: '/mock/default-vault/welcome.md' },
        { target: 'features', expectedTitle: 'Features Overview', expectedId: 'note-003', expectedVaultName: 'default-vault', expectedPath: '/mock/default-vault/features.md' },
        { target: 'tips-and-tricks', expectedTitle: 'Tips and Tricks', expectedId: 'note-004', expectedVaultName: 'default-vault', expectedPath: '/mock/default-vault/tips-and-tricks.md' },
        { target: 'loop-test-a', expectedTitle: 'Loop Test A', expectedId: 'note-005', expectedVaultName: 'default-vault', expectedPath: '/mock/default-vault/loop-test-a.md' },
      ];

      singleVaultTestCases.forEach(({ target, expectedTitle, expectedId, expectedVaultName, expectedPath }) => {
        it(`WHEN called with "${target}" THEN returns single-element array with correct metadata`, async () => {
          const wikiLinkTarget: WikiLinkTarget = { target };

          const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

          expect(result).toEqual([{ title: expectedTitle, id: expectedId, vaultName: expectedVaultName, path: expectedPath as NotePath }]);
        });
      });
    });

    describe('GIVEN a multi-vault note target "shared-concept"', () => {
      const wikiLinkTarget: WikiLinkTarget = { target: 'shared-concept' };

      it('WHEN called THEN returns two metadata entries', async () => {
        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result).toHaveLength(2);
      });

      it('WHEN called THEN first entry is from work-vault', async () => {
        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result[0]).toEqual({
          title: 'Shared Concept (Work)',
          id: 'note-shared-work',
          vaultName: 'work-vault',
          path: '/mock/work-vault/shared-concept.md' as NotePath,
        });
      });

      it('WHEN called THEN second entry is from personal-vault', async () => {
        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result[1]).toEqual({
          title: 'Shared Concept (Personal)',
          id: 'note-shared-personal',
          vaultName: 'personal-vault',
          path: '/mock/personal-vault/shared-concept.md' as NotePath,
        });
      });
    });

    describe('GIVEN a multi-vault note target "multi-with-loop"', () => {
      const wikiLinkTarget: WikiLinkTarget = { target: 'multi-with-loop' };

      it('WHEN called THEN returns two metadata entries from vault-a and vault-b', async () => {
        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result).toEqual([
          { title: 'Multi Loop (Vault A)', id: 'note-multi-loop-a', vaultName: 'vault-a', path: '/mock/vault-a/multi-with-loop.md' as NotePath },
          { title: 'Multi Loop (Vault B)', id: 'note-multi-loop-b', vaultName: 'vault-b', path: '/mock/vault-b/multi-with-loop.md' as NotePath },
        ]);
      });
    });

    describe('GIVEN a non-existent note target', () => {
      it('WHEN called with "does-not-exist" THEN returns empty array', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'does-not-exist' };

        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result).toEqual([]);
      });
    });

    describe('GIVEN a wiki link target with alias', () => {
      it('WHEN called with target containing alias THEN alias does not affect lookup', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'welcome', alias: 'Custom Alias' };

        const result = await resolver.getMetadataForWikiLink(wikiLinkTarget);

        expect(result).toHaveLength(1);
        expect(result[0].title).toBe('Welcome Note');
        expect(result[0].id).toBe('note-001');
        expect(result[0].vaultName).toBe('default-vault');
      });
    });
  });

  describe('getTransclusionContent', () => {
    describe('GIVEN a single-vault note target', () => {
      it('WHEN called with "tips-and-tricks" THEN returns single transclusion note with Pro Tips', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'tips-and-tricks' };

        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result).toHaveLength(1);
        expect(result[0].content.rawMarkdownWithoutFrontmatter).toContain('## Pro Tips');
      });

      it('WHEN called with "welcome" THEN returns transclusion note with matching metadata and content', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'welcome' };

        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result).toHaveLength(1);
        expect(result[0].metadata).toEqual({
          title: 'Welcome Note',
          id: 'note-001',
          vaultName: 'default-vault',
          path: '/mock/default-vault/welcome.md' as NotePath,
        });
        expect(result[0].content.rawMarkdownWithoutFrontmatter).toContain('[[getting-started]]');
        expect(result[0].content.vaultName).toBe('default-vault');
      });
    });

    describe('GIVEN a multi-vault note target "shared-concept"', () => {
      const wikiLinkTarget: WikiLinkTarget = { target: 'shared-concept' };

      it('WHEN called THEN returns two transclusion notes', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result).toHaveLength(2);
      });

      it('WHEN called THEN each note has consistent vaultName in metadata and content', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        result.forEach(note => {
          expect(note.metadata.vaultName).toBe(note.content.vaultName);
        });
      });

      it('WHEN called THEN work-vault note contains work-related content', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result[0].metadata.vaultName).toBe('work-vault');
        expect(result[0].content.rawMarkdownWithoutFrontmatter).toContain('Work-related');
      });

      it('WHEN called THEN personal-vault note contains personal content', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result[1].metadata.vaultName).toBe('personal-vault');
        expect(result[1].content.rawMarkdownWithoutFrontmatter).toContain('Personal perspective');
      });
    });

    describe('GIVEN a multi-vault target with self-referencing loop "multi-with-loop"', () => {
      const wikiLinkTarget: WikiLinkTarget = { target: 'multi-with-loop' };

      it('WHEN called THEN vault-a note contains self-referencing transclusion', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result[0].metadata.vaultName).toBe('vault-a');
        expect(result[0].content.rawMarkdownWithoutFrontmatter).toContain('![[multi-with-loop]]');
      });

      it('WHEN called THEN vault-b note has clean content', async () => {
        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result[1].metadata.vaultName).toBe('vault-b');
        expect(result[1].content.rawMarkdownWithoutFrontmatter).not.toContain('![[');
      });
    });

    describe('GIVEN a non-existent note target', () => {
      it('WHEN called with "does-not-exist" THEN returns empty array', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'does-not-exist' };

        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result).toEqual([]);
      });
    });

    describe('GIVEN a wiki link target with alias', () => {
      it('WHEN called with target containing alias THEN alias does not affect content lookup', async () => {
        const wikiLinkTarget: WikiLinkTarget = { target: 'welcome', alias: 'Ignored Alias' };

        const result = await resolver.getTransclusionContent(wikiLinkTarget);

        expect(result).toHaveLength(1);
        expect(result[0].content.rawMarkdownWithoutFrontmatter).toContain('# Welcome');
      });
    });
  });

  describe('findNoteById', () => {
    it('WHEN called with existing ID "note-001" THEN returns welcome note', () => {
      const result = findNoteById('note-001');

      expect(result).toBeDefined();
      expect(result?.title).toBe('Welcome Note');
      expect(result?.content).toContain('# Welcome');
    });

    it('WHEN called with existing ID "note-005" THEN returns loop-test-a note', () => {
      const result = findNoteById('note-005');

      expect(result).toBeDefined();
      expect(result?.title).toBe('Loop Test A');
    });

    it('WHEN called with multi-vault ID "note-shared-work" THEN returns the work vault note', () => {
      const result = findNoteById('note-shared-work');

      expect(result).toBeDefined();
      expect(result?.title).toBe('Shared Concept (Work)');
      expect(result?.vaultName).toBe('work-vault');
    });

    it('WHEN called with multi-vault ID "note-shared-personal" THEN returns the personal vault note', () => {
      const result = findNoteById('note-shared-personal');

      expect(result).toBeDefined();
      expect(result?.title).toBe('Shared Concept (Personal)');
      expect(result?.vaultName).toBe('personal-vault');
    });

    it('WHEN called with non-existent ID "nonexistent" THEN returns undefined', () => {
      const result = findNoteById('nonexistent');

      expect(result).toBeUndefined();
    });
  });

  describe('DEV_NOTES', () => {
    const expectedNoteKeys = [
      'welcome',
      'getting-started',
      'features',
      'tips-and-tricks',
      'loop-test-a',
      'loop-test-b',
      'deep-nest',
      'self-reference',
      'html-elements-test',
      'shared-concept',
      'multi-with-loop',
    ];

    it('should contain all 11 required test note targets', () => {
      expect(Object.keys(DEV_NOTES)).toHaveLength(11);
    });

    expectedNoteKeys.forEach((key) => {
      it(`should contain note target "${key}" as a non-empty array`, () => {
        expect(DEV_NOTES[key]).toBeDefined();
        expect(DEV_NOTES[key].length).toBeGreaterThan(0);
      });
    });

    it('should have single-vault notes as length-1 arrays', () => {
      expect(DEV_NOTES['welcome']).toHaveLength(1);
      expect(DEV_NOTES['features']).toHaveLength(1);
    });

    it('should have multi-vault notes as length-2 arrays', () => {
      expect(DEV_NOTES['shared-concept']).toHaveLength(2);
      expect(DEV_NOTES['multi-with-loop']).toHaveLength(2);
    });

    it('should have vaultName on every note', () => {
      for (const notes of Object.values(DEV_NOTES)) {
        notes.forEach(note => {
          expect(note.vaultName).toBeTruthy();
        });
      }
    });
  });

  describe('DEV_CURRENT_NOTE_ID', () => {
    it('should be defined as a non-empty string', () => {
      expect(DEV_CURRENT_NOTE_ID).toBeTruthy();
      expect(typeof DEV_CURRENT_NOTE_ID).toBe('string');
    });

    it('should NOT match any note ID in DEV_NOTES (ensures initial state is separate)', () => {
      const noteIds = Object.values(DEV_NOTES).flatMap(notes => notes.map(note => note.id));

      expect(noteIds).not.toContain(DEV_CURRENT_NOTE_ID);
    });

    it('should NOT be a key in DEV_NOTES', () => {
      expect(DEV_NOTES[DEV_CURRENT_NOTE_ID]).toBeUndefined();
    });
  });
});
