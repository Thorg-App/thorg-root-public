import { OriginWithDepth } from './OriginWithDepth';

/**
 * TypeScript mirror of server-side GraphVisualizationRequest.
 * API request for graph visualization data.
 * Supports multiple origins with different journey depths per origin.
 *
 * Maps to: com.thorg.serverInterface.data.request.GraphVisualizationRequest
 */
export interface GraphVisualizationRequest {
  /** List of origin nodes with their journey depth configurations */
  origins: OriginWithDepth[];
}
