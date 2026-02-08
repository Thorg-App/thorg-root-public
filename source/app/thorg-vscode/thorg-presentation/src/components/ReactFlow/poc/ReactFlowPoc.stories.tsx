import type { Meta, StoryObj } from '@storybook/react';
import { ReactFlowPoc, LayoutDirection } from 'thorg_thorg-react-flow';
import { mockDarkTheme } from 'thorg_thorg-ui-test-tools';
import {
  mockGraphVisualizationData,
  mockGraphVisualizationDataFor500Nodes,
} from '../../../storybookUtil/mock/mockGraphVisualizationData';
import { LayoutControl } from '../../common';

const meta: Meta<typeof ReactFlowPoc> = {
  title: 'Components/ReactFlow/ReactFlowPoc',
  component: ReactFlowPoc,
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
};

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {
  args: {
    graphData: mockGraphVisualizationData,
    renderLayoutControl: (onLayoutChange: (direction: LayoutDirection) => void) => (
      <LayoutControl onLayoutChange={onLayoutChange} theme={mockDarkTheme} />
    ),
  },
  decorators: [
    (Story) => (
      <div style={{ height: '600px', width: '100%' }}>
        <Story />
      </div>
    ),
  ],
};

export const NoData: Story = {
  args: {
    graphData: undefined,
  },
  decorators: [
    (Story) => (
      <div style={{ height: '600px', width: '100%' }}>
        <Story />
      </div>
    ),
  ],
};

export const LargeGraph500Nodes: Story = {
  args: {
    graphData: mockGraphVisualizationDataFor500Nodes(),
    renderLayoutControl: (onLayoutChange: (direction: LayoutDirection) => void) => (
      <LayoutControl onLayoutChange={onLayoutChange} theme={mockDarkTheme} />
    ),
  },
  decorators: [
    (Story) => (
      <div style={{ height: '600px', width: '100%' }}>
        <Story />
      </div>
    ),
  ],
};
