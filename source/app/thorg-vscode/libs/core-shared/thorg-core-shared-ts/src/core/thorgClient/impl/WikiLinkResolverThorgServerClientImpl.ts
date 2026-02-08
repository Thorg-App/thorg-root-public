import {
  WikiLinkResolverApiRequest,
  WikiLinkResolverMetadataApiResponse,
  WikiLinkResolverTransclusionApiResponse,
} from '../data';
import { WikiLinkResolverThorgServerClient } from '../WikiLinkResolverThorgServerClient';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

/** Implementation of wiki link resolver client operations. */
export class WikiLinkResolverThorgServerClientImpl implements WikiLinkResolverThorgServerClient {
  constructor(private readonly l0Client: ThorgServerClientL0) {}

  async getMetadata(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverMetadataApiResponse> {
    return await this.l0Client.postCallWithRequest<WikiLinkResolverMetadataApiResponse>(
      'vsc/api/per-view/wiki-link-resolver/metadata',
      request
    );
  }

  async getTransclusionContent(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverTransclusionApiResponse> {
    return await this.l0Client.postCallWithRequest<WikiLinkResolverTransclusionApiResponse>(
      'vsc/api/per-view/wiki-link-resolver/transclusion-content',
      request
    );
  }
}
