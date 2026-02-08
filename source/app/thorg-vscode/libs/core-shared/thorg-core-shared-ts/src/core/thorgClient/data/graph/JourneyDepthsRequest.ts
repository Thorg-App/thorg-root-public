/**
 * TypeScript mirror of server-side JourneyDepthsRequest.
 * Configures journey depths for different types of graph traversal.
 *
 * Maps to: com.thorg.serverInterface.data.request.JourneyDepthsRequest
 *
 * NOTE: Default values are set on the server side.
 */
export interface JourneyDepthsRequest {
  /** Depth for embed links. Default: unlimited (Int.MAX_VALUE) */
  embed?: number;

  /** Depth for hierarchy down links. Default: 1 */
  hierarchyDown?: number;

  /** Depth for hierarchy up links from origins. Default: unlimited (Int.MAX_VALUE) */
  hierarchyUpForOrigins?: number;

  /** Depth for named wiki links. Default: 1 */
  namedWikiLink?: number;

  /** Depth for unnamed wiki links. Default: 1 */
  unnamedWikiLink?: number;

  /** Depth for incoming embed links. Default: 1 */
  incomingEmbed?: number;

  /** Depth for incoming named wiki links. Default: 1 */
  incomingNamedWikiLink?: number;

  /** Depth for incoming unnamed wiki links. Default: 1 */
  incomingUnnamedWikiLink?: number;
}
