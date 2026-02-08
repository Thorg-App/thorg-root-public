import { EdgeStyleInput, StyledEdge } from './types';
import { ThemeProperties } from '@thorg/core-data-only';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
import { ComposedStyleProviderL1 } from './ComposedStyleProviderL1';

/**
 * Provider class for edge styling functionality with theme integration
 */
export class EdgeStyleProvider {
  private readonly baseEdgeStyleProvider;
  private readonly composedStyleProvider;

  constructor(private readonly theme: ThemeProperties) {
    this.baseEdgeStyleProvider = new BaseEdgeStyleProviderL0(theme);
    this.composedStyleProvider = new ComposedStyleProviderL1(this.baseEdgeStyleProvider, theme);
  }

  /**
   * Determines the visual style for an edge based on its relationships using the composition system.
   *
   * This method uses a layered approach:
   * 1. Determine base style from highest priority relationship
   * 2. Apply modifiers from all relationships
   * 3. Fallback for edges without relationship data
   *
   * @param input Edge styling input containing relationships and node IDs
   * @returns Styled edge configuration ready for React Flow
   */
  public determineEdgeStyle(input: EdgeStyleInput): StyledEdge {
    const { relationships, sourceNodeId, targetNodeId } = input;

    // Get all relationship types for metadata
    const relationshipTypes = relationships.map((rel) => rel.type);

    // Use the composition system
    const { edgeConfig, appliedModifiers } = this.composedStyleProvider.getComposedEdgeStyle(relationshipTypes);

    return {
      source: sourceNodeId,
      target: targetNodeId,
      ...edgeConfig,
      relationshipTypes,
      appliedModifiers,
      data: {
        ...edgeConfig.data,
        relationships: relationshipTypes,
        appliedModifiers,
      },
    };
  }

  /**
   * Convenience function to create a complete React Flow edge with ID
   */
  public createStyledEdgeWithId(input: EdgeStyleInput): StyledEdge & { id: string } {
    const styledEdge = this.determineEdgeStyle(input);

    return {
      ...styledEdge,
      id: `edge-${input.sourceNodeId}-${input.targetNodeId}`,
    };
  }
}
