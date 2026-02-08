import { GraphApiNodeReply } from './GraphApiNodeReply';
import { GraphApiEdgeReply } from './GraphApiEdgeReply';

/**
 * TypeScript mirror of server-side GraphVisualizationApiReply.
 * API reply for graph visualization requests.
 * Contains nodes and edges ready for consumption by visualization libraries like React Flow.
 *
 * Maps to: com.thorg.serverInterface.data.reply.GraphVisualizationApiReply
 */
export interface GraphVisualizationApiReply {
  /** List of nodes in the graph */
  nodes: GraphApiNodeReply[];

  /** List of edges in the graph */
  edges: GraphApiEdgeReply[];
}
