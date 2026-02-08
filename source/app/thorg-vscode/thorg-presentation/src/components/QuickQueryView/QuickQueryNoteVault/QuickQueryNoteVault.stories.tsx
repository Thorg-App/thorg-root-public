import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryNoteVault } from './QuickQueryNoteVault';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryNoteVault> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryNoteVault',
  component: QuickQueryNoteVault,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
};

export default meta;

type Story = StoryObj<typeof QuickQueryNoteVault>;

export const Default: Story = {
  args: {
    vault: 'personal',
    theme: mockLightTheme,
  },
};

export const LongVaultName: Story = {
  args: {
    vault: 'very-long-vault-name-that-should-be-truncated-with-ellipsis',
    theme: mockLightTheme,
  },
};

export const WithDarkTheme: Story = {
  args: {
    vault: 'personal',
    theme: mockDarkTheme,
  },
};
