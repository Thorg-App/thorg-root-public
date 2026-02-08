import type { Meta, StoryObj } from '@storybook/react';
import { ReactFlowContainer, LayoutDirection } from 'thorg_thorg-react-flow';
import { mockGraphVisualizationData } from '../../../storybookUtil/mock/mockGraphVisualizationData';
import { mockDarkTheme } from 'thorg_thorg-ui-test-tools';
import { LayoutControl } from '../../common';

const meta: Meta<typeof ReactFlowContainer> = {
  title: 'ReactFlow/ReactFlowContainer',
  component: ReactFlowContainer,
  parameters: {
    layout: 'fullscreen',
    backgrounds: {
      default: 'dark',
      values: [
        {
          name: 'dark',
          value: mockDarkTheme.core.backgroundColor,
        },
      ],
    },
  },
  decorators: [
    (Story) => (
      <div style={{ width: '100vw', height: '100vh' }}>
        <Story />
      </div>
    ),
  ],
};

export default meta;
type Story = StoryObj<typeof meta>;

export const WithLayoutControl: Story = {
  args: {
    graphData: mockGraphVisualizationData,
    renderLayoutControl: (onLayoutChange: (direction: LayoutDirection) => void) => (
      <LayoutControl onLayoutChange={onLayoutChange} theme={mockDarkTheme} />
    ),
  },
};

export const WithoutLayoutControl: Story = {
  args: {
    graphData: mockGraphVisualizationData,
  },
};
