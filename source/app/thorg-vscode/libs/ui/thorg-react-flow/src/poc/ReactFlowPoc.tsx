import React from 'react';
import { ReactFlowContainer, ReactFlowContainerProps } from '../components/ReactFlowContainer';
import { GraphVisualizationApiReply } from '@thorg/core-shared';
import { StatusPanel } from 'thorg_thorg-react-primitives';

interface ReactFlowPocProps {
  graphData?: GraphVisualizationApiReply;
  isLoading?: boolean;
  /**
   * Render prop for layout control, passed through to ReactFlowContainer.
   */
  renderLayoutControl?: ReactFlowContainerProps['renderLayoutControl'];
}

export const ReactFlowPoc: React.FC<ReactFlowPocProps> = ({
  graphData,
  isLoading = false,
  renderLayoutControl,
}) => {
  if (isLoading) {
    return <StatusPanel>Loading graph data...</StatusPanel>;
  }

  if (!graphData) {
    return <StatusPanel>No graph data available</StatusPanel>;
  }

  return (
    <div style={{ height: '100%', width: '100%' }}>
      <ReactFlowContainer
        graphData={graphData}
        renderLayoutControl={renderLayoutControl}
      />
    </div>
  );
};
