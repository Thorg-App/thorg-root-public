import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { Note, ThorgServerClient } from '@thorg/core-shared';

/**
 * Integration tests for wiki-link resolver.
 *
 * These tests verify that the TS client can successfully call the wiki-link
 * resolver endpoints on a real thorg server and receive valid responses.
 */
describe.sequential('ThorgServerClient.wikiLinkResolver.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.wikiLinkResolver.integtest');
  let client: ThorgServerClient;
  let knownNote: Note;

  beforeAll(async () => {
    out.infoNoWaiting('Starting wiki-link resolver integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();

    // Discover an existing note to use as a resolution target
    const allNoteIds = (await client.getAllNoteIds()).ids;
    expect(allNoteIds.length).toBeGreaterThan(0);
    knownNote = await client.getNoteById(allNoteIds[0]);
    out.infoNoWaiting('Server client obtained, using note for resolution tests');
  }, 30_000);

  describe('getMetadata', () => {
    describe('GIVEN a known note name', () => {
      it('WHEN getMetadata called THEN returns non-empty items with required fields', async () => {
        const response = await client.wikiLinkResolverClient.getMetadata({
          target: knownNote.name,
        });

        expect(response.items).toBeDefined();
        expect(response.items.length).toBeGreaterThan(0);

        const firstItem = response.items[0];
        expect(typeof firstItem.title).toBe('string');
        expect(typeof firstItem.id).toBe('string');
        expect(typeof firstItem.vaultName).toBe('string');
        expect(typeof firstItem.path).toBe('string');
      });
    });

    describe('GIVEN a non-existent note name', () => {
      it('WHEN getMetadata called THEN returns empty items or empty response', async () => {
        const response = await client.wikiLinkResolverClient.getMetadata({
          target: 'nonexistent-note-xyz-12345',
        });

        // Server may return {items: []} or an empty response body
        const items = response?.items ?? [];
        expect(items).toHaveLength(0);
      });
    });
  });

  describe('getTransclusionContent', () => {
    describe('GIVEN a known note name', () => {
      it('WHEN getTransclusionContent called THEN returns non-empty items with required fields', async () => {
        const response = await client.wikiLinkResolverClient.getTransclusionContent({
          target: knownNote.name,
        });

        expect(response.items).toBeDefined();
        expect(response.items.length).toBeGreaterThan(0);

        const firstItem = response.items[0];
        expect(typeof firstItem.title).toBe('string');
        expect(typeof firstItem.id).toBe('string');
        expect(typeof firstItem.vaultName).toBe('string');
        expect(typeof firstItem.path).toBe('string');
        expect(typeof firstItem.rawMarkdownWithoutFrontmatter).toBe('string');
      });
    });

    describe('GIVEN a non-existent note name', () => {
      it('WHEN getTransclusionContent called THEN returns empty items or empty response', async () => {
        const response = await client.wikiLinkResolverClient.getTransclusionContent({
          target: 'nonexistent-note-xyz-12345',
        });

        // Server may return {items: []} or an empty response body
        const items = response?.items ?? [];
        expect(items).toHaveLength(0);
      });
    });
  });
});
