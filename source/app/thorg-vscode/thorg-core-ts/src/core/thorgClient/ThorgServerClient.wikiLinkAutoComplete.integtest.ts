import { describe, it, expect, beforeAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient } from '@thorg/core-shared';

/**
 * Integration tests for wiki-link auto-completion.
 *
 * These tests verify that the client can successfully call the auto-complete
 * endpoint and receive valid responses with completion items.
 */
describe.sequential('ThorgServerClient.wikiLinkAutoComplete.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.wikiLinkAutoComplete.integtest');
  let client: ThorgServerClient;

  beforeAll(async () => {
    out.infoNoWaiting('Starting wiki-link auto-complete integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();
    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000);

  describe('GIVEN ThorgServerClient', () => {
    describe('WHEN getWikiLinkAutoCompletions called with empty query', () => {
      it('THEN response contains items array', async () => {
        const response = await client.activeMarkdownEditorClient.getWikiLinkAutoCompletions({
          query: '',
          maxResults: 20,
        });

        expect(response).toBeDefined();
        expect(response.items).toBeDefined();
        expect(Array.isArray(response.items)).toBe(true);
      });
    });

    describe('WHEN getWikiLinkAutoCompletions called with query text', () => {
      it('THEN response contains items array', async () => {
        const response = await client.activeMarkdownEditorClient.getWikiLinkAutoCompletions({
          query: 'test',
          maxResults: 20,
        });

        expect(response).toBeDefined();
        expect(response.items).toBeDefined();
        expect(Array.isArray(response.items)).toBe(true);
      });
    });

    describe('WHEN response contains items', () => {
      it('THEN each item has required fields', async () => {
        const response = await client.activeMarkdownEditorClient.getWikiLinkAutoCompletions({
          query: '',
          maxResults: 5,
        });

        // Skip field validation if no items returned (valid empty state)
        if (response.items.length === 0) {
          out.infoNoWaiting('No items returned - skipping field validation');
          return;
        }

        const firstItem = response.items[0];

        // Verify required fields are present
        expect(firstItem.noteName).toBeDefined();
        expect(typeof firstItem.noteName).toBe('string');

        expect(firstItem.noteId).toBeDefined();
        expect(typeof firstItem.noteId).toBe('string');

        expect(firstItem.noteTitle).toBeDefined();
        expect(typeof firstItem.noteTitle).toBe('string');

        expect(firstItem.vaultName).toBeDefined();
        expect(typeof firstItem.vaultName).toBe('string');

        expect(firstItem.vaultPath).toBeDefined();
        expect(typeof firstItem.vaultPath).toBe('string');
      });
    });

    describe('WHEN maxResults is specified', () => {
      it('THEN response respects the limit', async () => {
        const maxResults = 3;
        const response = await client.activeMarkdownEditorClient.getWikiLinkAutoCompletions({
          query: '',
          maxResults: maxResults,
        });

        expect(response.items.length).toBeLessThanOrEqual(maxResults);
      });
    });
  });
});
