import React, { useCallback, useMemo, useState } from 'react';
import {
  ReactFlow,
  Controls,
  MiniMap,
  Background,
  BackgroundVariant,
  Node,
  Edge,
  Panel,
  useNodesState,
  useEdgesState,
  ConnectionLineType,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { GraphVisualizationApiReply } from '@thorg/core-shared';
import { PreSetThemes } from 'thorg_thorg-react-primitives';
import { EdgeStyleProvider } from '../../edge';
import { EdgePatterns } from '../EdgePatterns';
import { applyDagreLayout, LayoutDirection } from '../../layout';
import styles from './ReactFlowContainer.module.css';

function getNodeStyle() {
  return {
    backgroundColor: 'var(--thorg-input-bg)',
    color: 'var(--thorg-input-text-color)',
    border: '2px solid var(--thorg-input-border-color)',
    borderRadius: '8px',
    fontSize: 'var(--thorg-typo-font-size-small)',
    fontFamily: 'var(--thorg-typo-font-family)',
    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.5)',
    fontWeight: 'var(--thorg-typo-font-weight-medium)',
  };
}

const transformGraphDataToElements = (
  graphData: GraphVisualizationApiReply
): { nodes: Node[]; edges: Edge[] } => {
  const nodes: Node[] = [];
  const edges: Edge[] = [];
  const nodeStyle = getNodeStyle();
  // PreSetThemes.Craft is a module-level constant providing resolved color values
  // for edge styling which requires concrete values for SVG rendering.
  const edgeStyleProvider = new EdgeStyleProvider(PreSetThemes.Craft);

  // Create a map for efficient node lookups
  const nodeMap = new Map<string, string>();
  graphData.nodes.forEach((node) => {
    nodeMap.set(node.noteInGraphPreview.id, node.id);
  });

  // Create nodes from graph data
  graphData.nodes.forEach((node) => {
    if (!node.id || !node.noteInGraphPreview.title) {
      // TODO: Replace with proper logging using Out interface (tracked separately)
      console.warn('Skipping malformed node:', node);
      return;
    }

    nodes.push({
      id: node.id,
      position: { x: 0, y: 0 }, // Will be overridden by layout algorithm
      data: { label: node.noteInGraphPreview.title },
      type: 'default',
      style: nodeStyle,
    });
  });

  // Create edges from graph data
  graphData.edges.forEach((edge) => {
    if (!edge.fromNoteId || !edge.toNoteId) {
      // TODO: Replace with proper logging using Out interface (tracked separately)
      console.warn('Skipping malformed edge:', edge);
      return;
    }

    const sourceNodeId = nodeMap.get(edge.fromNoteId);
    const targetNodeId = nodeMap.get(edge.toNoteId);

    if (sourceNodeId && targetNodeId) {
      const styledEdge = edgeStyleProvider.createStyledEdgeWithId({
        relationships: edge.relationships || [],
        sourceNodeId,
        targetNodeId,
      });

      edges.push(styledEdge);
    }
  });

  return { nodes, edges };
};

export interface ReactFlowContainerProps {
  graphData: GraphVisualizationApiReply;
  /**
   * Render prop for layout control. If not provided, no layout control is shown.
   * @param onLayoutChange - Callback to trigger layout change
   */
  renderLayoutControl?: (onLayoutChange: (direction: LayoutDirection) => void) => React.ReactNode;
}

export const ReactFlowContainer: React.FC<ReactFlowContainerProps> = ({
  graphData,
  renderLayoutControl,
}) => {
  const { layoutedNodes, layoutedEdges } = useMemo(() => {
    const { nodes: initialNodes, edges: initialEdges } = transformGraphDataToElements(graphData);
    const { nodes, edges } = applyDagreLayout(initialNodes, initialEdges);
    return { layoutedNodes: nodes, layoutedEdges: edges };
  }, [graphData]);

  const [nodes, setNodes, onNodesChange] = useNodesState(layoutedNodes);
  const [edges, setEdges, onEdgesChange] = useEdgesState(layoutedEdges);
  const [isDragging, setIsDragging] = useState(false);

  const onLayout = useCallback(
    (direction: LayoutDirection) => {
      const { nodes: layoutedNodes, edges: layoutedEdges } = applyDagreLayout(nodes, edges, direction);

      setNodes([...layoutedNodes]);
      setEdges([...layoutedEdges]);
    },
    [nodes, edges, setNodes, setEdges]
  );

  const handleMiniMapMouseDown = useCallback(() => {
    setIsDragging(true);
  }, []);

  const handleMiniMapMouseUp = useCallback(() => {
    setIsDragging(false);
  }, []);

  const handleMiniMapMouseLeave = useCallback(() => {
    setIsDragging(false);
  }, []);

  return (
    <div className={styles.container}>
      {/* PreSetThemes.Craft is used directly for EdgePatterns because SVG pattern
          attributes (fill, stroke) require resolved color values, not CSS var strings. */}
      <EdgePatterns theme={PreSetThemes.Craft} />
      <ReactFlow
        nodes={nodes}
        edges={edges}
        onNodesChange={onNodesChange}
        onEdgesChange={onEdgesChange}
        connectionLineType={ConnectionLineType.SmoothStep}
        fitView
        style={{ background: 'var(--thorg-core-bg)' }}
        proOptions={{ hideAttribution: true }}
      >
        {renderLayoutControl && (
          <Panel position="top-right">
            {renderLayoutControl(onLayout)}
          </Panel>
        )}
        <Controls showZoom={false} showInteractive={false} showFitView={false} />
        {/* MiniMap nodeColor/maskColor and Background color use PreSetThemes.Craft resolved
            values because they render to SVG/canvas which bypasses the CSS cascade.
            MiniMap style prop is a DOM element and CAN use CSS vars. */}
        <MiniMap
          pannable
          zoomable
          // zoomStep controls the zoom increment/decrement value. Lower values make zooming
          // more gradual higher values make zooming more aggressive.
          // The default on mini map is 10
          zoomStep={4}
          style={{
            backgroundColor: 'var(--thorg-minimap-bg)',
            opacity: 'var(--thorg-minimap-fg-opacity)',
          }}
          nodeColor={() => PreSetThemes.Craft.minimap.slider.background}
          maskColor={PreSetThemes.Craft.minimap.slider.background}
          className={`${styles.miniMapPannable} ${isDragging ? styles.miniMapDragging : ''}`}
          onMouseDown={handleMiniMapMouseDown}
          onMouseUp={handleMiniMapMouseUp}
          onMouseLeave={handleMiniMapMouseLeave}
        />
        <Background
          variant={BackgroundVariant.Dots}
          gap={12}
          size={1}
          color={PreSetThemes.Craft.core.textColor}
          style={{ opacity: 0.5 }}
        />
      </ReactFlow>
    </div>
  );
};
