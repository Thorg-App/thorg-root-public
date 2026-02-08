import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryNoteName } from './QuickQueryNoteName';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryNoteName> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryNoteName',
  component: QuickQueryNoteName,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
};

export default meta;

type Story = StoryObj<typeof QuickQueryNoteName>;

export const Default: Story = {
  args: {
    name: 'example-note',
    theme: mockLightTheme,
  },
};

export const LongName: Story = {
  args: {
    name: 'very-long-note-name-that-should-be-truncated-with-ellipsis',
    theme: mockLightTheme,
  },
};

export const WithDarkTheme: Story = {
  args: {
    name: 'example-note',
    theme: mockDarkTheme,
  },
};
