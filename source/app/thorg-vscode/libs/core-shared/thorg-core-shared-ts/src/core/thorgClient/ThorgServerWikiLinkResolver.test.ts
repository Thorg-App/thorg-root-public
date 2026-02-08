import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ThorgServerWikiLinkResolver } from './ThorgServerWikiLinkResolver';
import { WikiLinkResolverThorgServerClient } from './WikiLinkResolverThorgServerClient';
import {
  WikiLinkResolverMetadataApiResponse,
  WikiLinkResolverTransclusionApiResponse,
} from './data';

describe('ThorgServerWikiLinkResolver', () => {
  let resolver: ThorgServerWikiLinkResolver;
  let mockClient: {
    getMetadata: ReturnType<typeof vi.fn>;
    getTransclusionContent: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    mockClient = {
      getMetadata: vi.fn(),
      getTransclusionContent: vi.fn(),
    };

    resolver = new ThorgServerWikiLinkResolver(mockClient as unknown as WikiLinkResolverThorgServerClient);
  });

  describe('getMetadataForWikiLink', () => {
    it('GIVEN server returns one item WHEN called THEN returns mapped WikiLinkMetadata with NotePath branding', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverMetadataApiResponse = {
        items: [{ title: 'My Note', id: 'note-1', vaultName: 'vault-1', path: '/vault/my-note.md' }],
      };
      mockClient.getMetadata.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getMetadataForWikiLink({ target: 'my-note' });

      // THEN
      expect(result).toEqual([
        { title: 'My Note', id: 'note-1', vaultName: 'vault-1', path: '/vault/my-note.md' },
      ]);
    });

    it('GIVEN server returns two items WHEN called THEN returns array with two WikiLinkMetadata items', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverMetadataApiResponse = {
        items: [
          { title: 'Note A', id: 'id-a', vaultName: 'vault-1', path: '/v1/note-a.md' },
          { title: 'Note B', id: 'id-b', vaultName: 'vault-2', path: '/v2/note-b.md' },
        ],
      };
      mockClient.getMetadata.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getMetadataForWikiLink({ target: 'shared-note' });

      // THEN
      expect(result).toHaveLength(2);
    });

    it('GIVEN server returns empty items WHEN called THEN returns empty array', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverMetadataApiResponse = { items: [] };
      mockClient.getMetadata.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getMetadataForWikiLink({ target: 'nonexistent' });

      // THEN
      expect(result).toEqual([]);
    });

    it('GIVEN a WikiLinkTarget with selectedNoteId WHEN called THEN passes selectedNoteId in request', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverMetadataApiResponse = { items: [] };
      mockClient.getMetadata.mockResolvedValue(apiResponse);

      // WHEN
      await resolver.getMetadataForWikiLink({ target: 'my-note', selectedNoteId: 'sel-id-1' });

      // THEN
      expect(mockClient.getMetadata).toHaveBeenCalledWith({
        target: 'my-note',
        alias: undefined,
        selectedNoteId: 'sel-id-1',
      });
    });

    it('GIVEN a WikiLinkTarget with alias WHEN called THEN passes alias in request', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverMetadataApiResponse = { items: [] };
      mockClient.getMetadata.mockResolvedValue(apiResponse);

      // WHEN
      await resolver.getMetadataForWikiLink({ target: 'my-note', alias: 'My Alias' });

      // THEN
      expect(mockClient.getMetadata).toHaveBeenCalledWith({
        target: 'my-note',
        alias: 'My Alias',
        selectedNoteId: undefined,
      });
    });
  });

  describe('getTransclusionContent', () => {
    it('GIVEN server returns one transclusion item WHEN called THEN returns mapped TransclusionNote', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverTransclusionApiResponse = {
        items: [
          {
            title: 'My Note',
            id: 'note-1',
            vaultName: 'vault-1',
            path: '/vault/my-note.md',
            rawMarkdownWithoutFrontmatter: '# Hello World',
          },
        ],
      };
      mockClient.getTransclusionContent.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getTransclusionContent({ target: 'my-note' });

      // THEN
      expect(result).toEqual([
        {
          metadata: { title: 'My Note', id: 'note-1', vaultName: 'vault-1', path: '/vault/my-note.md' },
          content: { rawMarkdownWithoutFrontmatter: '# Hello World', vaultName: 'vault-1' },
        },
      ]);
    });

    it('GIVEN server returns two transclusion items WHEN called THEN returns array with two TransclusionNote items', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverTransclusionApiResponse = {
        items: [
          { title: 'A', id: 'a', vaultName: 'v1', path: '/v1/a.md', rawMarkdownWithoutFrontmatter: '# A' },
          { title: 'B', id: 'b', vaultName: 'v2', path: '/v2/b.md', rawMarkdownWithoutFrontmatter: '# B' },
        ],
      };
      mockClient.getTransclusionContent.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getTransclusionContent({ target: 'shared-note' });

      // THEN
      expect(result).toHaveLength(2);
    });

    it('GIVEN server returns empty items WHEN called THEN returns empty array', async () => {
      // GIVEN
      const apiResponse: WikiLinkResolverTransclusionApiResponse = { items: [] };
      mockClient.getTransclusionContent.mockResolvedValue(apiResponse);

      // WHEN
      const result = await resolver.getTransclusionContent({ target: 'nonexistent' });

      // THEN
      expect(result).toEqual([]);
    });
  });
});
