import { RelationshipApiReply } from './RelationshipApiReply';

/**
 * TypeScript mirror of server-side GraphApiEdgeReply.
 * API reply representation of a graph edge.
 *
 * Maps to: com.thorg.serverInterface.data.reply.GraphApiEdgeReply
 */
export interface GraphApiEdgeReply {
  /** ID of the source note */
  fromNoteId: string;

  /** ID of the target note */
  toNoteId: string;

  /** List of relationships between the notes */
  relationships: RelationshipApiReply[];
}
