import type { Preview } from '@storybook/react';

// Example: If you have a global CSS file for your components in thorg-presentation
// import '../thorg-presentation/src/styles/global.css'; // Adjust path as needed

const preview: Preview = {
  parameters: {
    controls: {
      matchers: {
        color: /(background|color)$/i,
        date: /Date$/i,
      },
    },
    actions: { argTypesRegex: '^on[A-Z].*' }, // Configures the actions addon
    // backgrounds: { // Optional: configure background addon
    //   default: 'light',
    //   values: [
    //     { name: 'light', value: '#ffffff' },
    //     { name: 'dark', value: '#333333' },
    //   ],
    // },
  },
  // Global decorators can be added here if needed
  // decorators: [
  //   (Story) => (
  //     <div style={{ padding: '1rem' }}> {/* Example global padding */}
  //       <Story />
  //     </div>
  //   ),
  // ],
};

export default preview;
