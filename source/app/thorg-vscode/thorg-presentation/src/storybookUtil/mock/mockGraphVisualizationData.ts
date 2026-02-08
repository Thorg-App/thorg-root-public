import { GraphVisualizationApiReply, GraphLinkType } from '@thorg/core-shared';
import { generateMockGraphVisualizationData } from './generateMockGraphVisualizationData';

/**
 * Mock GraphVisualizationApiReply data for testing and Storybook
 *
 * Based on the test graph from
 * [test graph-1 (larger test graph)](thorg://notes/u4jtjklmjx4uug1x3z5q05g) but
 * reserving the right to modify it for better Storybook visualization.
 *
 * Represents hierarchical and linking relationships including cycles and embeds
 */
export const mockGraphVisualizationData: GraphVisualizationApiReply = {
  nodes: [
    {
      id: 'note-ancestor',
      noteInGraphPreview: {
        id: 'note-ancestor',
        title: 'Ancestor',
      },
      distanceFromClosestOrigin: 2,
    },
    {
      id: 'note-parent',
      noteInGraphPreview: {
        id: 'note-parent',
        title: 'Parent',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-central',
      noteInGraphPreview: {
        id: 'note-central',
        title: 'CentralNote',
      },
      distanceFromClosestOrigin: 0,
    },
    {
      id: 'note-child1',
      noteInGraphPreview: {
        id: 'note-child1',
        title: 'ChildNote1',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-child2',
      noteInGraphPreview: {
        id: 'note-child2',
        title: 'ChildNote2',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-child3-embedded',
      noteInGraphPreview: {
        id: 'note-child3-embedded',
        title: 'ChildNote3-Embedded',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-links-to-central1',
      noteInGraphPreview: {
        id: 'note-links-to-central1',
        title: 'LinksToCentral1',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-links-to-central2',
      noteInGraphPreview: {
        id: 'note-links-to-central2',
        title: 'LinksToCentral2',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-embed1',
      noteInGraphPreview: {
        id: 'note-embed1',
        title: 'Embed1',
      },
      distanceFromClosestOrigin: 1,
    },
    {
      id: 'note-embed1-1',
      noteInGraphPreview: {
        id: 'note-embed1-1',
        title: 'Embed1_1',
      },
      distanceFromClosestOrigin: 2,
    },
    {
      id: 'note-linked-from-embed1a',
      noteInGraphPreview: {
        id: 'note-linked-from-embed1a',
        title: 'LinkedFromEmbed1A',
      },
      distanceFromClosestOrigin: 2,
    },
    {
      id: 'note-linked-from-embed1b',
      noteInGraphPreview: {
        id: 'note-linked-from-embed1b',
        title: 'LinkedFromEmbed1B',
      },
      distanceFromClosestOrigin: 2,
    },
    {
      id: 'note-links-to-embed1',
      noteInGraphPreview: {
        id: 'note-links-to-embed1',
        title: 'LinksToEmbed1',
      },
      distanceFromClosestOrigin: 2,
    },
    {
      id: 'note-links-to-embed1-1-a',
      noteInGraphPreview: {
        id: 'note-links-to-embed1-1-a',
        title: 'LinksToEmbed1_1_A',
      },
      distanceFromClosestOrigin: 3,
    },
    {
      id: 'note-links-to-embed1-1-b',
      noteInGraphPreview: {
        id: 'note-links-to-embed1-1-b',
        title: 'LinksToEmbed1_1_B',
      },
      distanceFromClosestOrigin: 3,
    },
    {
      id: 'note-linked-from-embed1-1',
      noteInGraphPreview: {
        id: 'note-linked-from-embed1-1',
        title: 'LinkedFromEmbed1_1',
      },
      distanceFromClosestOrigin: 3,
    },
  ],
  edges: [
    // Hierarchy relationships (hier)
    {
      fromNoteId: 'note-ancestor',
      toNoteId: 'note-parent',
      relationships: [{ type: GraphLinkType.HIERARCHY_DOWN }],
    },
    {
      fromNoteId: 'note-parent',
      toNoteId: 'note-central',
      relationships: [{ type: GraphLinkType.HIERARCHY_DOWN }],
    },
    {
      fromNoteId: 'note-central',
      toNoteId: 'note-child1',
      relationships: [{ type: GraphLinkType.HIERARCHY_DOWN }],
    },
    {
      fromNoteId: 'note-central',
      toNoteId: 'note-child2',
      relationships: [{ type: GraphLinkType.HIERARCHY_DOWN }],
    },
    {
      fromNoteId: 'note-central',
      toNoteId: 'note-child3-embedded',
      relationships: [
        {
          type: GraphLinkType.HIERARCHY_DOWN,
        },
        {
          type: GraphLinkType.EMBED,
        },
      ],
    },
    // Wiki link relationships (wl) - including circular reference
    {
      fromNoteId: 'note-child1',
      toNoteId: 'note-central',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK }],
    },
    // Backlink relationships (bl) - represented as reverse edges
    {
      fromNoteId: 'note-links-to-central1',
      toNoteId: 'note-central',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK_INCOMING }],
    },
    {
      fromNoteId: 'note-links-to-central2',
      toNoteId: 'note-central',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK_INCOMING }],
    },
    // Embed relationships
    {
      fromNoteId: 'note-central',
      toNoteId: 'note-embed1',
      relationships: [{ type: GraphLinkType.EMBED }],
    },
    {
      fromNoteId: 'note-embed1',
      toNoteId: 'note-embed1-1',
      relationships: [{ type: GraphLinkType.EMBED }],
    },
    // Wiki links from embeds
    {
      fromNoteId: 'note-embed1',
      toNoteId: 'note-linked-from-embed1a',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK }],
    },
    {
      fromNoteId: 'note-embed1',
      toNoteId: 'note-linked-from-embed1b',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK }],
    },
    // Circular link back to central from embed-linked note
    {
      fromNoteId: 'note-linked-from-embed1a',
      toNoteId: 'note-central',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK }],
    },
    // Backlinks to embeds
    {
      fromNoteId: 'note-links-to-embed1',
      toNoteId: 'note-embed1',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK_INCOMING }],
    },
    {
      fromNoteId: 'note-links-to-embed1-1-a',
      toNoteId: 'note-embed1-1',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK_INCOMING }],
    },
    {
      fromNoteId: 'note-links-to-embed1-1-b',
      toNoteId: 'note-embed1-1',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK_INCOMING }],
    },
    // Link from deepest embed
    {
      fromNoteId: 'note-embed1-1',
      toNoteId: 'note-linked-from-embed1-1',
      relationships: [{ type: GraphLinkType.UNNAMED_WIKI_LINK }],
    },
  ],
};

/**
 * Generates mock graph visualization data with 500 nodes for performance testing
 */
export const mockGraphVisualizationDataFor500Nodes = (): GraphVisualizationApiReply => {
  return generateMockGraphVisualizationData(500);
};
