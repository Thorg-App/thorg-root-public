import { describe, it, expect, beforeEach, vi } from 'vitest';
import { WikiLinkResolverThorgServerClientImpl } from './WikiLinkResolverThorgServerClientImpl';
import {
  WikiLinkResolverApiRequest,
  WikiLinkResolverMetadataApiResponse,
  WikiLinkResolverTransclusionApiResponse,
} from '../data';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

describe('WikiLinkResolverThorgServerClientImpl', () => {
  let client: WikiLinkResolverThorgServerClientImpl;
  let mockL0Client: {
    getCallWithRequest: ReturnType<typeof vi.fn>;
    postCallWithRequest: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    mockL0Client = {
      postCallWithRequest: vi.fn(),
      getCallWithRequest: vi.fn(),
    };

    client = new WikiLinkResolverThorgServerClientImpl(mockL0Client as unknown as ThorgServerClientL0);
  });

  describe('getMetadata', () => {
    it('GIVEN a valid request WHEN getMetadata is called THEN should POST to wiki-link-resolver/metadata', async () => {
      // GIVEN
      const request: WikiLinkResolverApiRequest = { target: 'my-note' };
      const expectedResponse: WikiLinkResolverMetadataApiResponse = {
        items: [{ title: 'My Note', id: 'note-1', vaultName: 'vault-1', path: '/vault/my-note.md' }],
      };
      mockL0Client.postCallWithRequest.mockResolvedValue(expectedResponse);

      // WHEN
      const result = await client.getMetadata(request);

      // THEN
      expect(mockL0Client.postCallWithRequest).toHaveBeenCalledWith(
        'vsc/api/per-view/wiki-link-resolver/metadata',
        request
      );
      expect(result).toEqual(expectedResponse);
    });
  });

  describe('getTransclusionContent', () => {
    it('GIVEN a valid request WHEN getTransclusionContent is called THEN should POST to wiki-link-resolver/transclusion-content', async () => {
      // GIVEN
      const request: WikiLinkResolverApiRequest = { target: 'my-note' };
      const expectedResponse: WikiLinkResolverTransclusionApiResponse = {
        items: [
          {
            title: 'My Note',
            id: 'note-1',
            vaultName: 'vault-1',
            path: '/vault/my-note.md',
            rawMarkdownWithoutFrontmatter: '# Hello',
          },
        ],
      };
      mockL0Client.postCallWithRequest.mockResolvedValue(expectedResponse);

      // WHEN
      const result = await client.getTransclusionContent(request);

      // THEN
      expect(mockL0Client.postCallWithRequest).toHaveBeenCalledWith(
        'vsc/api/per-view/wiki-link-resolver/transclusion-content',
        request
      );
      expect(result).toEqual(expectedResponse);
    });
  });
});
