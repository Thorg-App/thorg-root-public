import {
  GraphVisualizationApiReply,
  GraphApiNodeReply,
  GraphApiEdgeReply,
  GraphLinkType,
} from '@thorg/core-shared';

interface GenerationOptions {
  /** Number of nodes to generate */
  nodeCount: number;
  /** Seed for random number generation to ensure consistent results */
  seed?: number;
}

/**
 * Generates mock GraphVisualizationApiReply data with specified number of nodes
 * and realistic graph relationships.
 *
 * Connection probabilities:
 * - 1 connection: 60%
 * - 2 connections: 30%
 * - 3 connections: 10%
 *
 * Link type probabilities:
 * - UNNAMED_WIKI_LINK: 70%
 * - EMBED: 20%
 * - HIERARCHY_DOWN: 10%
 */
export function generateMockGraphVisualizationData(
  nodeCount: number,
  seed: number = 42
): GraphVisualizationApiReply {
  // Simple seeded random number generator
  let randomSeed = seed;
  const random = (): number => {
    randomSeed = (randomSeed * 9301 + 49297) % 233280;
    return randomSeed / 233280;
  };

  const nodes: GraphApiNodeReply[] = [];
  const edges: GraphApiEdgeReply[] = [];
  const edgeSet = new Set<string>(); // Track existing edges to prevent duplicates

  // Generate nodes
  for (let i = 0; i < nodeCount; i++) {
    nodes.push({
      id: `node-${i}`,
      noteInGraphPreview: {
        id: `note-${i}`,
        title: `MockNote${i}`,
      },
      distanceFromClosestOrigin: Math.floor(i / Math.max(1, Math.sqrt(nodeCount))), // Distribute distances based on position
    });
  }

  // Generate connections for each node
  for (let i = 0; i < nodeCount; i++) {
    const fromNoteId = `note-${i}`;

    // Determine number of connections (weighted probability)
    const connectionRoll = random();
    let connectionCount: number;
    if (connectionRoll < 0.6) {
      connectionCount = 1;
    } else if (connectionRoll < 0.9) {
      connectionCount = 2;
    } else {
      connectionCount = 3;
    }

    // Create connections
    for (let j = 0; j < connectionCount; j++) {
      // Pick random target node (avoid self-references)
      let targetIndex: number;
      do {
        targetIndex = Math.floor(random() * nodeCount);
      } while (targetIndex === i);

      const toNoteId = `note-${targetIndex}`;
      const edgeKey = `${fromNoteId}->${toNoteId}`;

      // Skip if edge already exists
      if (edgeSet.has(edgeKey)) {
        continue;
      }

      // Determine link type (weighted probability)
      const linkTypeRoll = random();
      let linkType: GraphLinkType;
      if (linkTypeRoll < 0.7) {
        linkType = GraphLinkType.UNNAMED_WIKI_LINK;
      } else if (linkTypeRoll < 0.9) {
        linkType = GraphLinkType.EMBED;
      } else {
        linkType = GraphLinkType.HIERARCHY_DOWN;
      }

      edges.push({
        fromNoteId,
        toNoteId,
        relationships: [{ type: linkType }],
      });

      edgeSet.add(edgeKey);
    }
  }

  return {
    nodes,
    edges,
  };
}
