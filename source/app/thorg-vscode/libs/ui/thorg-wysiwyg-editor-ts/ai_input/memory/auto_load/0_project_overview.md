# Project Overview

A React-based WYSIWYG editor built with Milkdown (a plugin-driven markdown editor framework built on ProseMirror). Designed to integrate with Thorg for Personal Knowledge Management.

**Key Architecture Note**: This is a focused UI library. Keep it VSCode-agnostic and presentation-layer focused - no direct dependencies on VSCode APIs or Node.js-specific libraries in core code (test code can take node.js dependencies).

## Integration with Thorg

The actual resolution will be resolved by server, but to this library we will get an interface implementation, so it will be agnostic of the server as well.

Custom nodes to support:
- `[[wiki-links-to-note]]` -> point to wiki-links-to-note.md file (resolved by server)
- `[[transcluded-wiki-links]]`
- `#tagged-syntax-note` which will have special processing as `tags.tagged-syntax-note.md`

## Key Thorg's Data
### Note
In short: A Thorg note is a Markdown file with Frontmatter.
- Front-matter contains 
  - Required: Globally unique `id` field.
  - Optional: `title` field for display.

## Tech Stack

- **Framework**: React 19 + TypeScript
- **Build**: Vite 7
- **Editor**: Milkdown 7 (ProseMirror-based markdown editor)
    - Uses `@milkdown/core`, `@milkdown/preset-commonmark`, `@milkdown/preset-gfm`, `@milkdown/react`
    - Theme: Nord (`@milkdown/theme-nord`)
    - Listener: `@milkdown/plugin-listener` (for detecting content changes)
    - Utilities: `@milkdown/utils`, `@prosemirror-adapter/react`
- **Testing**: Vitest with jsdom environment, Testing Library
- **Visual Testing**: Playwright
- **Linting**: ESLint with TypeScript and React plugins

## Architecture

### Directory Structure: External vs Internal

- `src/external/` - **Public API surface** (consumer-facing)
  - `ThorgMarkdownEditor.tsx` - Main editor component
  - `index.ts` - Barrel file (re-exports wiki-link types from `@thorg/core-data-only`)
- `src/internal/` - **Implementation details** (not for consumers)
  - `plugins/` - Milkdown editor plugins
  - `context/` - React contexts (WikiLinkContext)
  - `constants/` - Editor constants
  - `styling/` - CSS variables and styles
- `src/index.ts` - Top-level barrel re-exporting from `src/external/`
- `src/main.tsx` - React app entry point (dev infrastructure)
- `src/App.tsx` - Main application component (dev infrastructure)
- `src/internal/dev/` - Development testing components (see Dev Workflow)
- `src/test/setup.ts` - Vitest setup (imports jest-dom matchers)
- `vite.config.ts` - Vite + Vitest configuration
