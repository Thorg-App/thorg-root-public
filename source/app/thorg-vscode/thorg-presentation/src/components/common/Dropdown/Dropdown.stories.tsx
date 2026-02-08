import type { Meta, StoryObj } from '@storybook/react';
import { Dropdown, type DropdownOption } from './Dropdown';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const layoutOptions: DropdownOption[] = [
  { value: 'horizontal', label: 'Horizontal Layout' },
  { value: 'vertical', label: 'Vertical Layout' },
];

const meta: Meta<typeof Dropdown> = {
  title: 'Components/Common/Dropdown',
  component: Dropdown,
  parameters: {
    layout: 'centered',
  },
  argTypes: {
    onSelect: { action: 'selected' },
  },
};

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {
  args: {
    options: layoutOptions,
    trigger: <span>Select Layout</span>,
    theme: mockLightTheme,
  },
};

export const WithIcon: Story = {
  args: {
    options: layoutOptions,
    trigger: (
      <>
        <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor">
          <rect x="2" y="2" width="5" height="5" rx="0.5" />
          <rect x="9.5" y="2" width="5" height="5" rx="0.5" />
          <rect x="17" y="2" width="5" height="5" rx="0.5" />
          <rect x="2" y="9.5" width="5" height="5" rx="0.5" />
          <rect x="9.5" y="9.5" width="5" height="5" rx="0.5" />
          <rect x="17" y="9.5" width="5" height="5" rx="0.5" />
          <rect x="2" y="17" width="5" height="5" rx="0.5" />
          <rect x="9.5" y="17" width="5" height="5" rx="0.5" />
          <rect x="17" y="17" width="5" height="5" rx="0.5" />
        </svg>
        <span>Layout</span>
      </>
    ),
    theme: mockLightTheme,
  },
};

export const DarkTheme: Story = {
  args: {
    options: layoutOptions,
    trigger: <span>Select Layout</span>,
    theme: mockDarkTheme,
  },
};
