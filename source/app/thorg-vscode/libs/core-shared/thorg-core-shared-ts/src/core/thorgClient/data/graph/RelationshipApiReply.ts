import { GraphLinkType } from './GraphLinkType';
import { NamedRelationshipReply } from './NamedRelationshipReply';

/**
 * TypeScript mirror of server-side RelationshipApiReply.
 * API reply representation of a relationship between nodes.
 *
 * Maps to: com.thorg.thorg.serverInterface.data.reply.graph.RelationshipApiReply
 */
export interface RelationshipApiReply {
  /** The type of link/relationship */
  type: GraphLinkType;

  /** Additional information for named relationships (optional) */
  namedRelationship?: NamedRelationshipReply;
}
