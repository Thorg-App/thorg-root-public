import type { StorybookConfig } from '@storybook/react-webpack5';
import * as path from 'path';

/**
 * @AnchorPoint("anchor_point.7NCTTkO7bVrPmJBSBLrgrblQ")
 *
 * Refer to ./doc/internal/storybook_integration.md for how
 * to use StoryBook.
 * */
const config: StorybookConfig = {
  stories: ['../thorg-presentation/src/**/*.mdx', '../thorg-presentation/src/**/*.stories.@(js|jsx|mjs|ts|tsx)'],
  addons: [
    '@storybook/addon-webpack5-compiler-swc',
    '@storybook/addon-onboarding',
    '@storybook/addon-links',
    '@storybook/addon-essentials',
    '@storybook/addon-interactions',
    // "@storybook/addon-coverage", // Optional: for test coverage in Storybook
  ],
  framework: {
    name: '@storybook/react-webpack5',
    options: {},
  },
  docs: {
    autodocs: 'tag', // Enables autodocs for stories with the 'autodocs' tag
  },
  webpackFinal: async (config) => {
    if (config.resolve) {
      config.resolve.alias = {
        ...config.resolve.alias,
        // Aliases to help Storybook resolve modules from source.
        // These point to the 'src' directories for live development updates (hot reload).
        '@thorg/core': path.resolve(__dirname, '../thorg-core-ts/src'),
        '@thorg/core-shared': path.resolve(__dirname, '../libs/core-shared/thorg-core-shared-ts/src'),
        '@thorg/presentation': path.resolve(__dirname, '../thorg-presentation/src'),
      };

      // Prefer TypeScript files over JavaScript files to avoid issues with compiled .js files
      config.resolve.extensions = ['.ts', '.tsx', '.js', '.jsx', ...config.resolve.extensions];
    }

    // Exclude compiled JavaScript files from the source directories to prevent module resolution conflicts
    if (config.module && config.module.rules) {
      config.module.rules.push({
        test: /\.js$/,
        include: [
          path.resolve(__dirname, '../thorg-core-ts/src'),
          path.resolve(__dirname, '../libs/core-shared/thorg-core-shared-ts/src'),
          path.resolve(__dirname, '../thorg-presentation/src'),
        ],
        enforce: 'pre',
        // This rule effectively ignores .js files in our source directories
        loader: 'null-loader',
      });
    }

    // Add any other necessary Webpack customizations here
    return config;
  },
  typescript: {
    check: false, // Optional: Set to true to enable type checking during Storybook build (slower)
    checkOptions: {},
  },
};
export default config;
