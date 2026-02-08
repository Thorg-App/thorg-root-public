import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryNoteNameWithVault } from './QuickQueryNoteNameWithVault';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryNoteNameWithVault> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryNoteNameWithVault',
  component: QuickQueryNoteNameWithVault,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
};

export default meta;

type Story = StoryObj<typeof QuickQueryNoteNameWithVault>;

export const Default: Story = {
  args: {
    noteName: 'meeting-notes',
    vaultName: 'work',
    theme: mockLightTheme,
  },
};

export const LongNames: Story = {
  args: {
    noteName: 'very-long-note-name-that-should-be-truncated-with-ellipsis',
    vaultName: 'very-long-vault-name-that-should-also-be-truncated',
    theme: mockLightTheme,
  },
};

export const WithDarkTheme: Story = {
  args: {
    noteName: 'meeting-notes',
    vaultName: 'work',
    theme: mockDarkTheme,
  },
};
