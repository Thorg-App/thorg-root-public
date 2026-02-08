import type { Meta, StoryObj } from '@storybook/react';
import { MyComponent } from './MyComponent'; // MyComponent.tsx is in thorg-presentation/src/

const meta: Meta<typeof MyComponent> = {
  title: 'ThorgPresentation/Components/MyComponent',
  component: MyComponent,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
  argTypes: {
    message: {
      control: 'text',
      description: 'The message to be displayed by MyComponent.',
      table: {
        type: { summary: 'string' },
      },
    },
  },
};

export default meta;

type Story = StoryObj<typeof MyComponent>;

/**
 * Renders MyComponent with a default message.
 */
export const DefaultMessage: Story = {
  args: {
    message: 'This is MyComponent, showcased in Storybook!',
  },
};

/**
 * Renders MyComponent with a different, custom message.
 */
export const AnotherMessage: Story = {
  args: {
    message: 'Storybook makes component development easier.',
  },
};
