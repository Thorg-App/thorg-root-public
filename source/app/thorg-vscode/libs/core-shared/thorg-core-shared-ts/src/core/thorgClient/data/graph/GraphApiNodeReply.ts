import { NoteInGraphPreviewReply } from './NoteInGraphPreviewReply';

/**
 * TypeScript mirror of server-side GraphApiNodeReply.
 * API reply representation of a graph node.
 *
 * Maps to: com.thorg.serverInterface.data.reply.GraphApiNodeReply
 */
export interface GraphApiNodeReply {
  /** The unique identifier of the node */
  id: string;

  /** Preview information for the note */
  noteInGraphPreview: NoteInGraphPreviewReply;

  /**
   * Will be 0 when we are at origin. Origin in this context is one of the starting
   * nodes of the traversal.
   */
  distanceFromClosestOrigin: number;
}

/**
 * Helper function to check if a node is an origin node.
 * Origin means that it was requested during the graph request.
 *
 * Maps to: com.thorg.serverInterface.data.reply.isOrigin()
 */
export function isOrigin(node: GraphApiNodeReply): boolean {
  return node.distanceFromClosestOrigin === 0;
}
