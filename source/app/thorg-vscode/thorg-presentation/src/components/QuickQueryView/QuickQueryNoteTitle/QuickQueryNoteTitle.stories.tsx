import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryNoteTitle } from './QuickQueryNoteTitle';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryNoteTitle> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryNoteTitle',
  component: QuickQueryNoteTitle,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
};

export default meta;

type Story = StoryObj<typeof QuickQueryNoteTitle>;

export const Default: Story = {
  args: {
    title: 'Meeting Notes for Project X',
    theme: mockLightTheme,
  },
};

export const LongTitle: Story = {
  args: {
    title:
      'This is a very long note title that should be truncated with ellipsis when it exceeds the container width',
    theme: mockLightTheme,
  },
};

export const WithDarkTheme: Story = {
  args: {
    title: 'Meeting Notes for Project X',
    theme: mockDarkTheme,
  },
};
