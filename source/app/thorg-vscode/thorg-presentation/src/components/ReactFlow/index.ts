/**
 * Re-exports from thorg-react-flow for backward compatibility.
 * New consumers should import directly from 'thorg_thorg-react-flow'.
 */
export {
  ReactFlowContainer,
  ReactFlowPoc,
  EdgePatterns,
  EmbedHierarchyPattern,
  EdgeStyleProvider,
  applyDagreLayout,
} from 'thorg_thorg-react-flow';

export type {
  ReactFlowContainerProps,
  EdgePatternsProps,
  EmbedHierarchyPatternProps,
  EdgeStyleConfig,
  RelationshipStyle,
  EdgeStyleInput,
  StyledEdge,
  LayoutDirection,
} from 'thorg_thorg-react-flow';
