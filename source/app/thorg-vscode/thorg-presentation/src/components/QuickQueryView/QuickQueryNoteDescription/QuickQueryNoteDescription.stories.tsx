import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryNoteDescription } from './QuickQueryNoteDescription';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryNoteDescription> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryNoteDescription',
  component: QuickQueryNoteDescription,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
};

export default meta;

type Story = StoryObj<typeof QuickQueryNoteDescription>;

export const Default: Story = {
  args: {
    description: 'This is a short note description.',
    theme: mockLightTheme,
  },
};

export const LongDescription: Story = {
  args: {
    description:
      'This is a much longer note description that spans multiple lines. It should be truncated after two lines according to our CSS. The text should be cut off and display an ellipsis to indicate there is more content that is not being shown.',
    theme: mockLightTheme,
  },
};

export const WithDarkTheme: Story = {
  args: {
    description: 'This is a short note description.',
    theme: mockDarkTheme,
  },
};

export const Empty: Story = {
  args: {
    description: '',
    theme: mockLightTheme,
  },
  name: 'Empty Description (Should Not Render)',
};
