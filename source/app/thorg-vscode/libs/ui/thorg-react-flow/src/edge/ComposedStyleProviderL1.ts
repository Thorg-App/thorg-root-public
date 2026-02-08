import { GraphLinkType } from '@thorg/core-shared';
import { EdgeStyleConfig, StyleModifier } from './types';
import { ThemeProperties } from '@thorg/core-data-only';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';

export class ComposedStyleProviderL1 {
  constructor(
    private readonly baseEdgeStyleProvider: BaseEdgeStyleProviderL0,
    private readonly theme: ThemeProperties
  ) {}

  /**
   * Composes an edge style by starting with a base style and applying modifiers
   */
  getComposedEdgeStyle(relationshipTypes: GraphLinkType[]): {
    edgeConfig: EdgeStyleConfig;
    appliedModifiers: string[];
  } {
    if (relationshipTypes.length === 0) {
      return getFallbackStyle(this.theme);
    }

    // Find the highest priority relationship to use as base
    const primaryRelationship = relationshipTypes.reduce((highest, current) => {
      const currentStyle = this.baseEdgeStyleProvider.getRelationshipStyle(current);
      const highestStyle = this.baseEdgeStyleProvider.getRelationshipStyle(highest);

      return currentStyle.priority > highestStyle.priority ? current : highest;
    });

    // Start with the base style from the primary relationship
    const primaryRelationshipStyle = this.baseEdgeStyleProvider.getRelationshipStyle(primaryRelationship);

    let composedStyle = {
      ...primaryRelationshipStyle.edgeConfig,
      data: {
        ...primaryRelationshipStyle.edgeConfig.data,
        theme: this.theme,
      },
    };

    const appliedModifiers: string[] = [`base:${primaryRelationship}`];

    // Collect all modifiers from all relationships
    const modifiersToApply: Array<{ modifier: StyleModifier; relationship: GraphLinkType }> = [];

    for (const relationship of relationshipTypes) {
      const modifiers = RELATIONSHIP_MODIFIERS[relationship] || [];
      for (const modifier of modifiers) {
        // Skip the modifier if its condition isn't met
        if (!modifier.condition(relationshipTypes)) {
          continue;
        }
        modifiersToApply.push({ modifier, relationship });
      }
    }

    // Sort modifiers by priority (lower priority applied first)
    modifiersToApply.sort((a, b) => a.modifier.config.priority - b.modifier.config.priority);

    // Apply each modifier
    for (const { modifier, relationship } of modifiersToApply) {
      if (modifier.config.staticConfig) {
        // Apply static configuration, ensuring data.theme is preserved
        const staticConfigWithTheme = {
          ...modifier.config.staticConfig,
          data: {
            ...modifier.config.staticConfig.data,
            theme: this.theme,
            relationships: relationshipTypes,
          },
        };

        composedStyle = mergeEdgeConfigs(composedStyle, staticConfigWithTheme as EdgeStyleConfig) as any;
      }

      if (modifier.config.dynamicConfig) {
        // Ensure the current style has relationships data for dynamic config
        const styleWithRelationships = {
          ...composedStyle,
          data: {
            ...composedStyle.data,
            theme: this.theme,
            relationships: relationshipTypes,
          },
        };
        // Apply dynamic configuration
        composedStyle = modifier.config.dynamicConfig(styleWithRelationships as EdgeStyleConfig) as any;
      }

      appliedModifiers.push(`${modifier.config.type}:${relationship}`);
    }

    return {
      edgeConfig: composedStyle,
      appliedModifiers,
    };
  }
}

function hierarchyModifierForEmbed(): StyleModifier {
  return {
    config: {
      type: 'hierarchy-style',
      dynamicConfig: (base: EdgeStyleConfig) => {
        // This modifier only runs when embed is present (see condition)
        return {
          ...base,
          style: {
            ...base.style,
            // Diagonal stripe pattern for embed+hierarchy combination
            stroke: 'url(#embed-hierarchy-stripe-pattern)',
            strokeWidth: 4,
            strokeDasharray: undefined,
          },
        };
      },
      priority: 25,
      description: 'Adds hierarchical diagonal pattern styling',
    },
    condition: (relationships: GraphLinkType[]) =>
      relationships.includes(GraphLinkType.EMBED) || relationships.includes(GraphLinkType.EMBED_INCOMING),
  };
}

/**
 * Modifiers that can be applied when specific relationship types are present.
 * These allow for composable styling where each relationship contributes visual elements.
 */
const RELATIONSHIP_MODIFIERS: Record<GraphLinkType, StyleModifier[]> = {
  [GraphLinkType.HIERARCHY_DOWN]: [hierarchyModifierForEmbed()],
  [GraphLinkType.HIERARCHY_UP]: [hierarchyModifierForEmbed()],
  [GraphLinkType.EMBED]: [],
  [GraphLinkType.EMBED_INCOMING]: [],
  [GraphLinkType.UNNAMED_WIKI_LINK]: [],
  [GraphLinkType.NAMED_WIKI_LINK]: [],
  [GraphLinkType.UNNAMED_WIKI_LINK_INCOMING]: [],
  [GraphLinkType.NAMED_WIKI_LINK_INCOMING]: [],
};

function getFallbackStyle(theme: ThemeProperties) {
  return {
    edgeConfig: {
      type: 'smoothstep',
      animated: true,
      style: {
        stroke: theme.edge.stroke.faded,
        strokeWidth: 1,
      },
    },
    appliedModifiers: [],
  };
}

/**
 * Deeply merges two edge configurations, with the second taking precedence
 */
function mergeEdgeConfigs(base: EdgeStyleConfig, override: Partial<EdgeStyleConfig>): EdgeStyleConfig {
  return {
    ...base,
    ...override,
    style: {
      ...base.style,
      ...override.style,
    },
    data: {
      ...base.data,
      ...override.data,
    },
  };
}
