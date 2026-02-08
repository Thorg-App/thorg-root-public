/**
 * Top-level barrel for thorg-react-flow.
 *
 * Re-exports the public API for React Flow graph visualization components.
 */

// Components
export { ReactFlowContainer } from './components/ReactFlowContainer';
export type { ReactFlowContainerProps } from './components/ReactFlowContainer';

// Edge patterns
export { EdgePatterns, EmbedHierarchyPattern } from './components/EdgePatterns';
export type { EdgePatternsProps, EmbedHierarchyPatternProps } from './components/EdgePatterns';

// Edge styling
export { EdgeStyleProvider, BaseEdgeStyleProviderL0, ComposedStyleProviderL1 } from './edge';
export type {
  EdgeStyleConfig,
  RelationshipStyle,
  EdgeStyleInput,
  StyledEdge,
  StyleModifier,
  StyleModifierConfig,
  ModifierType,
} from './edge';

// Layout
export { applyDagreLayout, NODE_WIDTH, NODE_HEIGHT } from './layout';
export type { LayoutDirection } from './layout';

// POC (optional, for demos)
export { ReactFlowPoc } from './poc/ReactFlowPoc';
