import type { Meta, StoryObj } from '@storybook/react';
import { ThorgMainWebview } from './ThorgMainWebview';
import { mockDarkTheme, mockLightTheme } from 'thorg_thorg-ui-test-tools';
import { useApplyThemeVariables, PreSetThemes } from 'thorg_thorg-react-primitives';

/** Storybook decorator that applies the centralized Craft theme CSS variables. */
const WithCraftTheme = (Story: React.FC) => {
  useApplyThemeVariables(PreSetThemes.Craft);
  return <Story />;
};

const meta: Meta<typeof ThorgMainWebview> = {
  title: 'Components/VSC/ThorgMainWebview',
  component: ThorgMainWebview,
  parameters: {
    layout: 'fullscreen',
  },
  decorators: [
    WithCraftTheme,
    (Story) => (
      <div style={{ height: '600px', width: '100%', display: 'flex', flexDirection: 'column' }}>
        <style>
          {`
            /* VSCode-style scrollbars for Storybook only */
            *::-webkit-scrollbar {
              width: 14px;
              height: 14px;
            }

            *::-webkit-scrollbar-track {
              background: rgba(0, 0, 0, 0.1);
            }

            *::-webkit-scrollbar-thumb {
              background: rgba(121, 121, 121, 0.4);
              border-radius: 0;
              border: 3px solid transparent;
              background-clip: content-box;
            }

            *::-webkit-scrollbar-thumb:hover {
              background: rgba(100, 100, 100, 0.7);
              background-clip: content-box;
            }

            *::-webkit-scrollbar-corner {
              background: rgba(0, 0, 0, 0.1);
            }
          `}
        </style>
        <Story />
      </div>
    ),
  ],
};

export default meta;
type Story = StoryObj<typeof meta>;

export const DarkTheme: Story = {
  args: {
    thorgServerClient: null,
    thorgSSEClient: null,
  },
  parameters: {
    backgrounds: {
      default: 'dark',
      values: [
        {
          name: 'dark',
          value: mockDarkTheme.core.backgroundColor,
        },
      ],
    },
  },
};

export const LightTheme: Story = {
  args: {
    thorgServerClient: null,
    thorgSSEClient: null,
  },
  parameters: {
    backgrounds: {
      default: 'light',
      values: [
        {
          name: 'light',
          value: mockLightTheme.core.backgroundColor,
        },
      ],
    },
  },
};
