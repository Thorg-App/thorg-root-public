This project uses [Storybook](https://storybook.js.org/) for developing UI components in isolation. Storybook is configured for the `thorg-presentation` layer.

### Running Storybook

To start the Storybook development server, navigate to the `thorg-vscode` root directory (
`/usr/local/workplace/thorg-root/source/app/thorg-vscode/`) and run:

```bash
npm run storybook
```

This will typically open Storybook in your browser at `http://localhost:6006`.

### Writing Stories

Stories are files that describe how to render a component in different states. They are located alongside the components they document within the `thorg-presentation/src` directory, using a `.stories.tsx` (or `.stories.mdx`) extension.

For example, a story for `MyComponent.tsx` is `MyComponent.stories.tsx`.

Key points for writing stories:

- Stories are written using [Component Story Format (CSF)](https://storybook.js.org/docs/react/api/csf).
- The `title` property in the default exported `meta` object defines the story's path in the Storybook navigation (e.g., `ThorgPresentation/Components/MyComponent`).
- `args` are used to define the props for each story variant.
- Add `tags: ['autodocs']` to the `meta` export to enable automatic documentation generation for the component on a "Docs" tab in Storybook.
- Use `argTypes` in the `meta` object to configure controls and documentation for component props.

Refer to the official [Storybook documentation for React](https://storybook.js.org/docs/react/writing-stories/introduction)
for comprehensive guidance.

### Building Storybook

To build a static version of Storybook (e.g., for deployment or sharing), run the following command from the `thorg-vscode`
root directory:

```bash
npm run build-storybook
```

The output will be generated in the `storybook-static` directory within
`/usr/local/workplace/thorg-root/source/app/thorg-vscode/`. 
