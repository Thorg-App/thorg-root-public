import type { Meta, StoryObj } from '@storybook/react';
import { LayoutControl } from './LayoutControl';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof LayoutControl> = {
  title: 'Components/Common/LayoutControl',
  component: LayoutControl,
  parameters: {
    layout: 'centered',
  },
  argTypes: {
    onLayoutChange: { action: 'layout changed' },
  },
};

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {
  args: {
    theme: mockLightTheme,
  },
};

export const DarkTheme: Story = {
  args: {
    theme: mockDarkTheme,
  },
};
