/**
 * TypeScript mirror of server-side NamedRelationshipReply.
 * API reply representation of a named relationship.
 * Enhanced version that includes detailed information about relationship notes.
 *
 * Maps to: com.thorg.thorg.serverInterface.data.reply.graph.NamedRelationshipReply
 */
export interface NamedRelationshipReply {
  /** The name of the relationship */
  relationshipName: string;

  /** ID of the leader relationship note */
  leaderRelationshipNoteId: string;

  /** IDs of all notes involved in this relationship */
  allRelationshipNoteIds: string[];
}
