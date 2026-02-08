import { GraphLinkType } from '@thorg/core-shared';
import { RelationshipStyle } from './types';
import { ThemeProperties } from '@thorg/core-data-only';

export class BaseEdgeStyleProviderL0 {
  private readonly map: Record<GraphLinkType, RelationshipStyle>;

  constructor(theme: ThemeProperties) {
    this.map = getDefaultRelationshipStyles(theme);
  }

  /**
   * Gets the relationship style configuration for a given link type
   */
  getRelationshipStyle(linkType: GraphLinkType) {
    return this.map[linkType];
  }
}

/**
 * Gets default styling configuration for each relationship type based on theme.
 * Higher priority values take precedence when multiple relationships exist on the same edge.
 */
const getDefaultRelationshipStyles = (theme: ThemeProperties): Record<GraphLinkType, RelationshipStyle> => ({
  [GraphLinkType.HIERARCHY_DOWN]: {
    priority: 10,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.default,
        strokeWidth: 1,
      },
    },
  },

  [GraphLinkType.HIERARCHY_UP]: {
    priority: 10,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.default,
        strokeWidth: 1,
      },
    },
  },

  [GraphLinkType.EMBED]: {
    priority: 20,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 4,
      },
    },
  },

  [GraphLinkType.EMBED_INCOMING]: {
    priority: 20,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 4,
      },
    },
  },

  [GraphLinkType.UNNAMED_WIKI_LINK]: {
    priority: 5,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 1,
      },
    },
  },

  [GraphLinkType.NAMED_WIKI_LINK]: {
    priority: 6,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 1.5,
      },
    },
  },

  [GraphLinkType.UNNAMED_WIKI_LINK_INCOMING]: {
    priority: 5,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 1,
      },
    },
  },

  [GraphLinkType.NAMED_WIKI_LINK_INCOMING]: {
    priority: 6,
    edgeConfig: {
      type: 'smoothstep',
      animated: false,
      style: {
        stroke: theme.edge.stroke.emphasis,
        strokeWidth: 1.5,
      },
    },
  },
});
