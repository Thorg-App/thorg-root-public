import { JourneyDepthsRequest } from './JourneyDepthsRequest';

/**
 * TypeScript mirror of server-side OriginWithDepth.
 * Represents a single origin node with its journey depth configuration.
 *
 * Maps to: com.thorg.serverInterface.data.request.OriginWithDepth
 */
export interface OriginWithDepth {
  /** The ID of the note to use as origin point */
  noteId: string;

  /** Configuration for journey depths from this origin */
  journeyDepths: JourneyDepthsRequest;
}
