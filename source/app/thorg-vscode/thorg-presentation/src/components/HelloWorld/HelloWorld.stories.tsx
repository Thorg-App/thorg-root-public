import type { Meta, StoryObj } from '@storybook/react';
import { HelloWorld } from './HelloWorld';

const meta: Meta<typeof HelloWorld> = {
  title: 'ThorgPresentation/Components/HelloWorld',
  component: HelloWorld,
  parameters: {
    layout: 'centered', // Centers the component in the Storybook Canvas
    docs: {
      description: {
        component: 'A simple component that displays a greeting message with a customizable name.',
      },
    },
  },
  tags: ['autodocs'], // Enables automatic documentation generation
  argTypes: {
    name: {
      control: 'text',
      description: 'The name to be displayed in the greeting message.',
      table: {
        type: { summary: 'string' },
        defaultValue: { summary: 'World' },
      },
    },
  },
};

export default meta;

type Story = StoryObj<typeof HelloWorld>;

/**
 * This is the default story for the HelloWorld component.
 * It renders the component with the default name "World".
 */
export const Default: Story = {
  args: {
    // name will use its default value from the component
  },
};

/**
 * This story shows the HelloWorld component with a custom name.
 * The name "Storybook User" is passed as a prop.
 */
export const WithCustomName: Story = {
  args: {
    name: 'Storybook User',
  },
};
