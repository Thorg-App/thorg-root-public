import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryTextInput } from './QuickQueryTextInput';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const meta: Meta<typeof QuickQueryTextInput> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryTextInput',
  component: QuickQueryTextInput,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
  argTypes: {
    onChange: { action: 'changed' },
    onDebouncedChange: { action: 'debounced change' },
    onEnterPress: { action: 'enter pressed' },
    onArrowUp: { action: 'arrow up' },
    onArrowDown: { action: 'arrow down' },
  },
};

export default meta;

type Story = StoryObj<typeof QuickQueryTextInput>;

export const Empty: Story = {
  args: {
    value: '',
    onChange: (value) => console.log('Value changed to:', value),
    onDebouncedChange: (value) => console.log('Debounced value:', value),
    onEnterPress: () => console.log('Enter pressed'),
    onArrowUp: () => console.log('Arrow up pressed'),
    onArrowDown: () => console.log('Arrow down pressed'),
    placeholder: 'Search for notes...',
    autoFocus: true,
    theme: mockLightTheme,
  },
};

export const WithValue: Story = {
  args: {
    value: 'project notes',
    onChange: (value) => console.log('Value changed to:', value),
    onDebouncedChange: (value) => console.log('Debounced value:', value),
    onEnterPress: () => console.log('Enter pressed'),
    onArrowUp: () => console.log('Arrow up pressed'),
    onArrowDown: () => console.log('Arrow down pressed'),
    placeholder: 'Search for notes...',
    autoFocus: true,
    theme: mockLightTheme,
  },
};

export const DarkTheme: Story = {
  args: {
    value: '',
    onChange: (value) => console.log('Value changed to:', value),
    onDebouncedChange: (value) => console.log('Debounced value:', value),
    onEnterPress: () => console.log('Enter pressed'),
    onArrowUp: () => console.log('Arrow up pressed'),
    onArrowDown: () => console.log('Arrow down pressed'),
    placeholder: 'Search for notes...',
    autoFocus: true,
    theme: mockDarkTheme,
  },
};

export const CustomPlaceholder: Story = {
  args: {
    value: '',
    onChange: (value) => console.log('Value changed to:', value),
    onDebouncedChange: (value) => console.log('Debounced value:', value),
    placeholder: 'Type to find your notes...',
    theme: mockLightTheme,
  },
};
