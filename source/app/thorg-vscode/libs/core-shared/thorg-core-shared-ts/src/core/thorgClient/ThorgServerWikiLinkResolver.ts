import {
  WikiLinkTarget,
  WikiLinkMetadata,
  TransclusionNote,
  WikiLinkResolver,
  NotePath,
} from '@thorg/core-data-only';
import { WikiLinkResolvedNoteApiItem, WikiLinkResolverApiRequest } from './data';
import { WikiLinkResolverThorgServerClient } from './WikiLinkResolverThorgServerClient';

/**
 * {@link WikiLinkResolver} implementation backed by the Thorg server.
 *
 * Delegates HTTP communication to {@link WikiLinkResolverThorgServerClient}
 * and maps API DTOs to domain types, applying {@link NotePath} branding
 * at the boundary.
 */
export class ThorgServerWikiLinkResolver implements WikiLinkResolver {
  constructor(private readonly client: WikiLinkResolverThorgServerClient) {}

  async getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<readonly WikiLinkMetadata[]> {
    const request = ThorgServerWikiLinkResolver.toApiRequest(wikiLinkTarget);
    const response = await this.client.getMetadata(request);

    return response.items.map(ThorgServerWikiLinkResolver.toMetadata);
  }

  async getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]> {
    const request = ThorgServerWikiLinkResolver.toApiRequest(wikiLinkTarget);
    const response = await this.client.getTransclusionContent(request);

    return response.items.map((item) => ({
      metadata: ThorgServerWikiLinkResolver.toMetadata(item),
      content: {
        rawMarkdownWithoutFrontmatter: item.rawMarkdownWithoutFrontmatter,
        vaultName: item.vaultName,
      },
    }));
  }

  /** Maps a resolved note API item to domain {@link WikiLinkMetadata}, applying {@link NotePath} branding. */
  private static toMetadata(item: WikiLinkResolvedNoteApiItem): WikiLinkMetadata {
    return {
      title: item.title,
      id: item.id,
      vaultName: item.vaultName,
      path: item.path as NotePath,
    };
  }

  private static toApiRequest(wikiLinkTarget: WikiLinkTarget): WikiLinkResolverApiRequest {
    return {
      target: wikiLinkTarget.target,
      alias: wikiLinkTarget.alias,
      selectedNoteId: wikiLinkTarget.selectedNoteId,
    };
  }
}
