import {
  WikiLinkResolverApiRequest,
  WikiLinkResolverMetadataApiResponse,
  WikiLinkResolverTransclusionApiResponse,
} from './data';

/**
 * Client interface for wiki link resolver operations.
 *
 * Access via {@link ThorgServerClient.wikiLinkResolverClient}.
 */
export interface WikiLinkResolverThorgServerClient {
  /** Resolve wiki link target to note metadata. */
  getMetadata(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverMetadataApiResponse>;

  /** Resolve wiki link target to transclusion content (metadata + markdown body). */
  getTransclusionContent(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverTransclusionApiResponse>;
}
