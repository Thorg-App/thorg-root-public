import { Edge } from '@xyflow/react';
import { GraphLinkType, RelationshipApiReply } from '@thorg/core-shared';

/**
 * Configuration for styling a React Flow edge based on relationship types
 */
export interface EdgeStyleConfig {
  /** React Flow edge type */
  type: string;
  /** Whether the edge should be animated */
  animated: boolean;
  /** Additional style properties */
  style?: React.CSSProperties;
  /** Custom data to pass to the edge */
  data?: Record<string, unknown>;
}

/**
 * Relationship styling information for a single GraphLinkType
 */
export interface RelationshipStyle {
  /** Priority for this relationship type (higher = more important) */
  priority: number;
  /** Edge style configuration */
  edgeConfig: EdgeStyleConfig;
}

/**
 * Input data for determining edge style from graph data
 */
export interface EdgeStyleInput {
  relationships: Array<RelationshipApiReply>;
  sourceNodeId: string;
  targetNodeId: string;
}

/**
 * Type of modifier that can be applied to an edge style
 */
export type ModifierType =
  | 'stroke-pattern'
  | 'width-multiplier'
  | 'animation'
  | 'decoration'
  | 'dash-pattern'
  | 'hierarchy-style';

/**
 * Function type for dynamic style modifications
 */
export type StyleModifierFunction = (base: EdgeStyleConfig) => EdgeStyleConfig;

/**
 * Configuration for modifying edge styles
 */
export interface StyleModifierConfig {
  /** Type of modification this represents */
  type: ModifierType;
  /** Static style properties to apply or merge */
  staticConfig?: Partial<EdgeStyleConfig>;
  /** Dynamic function to compute style modifications */
  dynamicConfig?: StyleModifierFunction;
  /** Priority for this modifier (higher = applied later) */
  priority: number;
  /** Human-readable description of what this modifier does */
  description?: string;
}

/**
 * A style modifier that can be applied to an edge based on relationship presence
 */
export interface StyleModifier {
  /** Configuration for how to modify the style */
  config: StyleModifierConfig;
  /** Condition for when to apply this modifier */
  condition: (relationships: GraphLinkType[]) => boolean;
}

/**
 * Complete edge configuration ready for React Flow
 */
export interface StyledEdge extends Omit<Edge, 'id'> {
  /** Relationships that influenced this edge's styling */
  relationshipTypes: GraphLinkType[];
  /** List of modifiers that were applied to create this style */
  appliedModifiers?: string[];
}
