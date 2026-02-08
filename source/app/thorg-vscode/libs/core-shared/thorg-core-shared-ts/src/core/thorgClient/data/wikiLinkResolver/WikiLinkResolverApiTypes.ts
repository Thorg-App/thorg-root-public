/**
 * TypeScript DTOs mirroring the Kotlin server wiki link resolver API types.
 *
 * These interfaces define the wire format for communication with the
 * wiki link resolver server endpoints. Field values are plain strings;
 * branding (e.g., `NotePath`) is applied in the mapping layer.
 */

/** Request body for wiki link resolver endpoints. */
export interface WikiLinkResolverApiRequest {
  readonly target: string;
  readonly alias?: string | null;
  readonly selectedNoteId?: string | null;
}

/** Response from the metadata endpoint. */
export interface WikiLinkResolverMetadataApiResponse {
  readonly items: WikiLinkResolvedNoteApiItem[];
}

/** A single resolved note in the metadata response. */
export interface WikiLinkResolvedNoteApiItem {
  readonly title: string;
  readonly id: string;
  readonly vaultName: string;
  readonly path: string;
}

/** Response from the transclusion content endpoint. */
export interface WikiLinkResolverTransclusionApiResponse {
  readonly items: WikiLinkResolvedTransclusionApiItem[];
}

/** A single resolved transclusion note in the transclusion response. */
export interface WikiLinkResolvedTransclusionApiItem {
  readonly title: string;
  readonly id: string;
  readonly vaultName: string;
  readonly path: string;
  readonly rawMarkdownWithoutFrontmatter: string;
}
