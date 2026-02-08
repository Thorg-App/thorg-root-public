import type { WikiLinkResolver } from '@thorg/core-data-only';

/** No-op WikiLinkResolver for tests that don't need wiki-link functionality. */
export const NO_OP_WIKI_LINK_RESOLVER: WikiLinkResolver = {
  getMetadataForWikiLink: async () => [],
  getTransclusionContent: async () => [],
};
